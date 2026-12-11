package dev.travelboy.firmasalting.registry;

import java.util.ArrayList;
import java.util.List;

import net.dries007.tfc.common.blocks.wood.Wood;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.fml.ModList;

/**
 * Every wood that gets a Salting Tub: TFC's woods always, and the woods of the TFC add-ons ArborFirmaCraft
 * ({@code afc}) and Beneath ({@code beneath}) only when that add-on is installed (ModList is filled before any mod is
 * constructed, so this is known when the blocks are registered). Add-on lumber and textures are referred to by the
 * add-on's own ids, which follow TFC's naming: {@code <mod>:wood/lumber/<wood>}, {@code <mod>:block/wood/planks/<wood>}.
 * Their recipes and loot tables carry a {@code neoforge:mod_loaded} condition.
 */
public final class FSWoods {
    public record Entry(String modId, String wood, boolean flammable, MapColor color) {
        public boolean loaded() {
            return modId.equals("tfc") || ModList.get().isLoaded(modId);
        }
    }

    private static final String[] AFC = {"araucaria", "baobab", "beech", "cypress", "eucalyptus", "fig", "ginkgo", "hevea",
        "ipe", "ironwood", "mahoe", "mahogany", "teak", "tualang"};

    public static final List<Entry> ALL;

    static {
        List<Entry> list = new ArrayList<>();
        for (Wood w : Wood.VALUES) list.add(new Entry("tfc", w.getSerializedName(), true, w.woodColor()));
        for (String w : AFC) list.add(new Entry("afc", w, true, MapColor.WOOD));
        // Beneath's crimson and warped are Nether woods and, as in vanilla, do not burn.
        list.add(new Entry("beneath", "crimson", false, MapColor.CRIMSON_STEM));
        list.add(new Entry("beneath", "warped", false, MapColor.WARPED_STEM));
        ALL = List.copyOf(list);
    }

    /** The woods whose mod is installed right now. */
    public static List<Entry> loaded() {
        return ALL.stream().filter(Entry::loaded).toList();
    }

    private FSWoods() {}
}
