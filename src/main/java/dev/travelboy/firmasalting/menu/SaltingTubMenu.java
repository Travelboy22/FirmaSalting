package dev.travelboy.firmasalting.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

import dev.travelboy.firmasalting.block.SaltingTubBlockEntity;
import dev.travelboy.firmasalting.registry.FSMenus;

/**
 * The tub's menu: six food slots (2 rows of 3), one salt slot, the player's inventory, and one button (id 0) that
 * seals or opens the tub. The tub's state (sealed, cure times) reaches the client through the block entity's
 * update packet, so the menu carries no extra data.
 */
public class SaltingTubMenu extends AbstractContainerMenu {
    public static final int BUTTON_SEAL = 0;
    public static final int FOOD_X = 26, FOOD_Y = 18, SALT_X = 98, SALT_Y = 27;

    private final SaltingTubBlockEntity tub;

    public SaltingTubMenu(int id, Inventory playerInventory, SaltingTubBlockEntity tub) {
        super(FSMenus.SALTING_TUB.get(), id);
        this.tub = tub;
        for (int r = 0; r < 2; r++) {
            for (int c = 0; c < 3; c++) {
                addSlot(new TubSlot(r * 3 + c, FOOD_X + c * 18, FOOD_Y + r * 18));
            }
        }
        addSlot(new TubSlot(SaltingTubBlockEntity.SALT_SLOT, SALT_X, SALT_Y));
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) addSlot(new Slot(playerInventory, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
        }
        for (int c = 0; c < 9; c++) addSlot(new Slot(playerInventory, c, 8 + c * 18, 142));
    }

    public static SaltingTubMenu fromNetwork(int id, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        if (playerInventory.player.level().getBlockEntity(pos) instanceof SaltingTubBlockEntity tub) {
            return new SaltingTubMenu(id, playerInventory, tub);
        }
        throw new IllegalStateException("No salting tub at " + pos);
    }

    public SaltingTubBlockEntity tub() {
        return tub;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_SEAL) {
            tub.toggleSeal(player);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int tubEnd = SaltingTubBlockEntity.SLOTS;
        if (index < tubEnd) {
            if (!moveItemStackTo(stack, tubEnd, slots.size(), true)) return ItemStack.EMPTY;
        } else if (tub.isSealed()) {
            return ItemStack.EMPTY;
        } else if (tub.isSalt(stack)) {
            if (!moveItemStackTo(stack, SaltingTubBlockEntity.SALT_SLOT, tubEnd, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, SaltingTubBlockEntity.FOOD_SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return !tub.isRemoved() && player.distanceToSqr(tub.getBlockPos().getCenter()) <= 64;
    }

    /** A tub slot that is locked while the tub is sealed, and hidden then for the food slots (the lid covers them). */
    private class TubSlot extends SlotItemHandler {
        TubSlot(int index, int x, int y) {
            super(tub.inventory(), index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !tub.isSealed() && super.mayPlace(stack);
        }

        @Override
        public boolean mayPickup(Player player) {
            return !tub.isSealed() && super.mayPickup(player);
        }

        @Override
        public boolean isActive() {
            return getSlotIndex() == SaltingTubBlockEntity.SALT_SLOT || !tub.isSealed();
        }
    }
}
