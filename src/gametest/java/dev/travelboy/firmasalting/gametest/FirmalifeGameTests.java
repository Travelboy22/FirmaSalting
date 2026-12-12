package dev.travelboy.firmasalting.gametest;

import net.dries007.tfc.common.blockentities.InventoryBlockEntity;
import net.dries007.tfc.common.component.food.FoodCapability;
import net.dries007.tfc.common.component.food.FoodTrait;
import net.dries007.tfc.common.component.food.FoodTraits;
import net.dries007.tfc.common.recipes.ItemRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import dev.travelboy.firmasalting.FirmaSalting;
import dev.travelboy.firmasalting.packing.SaltPacking;
import dev.travelboy.firmasalting.recipe.SaltCuringRecipe;
import dev.travelboy.firmasalting.registry.FSTraits;

/**
 * Firmalife compatibility (gradlew runGameTestServer -PwithFirmalife). Firmalife is not a compile dependency, so its
 * smoking recipe and food shelf are reached by reflection; without Firmalife these tests pass at once.
 */
@GameTestHolder(FirmaSalting.MOD_ID)
@PrefixGameTestTemplate(false)
public class FirmalifeGameTests {
    private static final String T = "floor";
    private static final BlockPos SHELF = new BlockPos(2, 2, 2);

    private static boolean firmalife() {
        return ModList.get().isLoaded("firmalife");
    }

    private static Holder<FoodTrait> trait(String id) {
        return FoodTraits.REGISTRY.getHolder(ResourceKey.create(FoodTraits.KEY, ResourceLocation.parse(id))).orElseThrow();
    }

    private static ItemStack food(String id, int count) {
        ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)), count);
        return FoodCapability.setCreatedNow(s);
    }

    private static boolean has(ItemStack s, Holder<FoodTrait> t) {
        return FoodCapability.has(s) && FoodCapability.hasTrait(s, t);
    }

    private static float rate(ItemStack s) {
        return FoodCapability.get(s).getDecayDateModifier();
    }

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) h.fail(what);
    }

    /** Firmalife's smoking recipe for this stack, or null. */
    private static ItemRecipe smoking(ItemStack stack) throws Exception {
        Class<?> c = Class.forName("com.eerussianguy.firmalife.common.recipes.SmokingRecipe");
        return (ItemRecipe) c.getMethod("getRecipe", ItemStack.class).invoke(null, stack);
    }

    /** Salt-Cured, brined raw fish can still be smoked; Smoked then stacks with Salt-Cured. */
    @GameTest(template = T)
    public static void smokingCuredFood(GameTestHelper h) throws Exception {
        if (!firmalife()) { h.succeed(); return; }
        ItemStack cod = FoodCapability.applyTrait(food("tfc:food/cod", 1), FSTraits.SALT_CURED);
        cod = FoodCapability.applyTrait(cod, FoodTraits.BRINED);
        ItemRecipe r = smoking(cod);
        check(h, r != null, "Firmalife has no smoking recipe for brined Salt-Cured cod");
        ItemStack smoked = r.assemble(cod);
        Holder<FoodTrait> smokedTrait = trait("firmalife:smoked");
        check(h, has(smoked, smokedTrait) && has(smoked, FSTraits.SALT_CURED) && has(smoked, FoodTraits.BRINED), "smoking lost a trait");
        float ratio = rate(smoked) / rate(cod);
        check(h, Math.abs(ratio - 1 / 0.7f) < 0.02, "Smoked did not stack with Salt-Cured: life x" + ratio);
        h.succeed();
    }

    /** Smoked raw meat can go in the tub, and curing keeps Smoked. */
    @GameTest(template = T)
    public static void curingSmokedFood(GameTestHelper h) throws Exception {
        if (!firmalife()) { h.succeed(); return; }
        ItemStack pork = FoodCapability.applyTrait(food("tfc:food/pork", 1), FoodTraits.BRINED);
        pork = smoking(pork).assemble(pork);
        Holder<FoodTrait> smokedTrait = trait("firmalife:smoked");
        check(h, has(pork, smokedTrait), "pork was not smoked");
        var recipe = SaltCuringRecipe.find(h.getLevel(), pork);
        check(h, recipe.isPresent(), "smoked pork cannot be salt-cured");
        ItemStack cured = recipe.get().value().cure(pork);
        check(h, has(cured, smokedTrait) && has(cured, FSTraits.SALT_CURED), "curing lost Smoked");
        h.succeed();
    }

    /** A cellar food shelf adds its trait to Salt-Cured food and it stacks; the barrel keeps Firmalife traits. */
    @GameTest(template = T)
    public static void shelfAndBarrel(GameTestHelper h) throws Exception {
        if (!firmalife()) { h.succeed(); return; }
        h.setBlock(SHELF, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("firmalife:wood/food_shelf/oak")));
        BlockEntity be = h.getBlockEntity(SHELF);
        ItemStack cod = FoodCapability.applyTrait(food("tfc:food/cod", 4), FSTraits.SALT_CURED);
        float before = rate(cod);
        var inv = ((InventoryBlockEntity<?>) be).getInventory();
        inv.setStackInSlot(0, cod.copy());
        be.getClass().getMethod("updatePreservation", boolean.class).invoke(be, true);
        ItemStack shelved = inv.getStackInSlot(0);
        @SuppressWarnings("unchecked")
        Holder<FoodTrait> shelfTrait = (Holder<FoodTrait>) be.getClass().getMethod("getFoodTrait").invoke(be);
        check(h, has(shelved, shelfTrait) && has(shelved, FSTraits.SALT_CURED), "the shelf did not add " + shelfTrait.getRegisteredName() + " to cured cod");
        float ratio = rate(shelved) / before;
        check(h, ratio > 1.5f, "the shelf trait did not stack with Salt-Cured: life x" + ratio);

        ItemStack packed = SaltPacking.pack(shelved, h.getLevel());
        check(h, SaltPacking.isPacked(packed), "shelved cured cod cannot be packed");
        ItemStack out = SaltPacking.unpack(packed, h.getLevel());
        check(h, has(out, shelfTrait) && has(out, FSTraits.SALT_CURED) && !has(out, FSTraits.SALT_PACKED), "packing lost a Firmalife trait");
        h.succeed();
    }
}
