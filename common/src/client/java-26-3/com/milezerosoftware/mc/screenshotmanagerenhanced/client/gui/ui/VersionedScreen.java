package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class VersionedScreen extends Screen {

    protected VersionedScreen(Component title) {
        super(title);
    }

    protected abstract void renderUi(UiRenderContext ctx, int mouseX, int mouseY, float partialTick);

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.renderUi(UiRenderBridge.wrap(graphics), mouseX, mouseY, partialTick);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // Rendered explicitly via UiSurface in BaseUiScreen.
    }
}
