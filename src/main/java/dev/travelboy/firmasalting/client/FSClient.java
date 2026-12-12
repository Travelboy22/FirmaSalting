package dev.travelboy.firmasalting.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

import dev.travelboy.firmasalting.FirmaSalting;
import dev.travelboy.firmasalting.registry.FSMenus;

/** Client-only setup: the tub's and the barrel's screens. */
@EventBusSubscriber(modid = FirmaSalting.MOD_ID, value = Dist.CLIENT)
public final class FSClient {
    private FSClient() {}

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(FSMenus.SALTING_TUB.get(), SaltingTubScreen::new);
        event.register(FSMenus.SALT_BARREL.get(), SaltBarrelScreen::new);
    }
}
