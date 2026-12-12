package dev.travelboy.firmasalting.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The Salt Barrel: filled with salt like a composter (use salt on it; sneak to put in the whole stack), it shows the
 * salt rising in 8 layers. Once full, using it opens a 9-slot inventory for Salt-Cured food; sealing it (the Seal
 * button, or sneak-use with an empty hand, like TFC's barrel) puts the lid on, and only then does the food keep 1 to 2
 * TFC years. The salt is never used up. All the logic is in {@link SaltBarrelBlockEntity}.
 */
public class SaltBarrelBlock extends BaseEntityBlock {
    public static final MapCodec<SaltBarrelBlock> CODEC = simpleCodec(SaltBarrelBlock::new);
    public static final int MAX_LAYERS = 8;
    public static final IntegerProperty LAYERS = IntegerProperty.create("layers", 0, MAX_LAYERS);
    public static final BooleanProperty SEALED = BooleanProperty.create("sealed");

    private static final VoxelShape SHAPE = Shapes.or(
        box(1, 0, 1, 15, 1, 15),
        box(1, 1, 1, 15, 16, 2), box(1, 1, 14, 15, 16, 15),
        box(1, 1, 2, 2, 16, 14), box(14, 1, 2, 15, 16, 14));

    public SaltBarrelBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LAYERS, 0).setValue(SEALED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LAYERS, SEALED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** Salt goes in while the barrel is not full; anything else falls through to opening it. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SaltBarrelBlockEntity barrel) || barrel.isFull() || !SaltBarrelBlockEntity.isSalt(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            int want = player.isShiftKeyDown() ? stack.getCount() : 1;
            int added = barrel.addSalt(want);
            if (!player.getAbilities().instabuild) stack.shrink(added);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Sneak-use with an item normally skips the block, so sneak-pouring a stack of salt is let through here
     * (registered on the NeoForge event bus in {@link dev.travelboy.firmasalting.FirmaSalting}).
     */
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity().isShiftKeyDown() && SaltBarrelBlockEntity.isSalt(event.getItemStack())
            && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof SaltBarrelBlock) {
            event.setUseBlock(TriState.TRUE);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SaltBarrelBlockEntity barrel)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (player.isShiftKeyDown()) {
                barrel.toggleSeal(player);
            } else if (barrel.isFull() && player instanceof ServerPlayer sp) {
                sp.openMenu(barrel, pos);
            } else {
                player.displayClientMessage(barrel.fillMessage(), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SaltBarrelBlockEntity barrel) {
            barrel.dropContents();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** Comparators read the salt layers, 0 to 8, like a composter; a full barrel with food in it reads 9 and up. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof SaltBarrelBlockEntity barrel ? barrel.comparatorSignal() : 0;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SaltBarrelBlockEntity(pos, state);
    }
}
