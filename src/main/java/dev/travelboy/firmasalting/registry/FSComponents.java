package dev.travelboy.firmasalting.registry;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import dev.travelboy.firmasalting.FirmaSalting;
import dev.travelboy.firmasalting.packing.PackedFood;

/** Item data components. */
public final class FSComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, FirmaSalting.MOD_ID);

    /** firmasalting:packed, on food inside a full Salt Barrel: what is needed to give it its normal life back. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PackedFood>> PACKED = COMPONENTS.registerComponentType("packed",
        b -> b.persistent(PackedFood.CODEC).networkSynchronized(PackedFood.STREAM_CODEC));

    private FSComponents() {}
}
