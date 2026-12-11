package dev.travelboy.firmasalting;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.slf4j.Logger;

import dev.travelboy.firmasalting.registry.FSBlockEntities;
import dev.travelboy.firmasalting.registry.FSBlocks;
import dev.travelboy.firmasalting.registry.FSCreativeTab;
import dev.travelboy.firmasalting.registry.FSItems;
import dev.travelboy.firmasalting.registry.FSMenus;
import dev.travelboy.firmasalting.registry.FSRecipes;
import dev.travelboy.firmasalting.registry.FSTraits;

/**
 * Firma Salting: dry-salt curing for TerraFirmaCraft.
 *
 * <p>Raw meat and fish are packed in salt in a {@link dev.travelboy.firmasalting.block.SaltingTubBlock Salting Tub}
 * (one per TFC wood, plus ArborFirmaCraft and Beneath woods when those are installed). Once the tub is sealed and the
 * cure time has passed on TFC's calendar, each food gets the {@link FSTraits#SALT_CURED Salt-Cured} food trait, which
 * slows TFC food decay more than TFC's own Salted trait and replaces it.
 *
 * <p>What can be cured, how much salt it takes and how long it takes are data: recipes of type
 * {@code firmasalting:salt_curing} ({@link dev.travelboy.firmasalting.recipe.SaltCuringRecipe}). The trait strength,
 * the salt bonus while sealed and the tub's check rate are in the server config ({@link FSConfig}).
 */
@Mod(FirmaSalting.MOD_ID)
public class FirmaSalting {
    public static final String MOD_ID = "firmasalting";
    public static final Logger LOGGER = LogUtils.getLogger();

    public FirmaSalting(IEventBus modBus, ModContainer container) {
        FSTraits.TRAITS.register(modBus);
        FSBlocks.BLOCKS.register(modBus);
        FSItems.ITEMS.register(modBus);
        FSBlockEntities.TYPES.register(modBus);
        FSMenus.MENUS.register(modBus);
        FSRecipes.TYPES.register(modBus);
        FSRecipes.SERIALIZERS.register(modBus);
        FSCreativeTab.TABS.register(modBus);

        container.registerConfig(ModConfig.Type.SERVER, FSConfig.SERVER_SPEC);

        modBus.addListener(this::registerCapabilities);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    /** Hoppers and pipes can fill and empty an open tub; a sealed tub refuses them (see SaltingTubBlockEntity). */
    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FSBlockEntities.SALTING_TUB.get(), (be, side) -> be.automationHandler());
    }
}
