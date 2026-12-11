package dev.travelboy.firmasalting.block;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.dries007.tfc.common.component.food.FoodCapability;
import net.dries007.tfc.common.component.food.FoodTraits;
import net.dries007.tfc.util.calendar.Calendars;
import net.dries007.tfc.util.calendar.ICalendar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import dev.travelboy.firmasalting.FSConfig;
import dev.travelboy.firmasalting.api.SaltCureEvent;
import dev.travelboy.firmasalting.api.TubSealEvent;
import dev.travelboy.firmasalting.menu.SaltingTubMenu;
import dev.travelboy.firmasalting.recipe.SaltCuringRecipe;
import dev.travelboy.firmasalting.registry.FSBlockEntities;
import dev.travelboy.firmasalting.registry.FSRecipes;

/**
 * State and logic of a Salting Tub.
 *
 * <p>Life of a cure:
 * <ol>
 *   <li>Open: the player puts raw food in the six food slots (only items with a {@code firmasalting:salt_curing}
 *       recipe fit) and salt in the salt slot.</li>
 *   <li>Seal ({@link #toggleSeal}): checked first, then the tub notes the TFC calendar tick it was sealed and when the
 *       cure ends (the longest recipe among its stacks). Food gets TFC's Preserved trait while sealed, as in a sealed
 *       barrel. Nothing can go in or out while sealed.</li>
 *   <li>Cure ({@link #serverTick}): once TFC's calendar passes the end tick, every curable stack gets its recipe's
 *       trait and the salt is used up. This is measured on the calendar, so time spent unloaded, slept through or
 *       skipped with TFC's time commands counts in full.</li>
 *   <li>Open again: the Preserved trait comes off. Opening before the cure ends cancels it; no salt is used.</li>
 * </ol>
 */
public class SaltingTubBlockEntity extends BlockEntity implements MenuProvider {
    public static final int FOOD_SLOTS = 6;
    public static final int SALT_SLOT = 6;
    public static final int SLOTS = 7;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == SALT_SLOT ? isSalt(stack) : isCurable(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    };

