package dev.travelboy.firmasalting.client;

import net.dries007.tfc.util.calendar.Calendars;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import dev.travelboy.firmasalting.FirmaSalting;
import dev.travelboy.firmasalting.block.SaltingTubBlockEntity;
import dev.travelboy.firmasalting.menu.SaltingTubMenu;

/**
 * The tub's screen: food and salt slots, a Seal / Open button and one status line worked out on the client from the
 * synced block entity, the recipes and TFC's client calendar.
 */
public class SaltingTubScreen extends AbstractContainerScreen<SaltingTubMenu> {
    private static final ResourceLocation TEXTURE = FirmaSalting.id("textures/gui/salting_tub.png");
    private static final int STATUS_OK = 0x404040, STATUS_WARN = 0x8B2E16, STATUS_DONE = 0x2F5A1E;

    private Button sealButton;

    public SaltingTubScreen(SaltingTubMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        sealButton = addRenderableWidget(Button.builder(label(), b -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, SaltingTubMenu.BUTTON_SEAL);
            }
        }).bounds(leftPos + 122, topPos + 25, 46, 20).build());
    }

    private Component label() {
        return Component.translatable(menu.tub().isSealed() ? "firmasalting.tub.button.open" : "firmasalting.tub.button.seal");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        sealButton.setMessage(label());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (menu.tub().isSealed()) {
            // the lid goes over the food while sealed (hovering still shows what is inside)
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 250);
            graphics.blit(TEXTURE, leftPos + FOOD_LID_X, topPos + FOOD_LID_Y, 0, 166, 58, 40);
            graphics.pose().popPose();
        }
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    private static final int FOOD_LID_X = SaltingTubMenu.FOOD_X - 2, FOOD_LID_Y = SaltingTubMenu.FOOD_Y - 2;

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(font, Component.translatable("firmasalting.tub.salt"), SaltingTubMenu.SALT_X - 1, SaltingTubMenu.SALT_Y - 10, 0x404040, false);
        Component status;
        int color;
        SaltingTubBlockEntity tub = menu.tub();
        if (tub.isSealed() && tub.isCured()) {
            status = Component.translatable("firmasalting.tub.status.cured");
            color = STATUS_DONE;
        } else if (tub.isSealed()) {
            long left = Math.max(0, tub.endTick() - Calendars.CLIENT.getTicks());
            double hours = (double) left / Calendars.CLIENT.getTicksInHour();
            status = Component.translatable("firmasalting.tub.status.curing", SaltingTubBlockEntity.hoursText(hours));
            color = STATUS_OK;
        } else {
            SaltingTubBlockEntity.Plan plan = tub.plan();
            if (plan.problem() != null) {
                status = plan.problem();
                color = STATUS_WARN;
            } else {
                status = Component.translatable("firmasalting.tub.status.ready", plan.salt(), SaltingTubBlockEntity.hoursText(plan.hours()));
                color = STATUS_OK;
            }
        }
        graphics.drawString(font, status, (imageWidth - font.width(status)) / 2, 62, color, false);
    }
}
