package dev.travelboy.firmasalting.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import dev.travelboy.firmasalting.FirmaSalting;
import dev.travelboy.firmasalting.block.SaltBarrelBlockEntity;
import dev.travelboy.firmasalting.block.SaltingTubBlockEntity;

/** One block entity type for every wood's tub, and one for every wood's barrel. */
public final class FSBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, FirmaSalting.MOD_ID);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SaltingTubBlockEntity>> SALTING_TUB =
        TYPES.register("salting_tub", () -> BlockEntityType.Builder.of(SaltingTubBlockEntity::new,
            FSBlocks.TUBS.values().stream().map(h -> (Block) h.get()).toArray(Block[]::new)).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SaltBarrelBlockEntity>> SALT_BARREL =
        TYPES.register("salt_barrel", () -> BlockEntityType.Builder.of(SaltBarrelBlockEntity::new,
            FSBlocks.BARRELS.values().stream().map(h -> (Block) h.get()).toArray(Block[]::new)).build(null));

    private FSBlockEntities() {}
}