    /** What hoppers and pipes see: nothing while sealed (or when automation is off), the plain slots otherwise. */
    private final IItemHandler automation = new IItemHandler() {
        private boolean closed() {
            return sealed || !FSConfig.get(FSConfig.AUTOMATION);
        }

        @Override public int getSlots() { return SLOTS; }
        @Override public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(slot); }
        @Override public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return !closed() && inventory.isItemValid(slot, stack); }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return closed() ? stack : inventory.insertItem(slot, stack, simulate);
        }

        /** Only cured (or no longer curable) food comes out, so a hopper does not empty a tub that is being filled. */
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (closed() || slot == SALT_SLOT || isCurable(inventory.getStackInSlot(slot))) return ItemStack.EMPTY;
            return inventory.extractItem(slot, amount, simulate);
        }
    };

    private boolean sealed;
    private boolean cured;
    private long sealTick;
    private long endTick;

    public SaltingTubBlockEntity(BlockPos pos, BlockState state) {
        super(FSBlockEntities.SALTING_TUB.get(), pos, state);
    }

    public ItemStackHandler inventory() { return inventory; }
    public IItemHandler automationHandler() { return automation; }
    public boolean isSealed() { return sealed; }
    public boolean isCured() { return cured; }
    public long sealTick() { return sealTick; }
    public long endTick() { return endTick; }

    // ---------------------------------------------------------------- slot rules

    public boolean isCurable(ItemStack stack) {
        return level != null && !stack.isEmpty() && SaltCuringRecipe.find(level, stack).isPresent();
    }

    /** Salt is whatever any curing recipe takes as salt (by default the tag firmasalting:curing_salt). */
    public boolean isSalt(ItemStack stack) {
        if (level == null || stack.isEmpty()) return false;
        for (RecipeHolder<SaltCuringRecipe> r : level.getRecipeManager().getAllRecipesFor(FSRecipes.SALT_CURING.get())) {
            if (r.value().salt().test(stack)) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- planning

    /** What sealing the tub now would do: the stacks that would cure, the salt needed and the cure time. */
    public record Plan(List<Integer> slots, int salt, double hours, @Nullable Component problem) {}

    public Plan plan() {
        List<Integer> slots = new ArrayList<>();
        Map<Ingredient, Integer> saltBySort = new LinkedHashMap<>();
        double hours = 0;
        if (level == null) return new Plan(slots, 0, 0, Component.translatable("firmasalting.tub.nothing"));
        for (int i = 0; i < FOOD_SLOTS; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            Optional<RecipeHolder<SaltCuringRecipe>> recipe = SaltCuringRecipe.find(level, stack);
            if (recipe.isEmpty()) continue;
            SaltCuringRecipe r = recipe.get().value();
            slots.add(i);
            saltBySort.merge(r.salt(), r.saltFor(stack.getCount()), Integer::sum);
            hours = Math.max(hours, r.hours());
        }
        int salt = saltBySort.values().stream().mapToInt(Integer::intValue).sum();
        if (slots.isEmpty()) return new Plan(slots, 0, 0, Component.translatable("firmasalting.tub.nothing"));
        ItemStack saltStack = inventory.getStackInSlot(SALT_SLOT);
        for (Ingredient kind : saltBySort.keySet()) {
            if (!kind.test(saltStack)) return new Plan(slots, salt, hours, Component.translatable("firmasalting.tub.need_salt", salt));
        }
        if (saltStack.getCount() < salt) {
            return new Plan(slots, salt, hours, Component.translatable("firmasalting.tub.need_salt", salt));
        }
        return new Plan(slots, salt, hours, null);
    }

    // ---------------------------------------------------------------- sealing

    /** Seals an open tub (after checking it can cure) or opens a sealed one. Messages go to the player's action bar. */
    public void toggleSeal(Player player) {
        if (level == null || level.isClientSide) return;
        if (sealed) {
            unseal();
            player.displayClientMessage(Component.translatable(cured ? "firmasalting.tub.opened_cured" : "firmasalting.tub.opened"), true);
            cured = false;
            changed();
            return;
        }
        Plan plan = plan();
        if (plan.problem() != null) {
            player.displayClientMessage(plan.problem(), true);
            return;
        }
        long ticks = Math.max(0, (long) Math.ceil(plan.hours() * Calendars.get(level).getTicksInHour()));
        TubSealEvent event = NeoForge.EVENT_BUS.post(new TubSealEvent((ServerLevel) level, worldPosition, player, ticks));
        if (event.isCanceled()) {
            if (event.getMessage() != null) player.displayClientMessage(event.getMessage(), true);
            return;
        }
        seal(Math.max(0, event.getDurationTicks()));
        player.displayClientMessage(Component.translatable("firmasalting.tub.sealed", hoursText(plan.hours())), true);
    }

    /** Seals without any checks or event; {@link #toggleSeal} is the player path. Also used by the GameTests. */
    public void seal(long durationTicks) {
        if (level == null) return;
        sealed = true;
        cured = false;
        sealTick = Calendars.get(level).getTicks();
        endTick = sealTick + durationTicks;
        if (FSConfig.get(FSConfig.PRESERVE_WHILE_SEALED)) {
            for (int i = 0; i < FOOD_SLOTS; i++) {
                ItemStack s = inventory.getStackInSlot(i);
                if (FoodCapability.has(s)) inventory.setStackInSlot(i, FoodCapability.applyTrait(s.copy(), FoodTraits.PRESERVED));
            }
        }
        level.playSound(null, worldPosition, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 1.0F, 0.9F);
        changed();
    }

    private void unseal() {
        sealed = false;
        sealTick = 0;
        endTick = 0;
        // Always taken off (also when the config changed while sealed), as TFC's barrel does.
        for (int i = 0; i < FOOD_SLOTS; i++) {
            ItemStack s = inventory.getStackInSlot(i);
            if (FoodCapability.has(s) && FoodCapability.hasTrait(s, FoodTraits.PRESERVED)) {
                inventory.setStackInSlot(i, FoodCapability.removeTrait(s.copy(), FoodTraits.PRESERVED));
            }
        }
        if (level != null) level.playSound(null, worldPosition, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 1.0F, 0.9F);
    }

    // ---------------------------------------------------------------- curing

    public static void serverTick(Level level, BlockPos pos, BlockState state, SaltingTubBlockEntity tub) {
        if (!tub.sealed || tub.cured) return;
        if (level.getGameTime() % FSConfig.get(FSConfig.CHECK_INTERVAL) != 0) return;
        if (Calendars.get(level).getTicks() >= tub.endTick) tub.finishCure();
    }

    /** Cures every curable stack and uses up the salt. Rotten food and stacks whose event is cancelled are left. */
    public void finishCure() {
        if (level == null || !sealed || cured) return;
        int saltUsed = 0;
        for (int i = 0; i < FOOD_SLOTS; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack.isEmpty() || FoodCapability.isRotten(stack)) continue;
            // Match against the food without the temporary Preserved trait, as it was put in.
            ItemStack plain = FoodCapability.removeTrait(stack.copy(), FoodTraits.PRESERVED);
            Optional<RecipeHolder<SaltCuringRecipe>> recipe = SaltCuringRecipe.find(level, plain);
            if (recipe.isEmpty()) continue;
            SaltCuringRecipe r = recipe.get().value();
            ItemStack out = r.cure(stack);
            SaltCureEvent event = NeoForge.EVENT_BUS.post(new SaltCureEvent((ServerLevel) level, worldPosition, plain, out));
            if (event.isCanceled()) continue;
            inventory.setStackInSlot(i, event.getOutput());
            saltUsed += r.saltFor(stack.getCount());
        }
        inventory.extractItem(SALT_SLOT, saltUsed, false);
        cured = true;
        changed();
    }

    // ---------------------------------------------------------------- misc

    public int comparatorSignal() {
        if (sealed) return cured ? 3 : 2;
        for (int i = 0; i < FOOD_SLOTS; i++) if (!inventory.getStackInSlot(i).isEmpty()) return 1;
        return 0;
    }

    /** Drops everything when the tub is broken; a sealed tub's food loses the Preserved trait first. */
    public void dropContents() {
        if (level == null) return;
        if (sealed) unseal();
        NonNullList<ItemStack> all = NonNullList.create();
        for (int i = 0; i < SLOTS; i++) all.add(inventory.getStackInSlot(i));
        Containers.dropContents(level, worldPosition, all);
    }

    public static Component hoursText(double hours) {
        long h = (long) Math.ceil(hours - 1e-9);
        if (h >= ICalendar.HOURS_IN_DAY * 2L && h % ICalendar.HOURS_IN_DAY == 0) {
            return Component.translatable("firmasalting.time.days", h / ICalendar.HOURS_IN_DAY);
        }
        return Component.translatable("firmasalting.time.hours", h);
    }

    private void changed() {
        setChanged();
        if (level == null || level.isClientSide) return;
        BlockState state = getBlockState();
        BlockState want = state.setValue(SaltingTubBlock.SEALED, sealed)
            .setValue(SaltingTubBlock.SALT, !inventory.getStackInSlot(SALT_SLOT).isEmpty());
        if (want != state) level.setBlock(worldPosition, want, 3);
        level.sendBlockUpdated(worldPosition, want, want, 3);
        level.updateNeighbourForOutputSignal(worldPosition, want.getBlock());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", inventory.serializeNBT(registries));
        tag.putBoolean("sealed", sealed);
        tag.putBoolean("cured", cured);
        tag.putLong("sealTick", sealTick);
        tag.putLong("endTick", endTick);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        sealed = tag.getBoolean("sealed");
        cured = tag.getBoolean("cured");
        sealTick = tag.getLong("sealTick");
        endTick = tag.getLong("endTick");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new SaltingTubMenu(id, playerInventory, this);
    }
}
