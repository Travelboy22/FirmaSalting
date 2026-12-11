package dev.travelboy.firmasalting.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import dev.travelboy.firmasalting.registry.FSBlockEntities;

/**
 * The Salting Tub: a low wooden tub with six food slots and a salt slot. Use it to open its menu; sneak-use with an
 * empty hand seals or opens it, like TFC's barrel. The block states only drive the model:
 * {@code sealed} puts the lid on, {@code salt} shows a layer of salt in the open tub.
 * All the logic is in {@link SaltingTubBlockEntity}.
 */
public class SaltingTubBlock extends BaseEntityBlock {
    public static final MapCodec<SaltingTubBlock> CODEC = simpleCodec(SaltingTubBlock::new);
    public static final BooleanProperty SEALED = BooleanProperty.create("sealed");
    public static final BooleanProperty SALT = BooleanProperty.create("salt");

    private static final VoxelShape SHAPE_OPEN = Shapes.or(
        box(1, 0, 1, 15, 1, 15),
        box(1, 1, 1, 15, 10, 2), box(1, 1, 14, 15, 10, 15),
        box(1, 1, 2, 2, 10, 14), box(14, 1, 2, 15, 10, 14));
    private static final VoxelShape SHAPE_SEALED = Shapes.or(box(1, 0, 1, 15, 11, 15), box(7, 11, 6, 9, 12, 10));

    public SaltingTubBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SEALED, false).setValue(SALT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SEALED, SALT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SEALED) ? SHAPE_SEALED : SHAPE_OPEN;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SaltingTubBlockEntity tub)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (player.isShiftKeyDown()) {
                tub.toggleSeal(player);
            } else if (player instanceof ServerPlayer sp) {
                sp.openMenu(tub, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SaltingTubBlockEntity tub) {
            tub.dropContents();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** Comparators read 0 for empty, 1 open with food, 2 curing, 3 cured. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof SaltingTubBlockEntity tub ? tub.comparatorSignal() : 0;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SaltingTubBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, FSBlockEntities.SALTING_TUB.get(), SaltingTubBlockEntity::serverTick);
    }
}
