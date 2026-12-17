package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class VersionedScreen extends Screen {

    protected VersionedScreen(Component title) {
        super(title);
    }

    protected abstract void renderUi(UiRenderContext ctx, int mouseX, int mouseY, float partialTick);

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderUi(UiRenderBridge.wrap(guiGraphics), mouseX, mouseY, partialTick);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Rendered explicitly via UiSurface in BaseUiScreen.
    }
}
