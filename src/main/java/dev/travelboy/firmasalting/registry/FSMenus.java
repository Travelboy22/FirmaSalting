package dev.travelboy.firmasalting.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import dev.travelboy.firmasalting.FirmaSalting;
import dev.travelboy.firmasalting.menu.SaltBarrelMenu;
import dev.travelboy.firmasalting.menu.SaltingTubMenu;

/** The tub's and the barrel's menus; the client side is opened from the tub's position, sent in the open packet. */
public final class FSMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, FirmaSalting.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<SaltingTubMenu>> SALTING_TUB =
        MENUS.register("salting_tub", () -> IMenuTypeExtension.create(SaltingTubMenu::fromNetwork));

    public static final DeferredHolder<MenuType<?>, MenuType<SaltBarrelMenu>> SALT_BARREL =
        MENUS.register("salt_barrel", () -> IMenuTypeExtension.create(SaltBarrelMenu::fromNetwork));

    private FSMenus() {}
}
