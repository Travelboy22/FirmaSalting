package dev.travelboy.firmasalting.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import dev.travelboy.firmasalting.FSConfig;
import dev.travelboy.firmasalting.FirmaSalting;
import dev.travelboy.firmasalting.menu.SaltBarrelMenu;
import dev.travelboy.firmasalting.packing.SaltPacking;
import dev.travelboy.firmasalting.registry.FSBlockEntities;

/**
 * State and logic of a Salt Barrel.
 *
 * <ul>
 *   <li>Filling: {@link #addSalt} counts salt up to the server config's {@code saltToFill} (16 by default); the block
 *       state shows it in 8 layers. The salt is never used up; breaking the barrel drops it.</li>
 *   <li>Full and open: nine slots that take only Salt-Cured food. Open, it is only storage: the food spoils at its
 *       usual rate.</li>
 *   <li>Sealed ({@link #toggleSeal}, the menu's Seal button or sneak-use with an empty hand): the lid goes on, every
 *       stack is packed ({@link SaltPacking#pack}) and nothing can go in or out. Opening it unpacks every stack
 *       ({@link SaltPacking#unpack}); so does breaking it. Only a full barrel can be sealed.</li>
 * </ul>
 */
public class SaltBarrelBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SLOTS = 9;
    public static final TagKey<Item> SALT_TAG = TagKey.create(Registries.ITEM, FirmaSalting.id("curing_salt"));
    private static final ResourceLocation SALT_DROP = ResourceLocation.fromNamespaceAndPath("tfc", "powder/salt");

    private final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return SaltPacking.isPacked(stack) || (isFull() && SaltPacking.canPack(stack));
        }

        /** What comes out is always unpacked (only a broken or misused barrel lets packed food out at all). */
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack out = super.extractItem(slot, amount, simulate);
            return level == null ? out : SaltPacking.unpack(out, level);
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    };

    /** Hoppers and pipes: slots 0 to 8 are the food (in when full, out; nothing while sealed), slot 9 takes salt while not full. */
    private final IItemHandler automation = new IItemHandler() {
        private boolean off() {
            return sealed || !FSConfig.get(FSConfig.AUTOMATION);
        }

        @Override public int getSlots() { return SLOTS + 1; }
        @Override public ItemStack getStackInSlot(int slot) { return slot < SLOTS ? inventory.getStackInSlot(slot) : ItemStack.EMPTY; }
        @Override public int getSlotLimit(int slot) { return slot < SLOTS ? inventory.getSlotLimit(slot) : 64; }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (off()) return false;
            return slot < SLOTS ? !SaltPacking.isPacked(stack) && inventory.isItemValid(slot, stack) : !isFull() && isSalt(stack);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (off() || stack.isEmpty() || !isItemValid(slot, stack)) return stack;
            if (slot < SLOTS) return inventory.insertItem(slot, stack, simulate);
            int fits = Math.min(stack.getCount(), capacity() - salt);
            if (!simulate) addSalt(fits);
            return stack.copyWithCount(stack.getCount() - fits);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return off() || slot >= SLOTS ? ItemStack.EMPTY : inventory.extractItem(slot, amount, simulate);
        }
    };

    private int salt;
    private boolean sealed;

    public SaltBarrelBlockEntity(BlockPos pos, BlockState state) {
        super(FSBlockEntities.SALT_BARREL.get(), pos, state);
    }

    public ItemStackHandler inventory() { return inventory; }
    public IItemHandler automationHandler() { return automation; }
    public int salt() { return salt; }
    public boolean isSealed() { return sealed; }

    public static int capacity() {
        return FSConfig.get(FSConfig.BARREL_SALT);
    }

    public boolean isFull() {
        return salt >= capacity();
    }

    public static boolean isSalt(ItemStack stack) {
        return !stack.isEmpty() && stack.is(SALT_TAG);
    }

    /** Adds up to {@code count} salt; returns how much went in. */
    public int addSalt(int count) {
        int add = Math.max(0, Math.min(count, capacity() - salt));
        if (add > 0) {
            salt += add;
            if (level != null) {
                level.playSound(null, worldPosition, isFull() ? SoundEvents.COMPOSTER_READY : SoundEvents.COMPOSTER_FILL_SUCCESS, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            changed();
        }
        return add;
    }

    public int layers() {
        if (isFull()) return SaltBarrelBlock.MAX_LAYERS;
        return Math.min(SaltBarrelBlock.MAX_LAYERS - 1, salt * SaltBarrelBlock.MAX_LAYERS / capacity());
    }

    /** Seals a full barrel or opens a sealed one. Messages go to the player's action bar. */
    public void toggleSeal(Player player) {
        if (level == null || level.isClientSide) return;
        if (sealed) {
            unseal();
            player.displayClientMessage(Component.translatable("firmasalting.barrel.opened"), true);
        } else if (!isFull()) {
            player.displayClientMessage(fillMessage(), true);
        } else {
            seal();
            player.displayClientMessage(Component.translatable("firmasalting.barrel.sealed"), true);
        }
    }

    /** Puts the lid on and packs every stack. Also used by the GameTests. */
    public void seal() {
        if (level == null || sealed) return;
        sealed = true;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack s = inventory.getStackInSlot(i);
            if (SaltPacking.canPack(s)) inventory.setStackInSlot(i, SaltPacking.pack(s, level));
        }
        level.playSound(null, worldPosition, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 1.0F, 0.9F);
        changed();
    }

    /** Takes the lid off and unpacks every stack. */
    public void unseal() {
        if (level == null || !sealed) return;
        sealed = false;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack s = inventory.getStackInSlot(i);
            if (SaltPacking.isPacked(s)) inventory.setStackInSlot(i, SaltPacking.unpack(s, level));
        }
        level.playSound(null, worldPosition, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 1.0F, 0.9F);
        changed();
    }

    public Component fillMessage() {
        return Component.translatable("firmasalting.barrel.fill", salt, capacity());
    }

    public int comparatorSignal() {
        if (!isFull()) return layers();
        int used = 0;
        for (int i = 0; i < SLOTS; i++) if (!inventory.getStackInSlot(i).isEmpty()) used++;
        return SaltBarrelBlock.MAX_LAYERS + (used * 7 + SLOTS - 1) / SLOTS;
    }

    /** Drops the food (unpacked) and the salt when the barrel is broken. */
    public void dropContents() {
        if (level == null) return;
        NonNullList<ItemStack> all = NonNullList.create();
        for (int i = 0; i < SLOTS; i++) {
            ItemStack s = inventory.getStackInSlot(i);
            if (!s.isEmpty()) all.add(SaltPacking.unpack(s, level));
        }
        Item saltItem = BuiltInRegistries.ITEM.get(SALT_DROP);
        int left = salt;
        while (left > 0) {
            int n = Math.min(left, saltItem.getDefaultMaxStackSize());
            all.add(new ItemStack(saltItem, n));
            left -= n;
        }
        // the block is already gone; the block entity is discarded next, so nothing is cleared here (changed() would
        // put the block back)
        Containers.dropContents(level, worldPosition, all);
    }

    private void changed() {
        setChanged();
        if (level == null || level.isClientSide) return;
        BlockState state = getBlockState();
        BlockState want = state.hasProperty(SaltBarrelBlock.LAYERS)
            ? state.setValue(SaltBarrelBlock.LAYERS, layers()).setValue(SaltBarrelBlock.SEALED, sealed) : state;
        if (want != state) level.setBlock(worldPosition, want, 3);
        level.sendBlockUpdated(worldPosition, want, want, 3);
        level.updateNeighbourForOutputSignal(worldPosition, want.getBlock());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", inventory.serializeNBT(registries));
        tag.putInt("salt", salt);
        tag.putBoolean("sealed", sealed);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("inventory")) inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        salt = tag.getInt("salt");
        sealed = tag.getBoolean("sealed");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putInt("salt", salt);
        tag.putBoolean("sealed", sealed);
        return tag;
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
        return new SaltBarrelMenu(id, playerInventory, this);
    }
}
