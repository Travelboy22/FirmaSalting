package dev.travelboy.firmasalting.compat.kubejs;

import net.dries007.tfc.common.component.food.FoodCapability;
import net.dries007.tfc.common.component.food.FoodTraits;
import net.minecraft.world.item.ItemStack;

import dev.travelboy.firmasalting.FSConfig;
import dev.travelboy.firmasalting.registry.FSTraits;

/**
 * The {@code FirmaSalting} binding:
 * <pre>{@code
 * FirmaSalting.isSaltCured(item)    // true if the food has the Salt-Cured trait
 * FirmaSalting.saltCure(item)       // a copy with Salt-Cured added (and Salted removed, if replaceSalted is on)
 * FirmaSalting.modifier()           // the current Salt-Cured decay modifier, 0.25 by default
 * }</pre>
 */
public final class FSKubeBindings {
    private FSKubeBindings() {}

    public static boolean isSaltCured(ItemStack stack) {
        return FoodCapability.has(stack) && FoodCapability.hasTrait(stack, FSTraits.SALT_CURED);
    }

    public static ItemStack saltCure(ItemStack stack) {
        ItemStack out = stack.copy();
        if (!FoodCapability.has(out)) return out;
        if (FSConfig.get(FSConfig.REPLACE_SALTED)) out = FoodCapability.removeTrait(out, FoodTraits.SALTED);
        return FoodCapability.applyTrait(out, FSTraits.SALT_CURED);
    }

    public static double modifier() {
        return FSConfig.saltCuredModifier();
    }
}
