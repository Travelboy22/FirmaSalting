package dev.travelboy.firmasalting.compat.kubejs;

import dev.latvian.mods.kubejs.event.EventGroupRegistry;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.recipe.RecipeKey;
import dev.latvian.mods.kubejs.recipe.component.IngredientComponent;
import dev.latvian.mods.kubejs.recipe.component.NumberComponent;
import dev.latvian.mods.kubejs.recipe.component.StringComponent;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchemaRegistry;
import dev.latvian.mods.kubejs.script.BindingRegistry;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.NeoForge;

/**
 * KubeJS plugin, listed in {@code kubejs.plugins.txt}; KubeJS loads it only when KubeJS is installed, so nothing here
 * is touched without KubeJS. Adds:
 * <ul>
 *   <li>the recipe schema {@code event.recipes.firmasalting.salt_curing(ingredient, salt?, itemsPerSalt?, duration?, trait?)};</li>
 *   <li>the {@code FirmaSaltingEvents} group (see {@link FSKubeEvents});</li>
 *   <li>the {@code FirmaSalting} binding (see {@link FSKubeBindings}).</li>
 * </ul>
 */
public class FSKubeJSPlugin implements KubeJSPlugin {
    private static boolean forwarding;

    @Override
    public void init() {
        if (!forwarding) {
            forwarding = true;
            NeoForge.EVENT_BUS.addListener(FSKubeEvents::onCured);
            NeoForge.EVENT_BUS.addListener(FSKubeEvents::onSealed);
        }
    }

    @Override
    public void registerRecipeSchemas(RecipeSchemaRegistry registry) {
        RecipeKey<Ingredient> ingredient = IngredientComponent.INGREDIENT.inputKey("ingredient");
        RecipeKey<Ingredient> salt = IngredientComponent.INGREDIENT.inputKey("salt").defaultOptional();
        RecipeKey<Integer> perSalt = NumberComponent.INT.otherKey("items_per_salt").optional(2).alt("itemsPerSalt");
        RecipeKey<Integer> duration = NumberComponent.INT.otherKey("duration").optional(48);
        RecipeKey<String> trait = StringComponent.ID.otherKey("trait").optional("firmasalting:salt_cured");
        registry.namespace("firmasalting").register("salt_curing", new RecipeSchema(ingredient, salt, perSalt, duration, trait));
    }

    @Override
    public void registerEvents(EventGroupRegistry registry) {
        registry.register(FSKubeEvents.GROUP);
    }

    @Override
    public void registerBindings(BindingRegistry bindings) {
        bindings.add("FirmaSalting", FSKubeBindings.class);
    }
}
