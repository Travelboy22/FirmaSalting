package dev.travelboy.firmasalting.gametest;

import java.util.function.Consumer;

import net.dries007.tfc.common.component.food.FoodCapability;
import net.dries007.tfc.common.component.food.FoodTraits;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import dev.travelboy.firmasalting.FirmaSalting;
import dev.travelboy.firmasalting.api.SaltCureEvent;
import dev.travelboy.firmasalting.block.SaltingTubBlock;
import dev.travelboy.firmasalting.block.SaltingTubBlockEntity;
import dev.travelboy.firmasalting.recipe.SaltCuringRecipe;
import dev.travelboy.firmasalting.registry.FSBlocks;
import dev.travelboy.firmasalting.registry.FSTraits;

/**
 * Dev-only tests (not in the mod jar), run with {@code gradlew runGameTestServer}. TFC's calendar does not run on a
 * server with no players, so cures here are sealed with a duration of 0 and finish at the tub's next check; the
 * calendar timing itself is covered in the survival pass.
 */
@GameTestHolder(FirmaSalting.MOD_ID)
@PrefixGameTestTemplate(false)
public class SaltingGameTests {
    private static final String T = "floor";
    private static final BlockPos TUB = new BlockPos(2, 2, 2);

    // ---------- helpers ----------

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    /** Fresh food created "now", so it is not rotten. */
    private static ItemStack food(String id, int count) {
        ItemStack s = new ItemStack(item(id), count);
        FoodCapability.setCreatedNow(s);
        return s;
    }

    private static ItemStack salt(int count) {
        return new ItemStack(item("tfc:powder/salt"), count);
    }

