package dev.travelboy.firmasalting.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

import dev.travelboy.firmasalting.block.SaltBarrelBlockEntity;
import dev.travelboy.firmasalting.packing.SaltPacking;
import dev.travelboy.firmasalting.registry.FSMenus;

/**
 * The full Salt Barrel's menu: nine food slots in a 3x3 grid, the player's inventory and one button (id 0) that seals
 * or opens the barrel. The slots are locked while sealed. As a safety net, after every click the cursor and the
 * player's inventory are checked so packed food can never leave the barrel another way.
 */
public class SaltBarrelMenu extends AbstractContainerMenu {
    public static final int GRID_X = 62, GRID_Y = 17;
    public static final int BUTTON_SEAL = 0;

    private final SaltBarrelBlockEntity barrel;
    private final Inventory playerInventory;

    public SaltBarrelMenu(int id, Inventory playerInventory, SaltBarrelBlockEntity barrel) {
        super(FSMenus.SALT_BARREL.get(), id);
        this.barrel = barrel;
        this.playerInventory = playerInventory;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) addSlot(new BarrelSlot(r * 3 + c, GRID_X + c * 18, GRID_Y + r * 18));
        }
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) addSlot(new Slot(playerInventory, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
        }
        for (int c = 0; c < 9; c++) addSlot(new Slot(playerInventory, c, 8 + c * 18, 142));
    }

    public static SaltBarrelMenu fromNetwork(int id, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        if (playerInventory.player.level().getBlockEntity(pos) instanceof SaltBarrelBlockEntity barrel) {
            return new SaltBarrelMenu(id, playerInventory, barrel);
        }
        throw new IllegalStateException("No salt barrel at " + pos);
    }

    public SaltBarrelBlockEntity barrel() {
        return barrel;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_SEAL) {
            barrel.toggleSeal(player);
            return true;
        }
        return false;
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        super.clicked(slotId, button, clickType, player);
        if (player.level().isClientSide) return;
        ItemStack carried = getCarried();
        if (SaltPacking.isPacked(carried)) setCarried(SaltPacking.unpack(carried, player.level()));
        for (int i = 0; i < playerInventory.getContainerSize(); i++) {
            ItemStack s = playerInventory.getItem(i);
            if (SaltPacking.isPacked(s)) playerInventory.setItem(i, SaltPacking.unpack(s, player.level()));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        if (barrel.isSealed()) return ItemStack.EMPTY;
        if (index < SaltBarrelBlockEntity.SLOTS) {
            // out: move an unpacked copy, then take that many out of the barrel through its handler
            ItemStack moving = SaltPacking.unpack(slot.getItem().copy(), player.level());
            int before = moving.getCount();
            if (!moveItemStackTo(moving, SaltBarrelBlockEntity.SLOTS, slots.size(), true)) return ItemStack.EMPTY;
            slot.remove(before - moving.getCount());
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (!moveItemStackTo(stack, 0, SaltBarrelBlockEntity.SLOTS, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return !barrel.isRemoved() && player.distanceToSqr(barrel.getBlockPos().getCenter()) <= 64;
    }

    /** A barrel slot, locked while the barrel is sealed. */
    private class BarrelSlot extends SlotItemHandler {
        BarrelSlot(int index, int x, int y) {
            super(barrel.inventory(), index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !barrel.isSealed() && super.mayPlace(stack);
        }

        @Override
        public boolean mayPickup(Player player) {
            return !barrel.isSealed() && super.mayPickup(player);
        }
    }
}
