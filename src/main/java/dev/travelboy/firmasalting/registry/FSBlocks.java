package dev.travelboy.firmasalting.registry;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import dev.travelboy.firmasalting.FirmaSalting;
import dev.travelboy.firmasalting.block.SaltBarrelBlock;
import dev.travelboy.firmasalting.block.SaltingTubBlock;

/** One Salting Tub and one Salt Barrel per wood in {@link FSWoods#loaded()}, id {@code firmasalting:wood/salting_tub/<wood>}. */
public final class FSBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, FirmaSalting.MOD_ID);

    /** Wood name to tub, in registration order (TFC woods first). */
    public static final Map<String, DeferredHolder<Block, SaltingTubBlock>> TUBS = new LinkedHashMap<>();

    /** Wood name to Salt Barrel ({@code firmasalting:wood/salt_barrel/<wood>}), same woods and order as the tubs. */
    public static final Map<String, DeferredHolder<Block, SaltBarrelBlock>> BARRELS = new LinkedHashMap<>();

    static {
        for (FSWoods.Entry wood : FSWoods.loaded()) {
            BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                .mapColor(wood.color())
                .strength(2.5F)
                .sound(SoundType.WOOD)
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY);
            if (wood.flammable()) props = props.ignitedByLava();
            final BlockBehaviour.Properties p = props;
            TUBS.put(wood.wood(), BLOCKS.register("wood/salting_tub/" + wood.wood(), () -> new SaltingTubBlock(p)));
            BARRELS.put(wood.wood(), BLOCKS.register("wood/salt_barrel/" + wood.wood(), () -> new SaltBarrelBlock(p)));
        }
    }

    private FSBlocks() {}
}