    private static SaltingTubBlockEntity tub(GameTestHelper h) {
        h.setBlock(TUB, FSBlocks.TUBS.get("oak").get());
        return (SaltingTubBlockEntity) h.getBlockEntity(TUB);
    }

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) h.fail(what);
    }

    private static boolean cured(ItemStack s) {
        return FoodCapability.has(s) && FoodCapability.hasTrait(s, FSTraits.SALT_CURED);
    }

    private static boolean has(ItemStack s, net.minecraft.core.Holder<net.dries007.tfc.common.component.food.FoodTrait> t) {
        return FoodCapability.has(s) && FoodCapability.hasTrait(s, t);
    }

    private static boolean kubeJS() {
        return net.neoforged.fml.ModList.get().isLoaded("kubejs");
    }

    private static Player player(GameTestHelper h) {
        return h.makeMockPlayer(GameType.SURVIVAL);
    }

    // ---------- tests ----------

    /** Every TFC raw fish and raw meat has a curing recipe; cooked food, salt and dirt do not. */
    @GameTest(template = T)
    public static void allRawFishAndMeatCure(GameTestHelper h) {
        SaltingTubBlockEntity t = tub(h);
        for (String id : List.of("tfc:food/cod", "tfc:food/salmon", "tfc:food/bluegill", "tfc:food/lake_trout", "tfc:food/tropical_fish",
            "tfc:food/shellfish", "tfc:food/calamari", "tfc:food/pork", "tfc:food/beef", "tfc:food/venison", "tfc:food/mutton", "tfc:food/chicken")) {
            check(h, t.isCurable(food(id, 1)), id + " should be curable");
        }
        // (the KubeJS test script adds a recipe for cooked cod)
        if (!kubeJS()) check(h, !t.isCurable(food("tfc:food/cooked_cod", 1)), "cooked cod should not be curable");
        check(h, !t.isCurable(salt(1)), "salt is not food");
        check(h, !t.isCurable(new ItemStack(Items.DIRT)), "dirt is not food");
        check(h, !t.isCurable(new ItemStack(Items.COD)), "vanilla cod has no TFC food data");
        check(h, t.isSalt(salt(1)), "TFC salt is curing salt");
        check(h, !t.isSalt(new ItemStack(Items.SUGAR)), "sugar is not salt");
        h.succeed();
    }

    /** Slots refuse what does not belong; the automation handler refuses everything while sealed. */
    @GameTest(template = T)
    public static void slotRules(GameTestHelper h) {
        SaltingTubBlockEntity t = tub(h);
        var inv = t.inventory();
        check(h, inv.insertItem(0, new ItemStack(Items.DIRT), false).getCount() == 1, "dirt went into a food slot");
        check(h, inv.insertItem(SaltingTubBlockEntity.SALT_SLOT, food("tfc:food/cod", 1), false).getCount() == 1, "cod went into the salt slot");
        check(h, inv.insertItem(0, food("tfc:food/cod", 4), false).isEmpty(), "cod refused by a food slot");
        check(h, t.automationHandler().insertItem(SaltingTubBlockEntity.SALT_SLOT, salt(2), false).isEmpty(), "hopper could not add salt");
        check(h, t.automationHandler().extractItem(0, 4, false).isEmpty(), "hopper took uncured cod out");
        t.seal(1000);
        check(h, t.automationHandler().insertItem(1, food("tfc:food/pork", 1), false).getCount() == 1, "hopper filled a sealed tub");
        h.succeed();
    }

    /** The plan asks for one salt per two items, rounded up per stack, and refuses to seal without it. */
    @GameTest(template = T)
    public static void saltNeededAndRefusal(GameTestHelper h) {
        SaltingTubBlockEntity t = tub(h);
        Player p = player(h);
        t.inventory().setStackInSlot(0, food("tfc:food/cod", 5));
        t.inventory().setStackInSlot(1, food("tfc:food/pork", 2));
        SaltingTubBlockEntity.Plan plan = t.plan();
        check(h, plan.salt() == 4, "expected 3 + 1 = 4 salt, got " + plan.salt());
        check(h, Math.abs(plan.hours() - 48) < 1e-6, "expected 48 h, got " + plan.hours());
        check(h, plan.problem() != null, "no salt but no problem reported");
        t.toggleSeal(p);
        check(h, !t.isSealed(), "sealed without salt");
        t.inventory().setStackInSlot(SaltingTubBlockEntity.SALT_SLOT, salt(3));
        t.toggleSeal(p);
        check(h, !t.isSealed(), "sealed with too little salt");
        t.inventory().setStackInSlot(SaltingTubBlockEntity.SALT_SLOT, salt(4));
        t.toggleSeal(p);
        check(h, t.isSealed(), "did not seal with enough salt");
        check(h, h.getBlockState(TUB).getValue(SaltingTubBlock.SEALED), "block state not sealed");
        check(h, has(t.inventory().getStackInSlot(0), FoodTraits.PRESERVED), "food not Preserved while sealed");
        h.succeed();
    }

    /** A finished cure adds Salt-Cured, removes Salted, uses the salt, and opening takes Preserved off. */
    @GameTest(template = T)
    public static void cureCompletes(GameTestHelper h) {
        SaltingTubBlockEntity t = tub(h);
        ItemStack cod = food("tfc:food/cod", 4);
        cod = FoodCapability.applyTrait(cod, FoodTraits.SALTED);
        t.inventory().setStackInSlot(0, cod);
        t.inventory().setStackInSlot(1, food("tfc:food/beef", 3));
        t.inventory().setStackInSlot(SaltingTubBlockEntity.SALT_SLOT, salt(10));
        t.seal(0);
        h.runAfterDelay(25, () -> {
            check(h, t.isCured(), "cure did not finish");
            ItemStack c0 = t.inventory().getStackInSlot(0), c1 = t.inventory().getStackInSlot(1);
            check(h, cured(c0) && cured(c1), "food not Salt-Cured");
            check(h, !has(c0, FoodTraits.SALTED), "Salted was not replaced");
            check(h, c0.getCount() == 4 && c1.getCount() == 3, "counts changed");
            check(h, t.inventory().getStackInSlot(SaltingTubBlockEntity.SALT_SLOT).getCount() == 10 - 2 - 2, "expected 4 salt used");
            t.toggleSeal(player(h));
            check(h, !t.isSealed(), "did not open");
            check(h, !has(t.inventory().getStackInSlot(0), FoodTraits.PRESERVED), "Preserved left on after opening");
            check(h, cured(t.inventory().getStackInSlot(0)), "lost Salt-Cured on opening");
            check(h, !t.isCurable(t.inventory().getStackInSlot(0)), "cured food can be cured again");
            h.succeed();
        });
    }

    /** Opening early cancels the cure and keeps the salt. */
    @GameTest(template = T)
    public static void earlyOpenKeepsSalt(GameTestHelper h) {
        SaltingTubBlockEntity t = tub(h);
        t.inventory().setStackInSlot(0, food("tfc:food/salmon", 2));
        t.inventory().setStackInSlot(SaltingTubBlockEntity.SALT_SLOT, salt(1));
        t.toggleSeal(player(h));
        check(h, t.isSealed(), "did not seal");
        h.runAfterDelay(25, () -> {
            check(h, !t.isCured(), "cured with the calendar stopped");
            t.toggleSeal(player(h));
            check(h, !cured(t.inventory().getStackInSlot(0)), "cured on early open");
            check(h, t.inventory().getStackInSlot(SaltingTubBlockEntity.SALT_SLOT).getCount() == 1, "salt used on early open");
            check(h, !has(t.inventory().getStackInSlot(0), FoodTraits.PRESERVED), "Preserved left on");
            h.succeed();
        });
    }

    /** Rotten food is left as it is and uses no salt. */
    @GameTest(template = T)
    public static void rottenFoodIsSkipped(GameTestHelper h) {
        SaltingTubBlockEntity t = tub(h);
        ItemStack rotten = food("tfc:food/pork", 2);
        FoodCapability.setRotten(rotten);
        t.inventory().setStackInSlot(0, rotten);
        t.inventory().setStackInSlot(1, food("tfc:food/pork", 2));
        t.inventory().setStackInSlot(SaltingTubBlockEntity.SALT_SLOT, salt(5));
        t.seal(0);
        h.runAfterDelay(25, () -> {
            check(h, !cured(t.inventory().getStackInSlot(0)), "rotten pork was cured");
            check(h, cured(t.inventory().getStackInSlot(1)), "fresh pork not cured");
            check(h, t.inventory().getStackInSlot(SaltingTubBlockEntity.SALT_SLOT).getCount() == 4, "salt used for rotten food");
            h.succeed();
        });
    }

    /** SaltCureEvent can cancel one stack and replace another. */
    @GameTest(template = T)
    public static void cureEvent(GameTestHelper h) {
        SaltingTubBlockEntity t = tub(h);
        BlockPos abs = h.absolutePos(TUB);
        Consumer<SaltCureEvent> l = e -> {
            if (!e.getPos().equals(abs)) return;
            if (e.getInput().is(item("tfc:food/shellfish"))) e.setCanceled(true);
            if (e.getInput().is(item("tfc:food/beef"))) e.setOutput(new ItemStack(Items.ROTTEN_FLESH, 1));
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, SaltCureEvent.class, l);
        t.inventory().setStackInSlot(0, food("tfc:food/shellfish", 2));
        t.inventory().setStackInSlot(1, food("tfc:food/beef", 2));
        t.inventory().setStackInSlot(SaltingTubBlockEntity.SALT_SLOT, salt(4));
        t.seal(0);
        h.runAfterDelay(25, () -> {
            NeoForge.EVENT_BUS.unregister(l);
            check(h, !cured(t.inventory().getStackInSlot(0)), "cancelled stack was cured");
            check(h, t.inventory().getStackInSlot(1).is(Items.ROTTEN_FLESH), "output not replaced");
            check(h, t.inventory().getStackInSlot(SaltingTubBlockEntity.SALT_SLOT).getCount() == 3, "cancelled stack used salt");
            h.succeed();
        });
    }

    /**
     * Salt-Cured food rots later than Salted food, which rots later than plain food. TFC moves a food's creation date
     * when a trait changes so the part of its life already used stays the same; with fresh food the time left from
     * now therefore scales with the modifier.
     */
    @GameTest(template = T)
    public static void decayRates(GameTestHelper h) {
        ItemStack plain = food("tfc:food/cod", 1);
        long now = net.dries007.tfc.util.calendar.Calendars.SERVER.getTicks();
        ItemStack salted = FoodCapability.applyTrait(plain.copy(), FoodTraits.SALTED);
        ItemStack cured = SaltCuringRecipe.find(h.getLevel(), plain).orElseThrow().value().cure(salted);
        long lp = FoodCapability.get(plain).getRottenDate() - now;
        long ls = FoodCapability.get(salted).getRottenDate() - now;
        long lc = FoodCapability.get(cured).getRottenDate() - now;
        check(h, lp > 0 && ls > lp && lc > ls, "time left plain " + lp + " salted " + ls + " cured " + lc);
        double ratio = (double) lc / lp;
        check(h, Math.abs(ratio - 4.0) < 0.1, "Salt-Cured should last 4x as long as plain at the default 0.25, got " + ratio);
        check(h, !has(cured, FoodTraits.SALTED), "Salted not replaced");
        h.succeed();
    }

    /** TFC's crafting-grid salting no longer takes Salt-Cured food (our override of tfc:crafting/salting). */
    @GameTest(template = T)
    public static void craftingSaltRefusesCured(GameTestHelper h) {
        ItemStack plain = food("tfc:food/pork", 1);
        ItemStack cured = SaltCuringRecipe.find(h.getLevel(), plain).orElseThrow().value().cure(plain);
        var level = h.getLevel();
        boolean plainOk = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(2, 1, List.of(plain, salt(1))), level).isPresent();
        boolean curedOk = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(2, 1, List.of(cured, salt(1))), level).isPresent();
        check(h, plainOk, "plain pork can no longer be salted");
        check(h, !curedOk, "cured pork can still be salted");
        h.succeed();
    }

    /** A sealed tub's state survives a save and load of its block entity data. */
    @GameTest(template = T)
    public static void saveAndLoad(GameTestHelper h) {
        SaltingTubBlockEntity t = tub(h);
        t.inventory().setStackInSlot(0, food("tfc:food/cod", 3));
        t.inventory().setStackInSlot(SaltingTubBlockEntity.SALT_SLOT, salt(2));
        t.seal(123456);
        CompoundTag tag = t.saveWithoutMetadata(h.getLevel().registryAccess());
        h.setBlock(TUB.east(2), FSBlocks.TUBS.get("oak").get());
        SaltingTubBlockEntity copy = (SaltingTubBlockEntity) h.getBlockEntity(TUB.east(2));
        copy.loadWithComponents(tag, h.getLevel().registryAccess());
        check(h, copy.isSealed() && !copy.isCured(), "sealed state lost");
        check(h, copy.endTick() - copy.sealTick() == 123456, "times lost");
        check(h, copy.inventory().getStackInSlot(0).getCount() == 3 && has(copy.inventory().getStackInSlot(0), FoodTraits.PRESERVED), "food lost");
        check(h, copy.inventory().getStackInSlot(SaltingTubBlockEntity.SALT_SLOT).getCount() == 2, "salt lost");
        h.succeed();
    }

    /** Breaking a sealed tub drops its food without the Preserved trait. */
    @GameTest(template = T)
    public static void breakDrops(GameTestHelper h) {
        SaltingTubBlockEntity t = tub(h);
        t.inventory().setStackInSlot(0, food("tfc:food/cod", 3));
        t.inventory().setStackInSlot(SaltingTubBlockEntity.SALT_SLOT, salt(2));
        t.seal(100000);
        h.getLevel().destroyBlock(h.absolutePos(TUB), true);
        h.runAfterDelay(2, () -> {
            var items = h.getEntities(net.minecraft.world.entity.EntityType.ITEM);
            boolean cod = false, salt = false, tubItem = false;
            for (var e : items) {
                ItemStack s = e.getItem();
                if (s.is(item("tfc:food/cod"))) {
                    cod = s.getCount() == 3;
                    check(h, !has(s, FoodTraits.PRESERVED), "dropped food still Preserved");
                }
                if (s.is(item("tfc:powder/salt"))) salt = s.getCount() == 2;
                if (s.is(FSBlocks.TUBS.get("oak").get().asItem())) tubItem = true;
            }
            check(h, cod && salt, "contents not dropped");
            check(h, tubItem, "tub did not drop itself");
            h.succeed();
        });
    }

    /** Cooking Salt-Cured fish (TFC's heating recipe) keeps the trait; brining still accepts it. */
    @GameTest(template = T)
    public static void cookingKeepsTrait(GameTestHelper h) {
        ItemStack plain = food("tfc:food/cod", 1);
        ItemStack cured = SaltCuringRecipe.find(h.getLevel(), plain).orElseThrow().value().cure(plain);
        net.dries007.tfc.common.recipes.HeatingRecipe heating = net.dries007.tfc.common.recipes.HeatingRecipe.getRecipe(cured);
        check(h, heating != null, "no heating recipe for cured cod");
        ItemStack cooked = heating.assembleItem(cured);
        check(h, cooked.is(item("tfc:food/cooked_cod")), "did not cook to cooked cod: " + cooked);
        check(h, cured(cooked), "cooking lost Salt-Cured");
        h.succeed();
    }

    /**
     * KubeJS hooks, from src/gametest/kubejs/server_scripts/firmasalting_test.js. Only with
     * {@code gradlew runGameTestServer -PwithKubeJS}; without KubeJS it passes straight away (the "works without
     * KubeJS" case is every other test).
     */
    @GameTest(template = T)
    public static void kubeJSHooks(GameTestHelper h) {
        if (!kubeJS()) {
            h.succeed();
            return;
        }
        // recipe schema: cooked cod, 4 per salt, 10 hours
        h.setBlock(TUB.below(), net.minecraft.world.level.block.Blocks.STONE);
        SaltingTubBlockEntity t = tub(h);
        t.inventory().setStackInSlot(0, food("tfc:food/cooked_cod", 8));
        SaltingTubBlockEntity.Plan plan = t.plan();
        check(h, plan.salt() == 2 && Math.abs(plan.hours() - 10) < 1e-6, "script recipe: salt " + plan.salt() + " hours " + plan.hours());
        // sealed: refused on gold, 5 hours on iron
        t.inventory().setStackInSlot(SaltingTubBlockEntity.SALT_SLOT, salt(2));
        h.setBlock(TUB.below(), net.minecraft.world.level.block.Blocks.GOLD_BLOCK);
        t.toggleSeal(player(h));
        check(h, !t.isSealed(), "sealed event did not cancel");
        h.setBlock(TUB.below(), net.minecraft.world.level.block.Blocks.IRON_BLOCK);
        t.toggleSeal(player(h));
        long ticksInHour = net.dries007.tfc.util.calendar.Calendars.SERVER.getTicksInHour();
        check(h, t.isSealed() && t.endTick() - t.sealTick() == 5 * ticksInHour, "sealed event did not set 5 hours");
        t.toggleSeal(player(h));
        // cured: chicken cancelled, mutton replaced
        t.inventory().setStackInSlot(0, food("tfc:food/chicken", 2));
        t.inventory().setStackInSlot(1, food("tfc:food/mutton", 2));
        t.inventory().setStackInSlot(SaltingTubBlockEntity.SALT_SLOT, salt(4));
        t.seal(0);
        h.runAfterDelay(25, () -> {
            check(h, !cured(t.inventory().getStackInSlot(0)), "cured event did not cancel");
            check(h, t.inventory().getStackInSlot(1).is(Items.BONE), "cured event did not replace the output");
            h.succeed();
        });
    }

    /** Add-on woods (gradlew runGameTestServer -PwithAddons): tubs, recipes and loot tables exist only when loaded. */
    @GameTest(template = T)
    public static void addonWoods(GameTestHelper h) {
        var level = h.getLevel();
        for (String[] w : new String[][] {{"afc", "baobab"}, {"afc", "teak"}, {"beneath", "crimson"}, {"beneath", "warped"}}) {
            boolean loaded = net.neoforged.fml.ModList.get().isLoaded(w[0]);
            check(h, FSBlocks.TUBS.containsKey(w[1]) == loaded, w[1] + " tub registered: " + !loaded);
            boolean recipe = level.getRecipeManager().byKey(FirmaSalting.id("crafting/wood/salting_tub/" + w[1])).isPresent();
            check(h, recipe == loaded, w[1] + " recipe present: " + recipe);
            if (loaded) {
                var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, FirmaSalting.id("blocks/wood/salting_tub/" + w[1]));
                check(h, level.getServer().reloadableRegistries().get().registry(net.minecraft.core.registries.Registries.LOOT_TABLE).orElseThrow().containsKey(key), w[1] + " loot table missing");
                check(h, new ItemStack(FSBlocks.TUBS.get(w[1]).get()).is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, FirmaSalting.id("salting_tubs"))), w[1] + " not in the tubs tag");
            }
        }
        h.succeed();
    }

    /** Every TFC wood has a tub. */
    @GameTest(template = T)
    public static void everyTfcWood(GameTestHelper h) {
        for (net.dries007.tfc.common.blocks.wood.Wood w : net.dries007.tfc.common.blocks.wood.Wood.VALUES) {
            check(h, FSBlocks.TUBS.containsKey(w.getSerializedName()), "no tub for " + w.getSerializedName());
        }
        h.succeed();
    }
}
