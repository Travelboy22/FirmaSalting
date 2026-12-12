package dev.travelboy.firmasalting.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import dev.travelboy.firmasalting.FirmaSalting;

/** A small creative tab with every tub and barrel. */
public final class FSCreativeTab {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, FirmaSalting.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.firmasalting"))
        .icon(() -> new ItemStack(FSItems.TUBS.get(0).get()))
        .displayItems((params, out) -> {
            FSItems.TUBS.forEach(h -> out.accept(h.get()));
            FSItems.BARRELS.forEach(h -> out.accept(h.get()));
        })
        .build());

    private FSCreativeTab() {}
}
