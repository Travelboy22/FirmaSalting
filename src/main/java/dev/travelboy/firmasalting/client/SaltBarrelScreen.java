package dev.travelboy.firmasalting.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import dev.travelboy.firmasalting.menu.SaltBarrelMenu;

/**
 * The full Salt Barrel's screen: the vanilla 3x3 container background and a Seal / Open button. Packed food shows its
 * time in its tooltip; a line under the grid says whether the barrel is sealed.
 */
public class SaltBarrelScreen extends AbstractContainerScreen<SaltBarrelMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/gui/container/dispenser.png");

    public SaltBarrelScreen(SaltBarrelMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = imageHeight - 94;
    }

    private Button sealButton;

    @Override
    protected void init() {
        super.init();
        sealButton = addRenderableWidget(Button.builder(label(), b -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, SaltBarrelMenu.BUTTON_SEAL);
            }
        }).bounds(leftPos + 122, topPos + 34, 46, 20).build());
    }

    private Component label() {
        return Component.translatable(menu.barrel().isSealed() ? "firmasalting.tub.button.open" : "firmasalting.tub.button.seal");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        sealButton.setMessage(label());
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        Component status = Component.translatable(menu.barrel().isSealed() ? "firmasalting.barrel.status.sealed" : "firmasalting.barrel.status.open");
        graphics.drawString(font, status, imageWidth - 8 - font.width(status), inventoryLabelY, menu.barrel().isSealed() ? 0x2F5A1E : 0x404040, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }
}
