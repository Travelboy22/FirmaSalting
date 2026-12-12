package dev.travelboy.firmasalting.registry;

import net.dries007.tfc.common.component.food.FoodTrait;
import net.dries007.tfc.common.component.food.FoodTraits;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import dev.travelboy.firmasalting.FSConfig;
import dev.travelboy.firmasalting.FirmaSalting;

/**
 * Our food trait, registered in TFC's own food trait registry so TFC handles it like its built-in ones: the decay
 * modifier is applied in TFC's decay maths, the trait shows in the food tooltip, and stacks with different traits
 * do not merge.
 */
public final class FSTraits {
    public static final DeferredRegister<FoodTrait> TRAITS = DeferredRegister.create(FoodTraits.KEY, FirmaSalting.MOD_ID);

    /** firmasalting:salt_cured. The modifier comes from the server config, read every time TFC asks. */
    public static final DeferredHolder<FoodTrait, FoodTrait> SALT_CURED = TRAITS.register("salt_cured",
        () -> new FoodTrait(FSConfig::saltCuredModifier, "firmasalting.tooltip.food_trait.salt_cured"));

    /**
     * firmasalting:salt_packed, only on food inside a full Salt Barrel. It is a marker (modifier 1.0, no change of
     * rate): the barrel moves the food's creation date itself so it lasts the 1 to 2 years worked out in
     * {@link dev.travelboy.firmasalting.packing.SaltPacking}, which keeps the date positive (TFC reads negative dates as
     * special flags). The trait comes off when the food leaves the barrel.
     */
    public static final DeferredHolder<FoodTrait, FoodTrait> SALT_PACKED = TRAITS.register("salt_packed",
        () -> new FoodTrait(() -> 1.0, "firmasalting.tooltip.food_trait.salt_packed"));

    private FSTraits() {}
}
