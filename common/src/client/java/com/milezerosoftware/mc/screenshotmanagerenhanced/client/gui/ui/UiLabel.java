package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui;

import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.HorizontalAlignment;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Insets;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.LayoutEngine;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Positioning;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Rect;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Sizing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Single-line or word-wrapped text label rendered with explicit opaque ARGB colors.
 */
public class UiLabel extends UiNode {

    private static final int DEFAULT_COLOR = 0xFFFFFFFF;

    private Component text;
    private int maxWidth = Integer.MAX_VALUE;
    private HorizontalAlignment horizontalTextAlignment = HorizontalAlignment.LEFT;
    private int color = DEFAULT_COLOR;
    private boolean shadow = true;

    protected UiLabel(Component text) {
        this.text = text != null ? text : Component.empty();
    }

    public static UiLabel of(Component text) {
        return new UiLabel(text);
    }

    public UiLabel text(Component text) {
        this.text = text != null ? text : Component.empty();
        markLayoutDirty();
        return this;
    }

    public Component text() {
        return text;
    }

    public UiLabel maxWidth(int maxWidth) {
        this.maxWidth = maxWidth > 0 ? maxWidth : Integer.MAX_VALUE;
        markLayoutDirty();
        return this;
    }

    public int maxWidth() {
        return maxWidth;
    }

    public UiLabel horizontalTextAlignment(HorizontalAlignment alignment) {
        this.horizontalTextAlignment = alignment != null ? alignment : HorizontalAlignment.LEFT;
        return this;
    }

    public HorizontalAlignment horizontalTextAlignment() {
        return horizontalTextAlignment;
    }

    public UiLabel color(int argbColor) {
        this.color = (argbColor & 0xFF000000) == 0 ? (argbColor | 0xFF000000) : argbColor;
        return this;
    }

    public int color() {
        return color;
    }

    public UiLabel shadow(boolean shadow) {
        this.shadow = shadow;
        return this;
    }

    public boolean shadow() {
        return shadow;
    }

    @Override
    public LayoutEngine.Size measureIntrinsic(int availableWidth, int availableHeight) {
        Insets pad = padding();
        Font font = resolveFont();
        if (font == null || text == null) {
            return new LayoutEngine.Size(pad.horizontal(), pad.vertical());
        }

        if (maxWidth < Integer.MAX_VALUE) {
            List<FormattedCharSequence> lines = font.split(text, maxWidth);
            int widest = 0;
            for (int i = 0; i < lines.size(); i++) {
                widest = Math.max(widest, font.width(lines.get(i)));
            }
            int lineCount = Math.max(1, lines.size());
            return new LayoutEngine.Size(
                    widest + pad.horizontal(),
                    (lineCount * font.lineHeight) + pad.vertical());
        }

        return new LayoutEngine.Size(
                font.width(text) + pad.horizontal(),
                font.lineHeight + pad.vertical());
    }

    @Override
    protected void renderContent(UiRenderContext ctx, int mouseX, int mouseY, float partialTick, Rect clipRect) {
        Font font = resolveFont();
        if (font == null || text == null) {
            return;
        }
        Rect inner = innerBox();
        if (inner.isEmpty()) {
            return;
        }

        if (maxWidth < Integer.MAX_VALUE) {
            int wrapWidth = Math.max(1, Math.min(maxWidth, inner.width()));
            List<FormattedCharSequence> lines = font.split(text, wrapWidth);
            int drawY = inner.y();
            for (int i = 0; i < lines.size(); i++) {
                FormattedCharSequence line = lines.get(i);
                int lineW = font.width(line);
                int drawX = inner.x() + LayoutEngine.alignOffset(inner.width(), lineW, horizontalTextAlignment);
                ctx.drawFormattedText(font, line, drawX, drawY, color, shadow);
                drawY += font.lineHeight;
            }
            return;
        }

        int textW = font.width(text);
        int drawX = inner.x() + LayoutEngine.alignOffset(inner.width(), textW, horizontalTextAlignment);
        int drawY = inner.y() + Math.max(0, (inner.height() - font.lineHeight) / 2);
        ctx.drawText(font, text, drawX, drawY, color, shadow);
    }

    private static Font resolveFont() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null ? mc.font : null;
    }

    @Override
    public UiLabel id(String id) {
        super.id(id);
        return this;
    }

    @Override
    public UiLabel sizing(Sizing both) {
        super.sizing(both);
        return this;
    }

    @Override
    public UiLabel sizing(Sizing horizontal, Sizing vertical) {
        super.sizing(horizontal, vertical);
        return this;
    }

    @Override
    public UiLabel margins(Insets margins) {
        super.margins(margins);
        return this;
    }

    @Override
    public UiLabel padding(Insets padding) {
        super.padding(padding);
        return this;
    }

    @Override
    public UiLabel positioning(Positioning positioning) {
        super.positioning(positioning);
        return this;
    }

    @Override
    public UiLabel tooltip(Component tooltip) {
        super.tooltip(tooltip);
        return this;
    }
}
