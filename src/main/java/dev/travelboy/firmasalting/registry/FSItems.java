package dev.travelboy.firmasalting.registry;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import dev.travelboy.firmasalting.FirmaSalting;

/** The block items of the tubs and barrels (same ids as the blocks). The mod has no other items: curing only adds a trait. */
public final class FSItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, FirmaSalting.MOD_ID);

    public static final List<DeferredHolder<Item, BlockItem>> TUBS = new ArrayList<>();
    public static final List<DeferredHolder<Item, BlockItem>> BARRELS = new ArrayList<>();

    static {
        FSBlocks.TUBS.forEach((wood, block) -> TUBS.add(ITEMS.register("wood/salting_tub/" + wood,
            () -> new BlockItem(block.get(), new Item.Properties()))));
        FSBlocks.BARRELS.forEach((wood, block) -> BARRELS.add(ITEMS.register("wood/salt_barrel/" + wood,
            () -> new BlockItem(block.get(), new Item.Properties()))));
    }

    private FSItems() {}
}
