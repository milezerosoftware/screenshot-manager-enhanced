package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * Version-agnostic rendering context bridging Minecraft 1.21.11 ({@code GuiGraphics})
 * through 26.1–26.4 ({@code GuiGraphicsExtractor} / {@code GuiPipeline.TEXTURED}) and 27.x.
 * <p>
 * Implementations live in {@code common/src/client/java-<ui_version>/} and must use
 * exclusively vanilla scissor and buffered GUI pipelines with zero raw OpenGL calls.
 */
public interface UiRenderContext {

    void fill(int x1, int y1, int x2, int y2, int argbColor);

    void fillGradient(int x1, int y1, int x2, int y2, int topArgbColor, int bottomArgbColor);

    default void drawOutline(int x, int y, int width, int height, int argbColor) {
        if (width <= 0 || height <= 0) {
            return;
        }
        fill(x, y, x + width, y + 1, argbColor);
        fill(x, y + height - 1, x + width, y + height, argbColor);
        fill(x, y, x + 1, y + height, argbColor);
        fill(x + width - 1, y, x + width, y + height, argbColor);
    }

    void enableScissor(int x1, int y1, int x2, int y2);

    void disableScissor();

    /**
     * Draws texture region {@code (u, v, regionWidth, regionHeight)} from a
     * {@code (textureWidth x textureHeight)} texture scaled into destination rect
     * {@code (x, y, width, height)} using the vanilla GUI textured pipeline.
     * Zero raw OpenGL calls (Vulkan-safe on 26.4+).
     */
    void drawTexture(
            Identifier texture,
            int x,
            int y,
            int width,
            int height,
            float u,
            float v,
            int regionWidth,
            int regionHeight,
            int textureWidth,
            int textureHeight);

    /**
     * Draws vanilla nine-slice button sprite ({@code widget/button},
     * {@code widget/button_disabled}, {@code widget/button_highlighted}).
     */
    void drawButtonSprite(int x, int y, int width, int height, boolean active, boolean highlighted);

    void drawText(Font font, Component text, int x, int y, int argbColor, boolean shadow);

    void drawFormattedText(Font font, FormattedCharSequence line, int x, int y, int argbColor, boolean shadow);

    void setTooltip(Font font, Component tooltip, int mouseX, int mouseY);

    void requestHandCursor();
}
