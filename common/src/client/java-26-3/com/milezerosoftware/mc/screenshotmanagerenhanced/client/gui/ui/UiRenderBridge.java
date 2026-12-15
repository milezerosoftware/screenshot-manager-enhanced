package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

public final class UiRenderBridge implements UiRenderContext {

    private static final WidgetSprites BUTTON_SPRITES = new WidgetSprites(
            Identifier.withDefaultNamespace("widget/button"),
            Identifier.withDefaultNamespace("widget/button_disabled"),
            Identifier.withDefaultNamespace("widget/button_highlighted"));

    private final GuiGraphicsExtractor graphics;

    private UiRenderBridge(GuiGraphicsExtractor graphics) {
        this.graphics = graphics;
    }

    public static UiRenderContext wrap(GuiGraphicsExtractor graphics) {
        return new UiRenderBridge(graphics);
    }

    private static int ensureOpaqueArgb(int color) {
        return (color & 0xFF000000) == 0 ? (color | 0xFF000000) : color;
    }

    @Override
    public void fill(int x1, int y1, int x2, int y2, int argbColor) {
        graphics.fill(x1, y1, x2, y2, argbColor);
    }

    @Override
    public void fillGradient(int x1, int y1, int x2, int y2, int topArgbColor, int bottomArgbColor) {
        graphics.fillGradient(x1, y1, x2, y2, topArgbColor, bottomArgbColor);
    }

    @Override
    public void enableScissor(int x1, int y1, int x2, int y2) {
        graphics.enableScissor(x1, y1, x2, y2);
    }

    @Override
    public void disableScissor() {
        graphics.disableScissor();
    }

    @Override
    public void drawTexture(Identifier texture, int x, int y, int width, int height,
                            float u, float v, int regionWidth, int regionHeight,
                            int textureWidth, int textureHeight) {
        if (texture == null || width <= 0 || height <= 0 || regionWidth <= 0 || regionHeight <= 0
                || textureWidth <= 0 || textureHeight <= 0) {
            return;
        }
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                texture,
                x, y,
                u, v,
                width, height,
                regionWidth, regionHeight,
                textureWidth, textureHeight);
    }

    @Override
    public void drawButtonSprite(int x, int y, int width, int height, boolean active, boolean highlighted) {
        if (width <= 0 || height <= 0) {
            return;
        }
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                BUTTON_SPRITES.get(active, highlighted),
                x, y,
                width, height);
    }

    @Override
    public void drawText(Font font, Component text, int x, int y, int argbColor, boolean shadow) {
        if (font == null || text == null) {
            return;
        }
        graphics.text(font, text, x, y, ensureOpaqueArgb(argbColor), shadow);
    }

    @Override
    public void drawFormattedText(Font font, FormattedCharSequence line, int x, int y, int argbColor, boolean shadow) {
        if (font == null || line == null) {
            return;
        }
        graphics.text(font, line, x, y, ensureOpaqueArgb(argbColor), shadow);
    }

    @Override
    public void setTooltip(Font font, Component tooltip, int mouseX, int mouseY) {
        if (font == null || tooltip == null) {
            return;
        }
        graphics.setTooltipForNextFrame(font, tooltip, mouseX, mouseY);
    }

    @Override
    public void requestHandCursor() {
        graphics.requestCursor(CursorTypes.POINTING_HAND);
    }
}
