package com.vacuumchest.client.screen;

import com.vacuumchest.client.VacuumChestClient;
import com.vacuumchest.client.screen.BlockExclusionScreen;
import com.vacuumchest.network.UpdateVacuumChestPayload;
import com.vacuumchest.screen.VacuumChestScreenHandler;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class VacuumChestScreen extends AbstractContainerScreen<VacuumChestScreenHandler> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");

    private Button toggleButton;

    public VacuumChestScreen(VacuumChestScreenHandler handler, Inventory inventory, Component title) {
        super(handler, inventory, title);
        this.imageHeight = 168;
        this.inventoryLabelY = 70;
    }

    @Override
    protected void init() {
        super.init();
        this.imageHeight = 168;
        this.inventoryLabelY = 70;
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;

        this.toggleButton = Button.builder(Component.literal(menu.isActive() ? "§aON" : "§cOFF"), btn -> {
            boolean newActive = !menu.isActive();
            menu.setActive(newActive);
            updateToggleText();
            sendUpdate(newActive, menu.getRadius());
        }).bounds(x + 8, y - 22, 50, 20).build();
        this.addRenderableWidget(this.toggleButton);

        this.addRenderableWidget(Button.builder(Component.literal("-"), btn -> {
            int newRadius = Math.max(1, menu.getRadius() - 1);
            menu.setRadius(newRadius);
            sendUpdate(menu.isActive(), newRadius);
        }).bounds(x + 60, y - 22, 20, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("+"), btn -> {
            int newRadius = Math.min(10, menu.getRadius() + 1);
            menu.setRadius(newRadius);
            sendUpdate(menu.isActive(), newRadius);
        }).bounds(x + 110, y - 22, 20, 20).build());
    }


    public void openFilterCatalog() {
        this.minecraft.setScreen(new BlockExclusionScreen(this, menu.getPos()));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (VacuumChestClient.TOGGLE_KEY != null
                && VacuumChestClient.TOGGLE_KEY.matches(keyCode, scanCode)) {
            openFilterCatalog();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void updateToggleText() {
        if (this.toggleButton != null) {
            this.toggleButton.setMessage(Component.literal(menu.isActive() ? "§aON" : "§cOFF"));
        }
    }

    private void sendUpdate(boolean active, int radius) {
        BlockPos pos = menu.getPos();
        ClientPlayNetworking.send(new UpdateVacuumChestPayload(pos, active, radius));
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float delta, int mouseX, int mouseY) {
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;
        // Build the vanilla single-chest frame from the generic_54 atlas:
        // first draw the title + three chest rows, then the player-inventory
        // section from below the six-row chest area. This avoids showing
        // three phantom chest rows behind the player inventory.
        graphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, 71);
        graphics.blit(TEXTURE, x, y + 71, 0, 126, this.imageWidth, 97);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        this.renderTooltip(graphics, mouseX, mouseY);

        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;
        graphics.drawString(this.font, "R: " + menu.getRadius(), x + 82, y - 16, 0xFFFFFF, true);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        this.inventoryLabelY = 70;
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0x404040, false);
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0x404040, false);
    }
}