package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui;

import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Insets;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.LayoutEngine;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Positioning;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Rect;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Sizing;
import net.minecraft.resources.Identifier;

import java.util.Objects;

/**
 * Texture widget rendering an {@link Identifier}-backed texture region via {@link UiRenderContext#drawTexture}
 * using exclusively the vanilla GUI textured pipeline (Vulkan-safe on 26.4+).
 */
public class UiTexture extends UiNode {

    private final Identifier textureId;
    private final int u;
    private final int v;
    private final int regionWidth;
    private final int regionHeight;
    private final int textureWidth;
    private final int textureHeight;

    protected UiTexture(
            Identifier textureId,
            int u,
            int v,
            int regionWidth,
            int regionHeight,
            int textureWidth,
            int textureHeight) {
        this.textureId = Objects.requireNonNull(textureId, "textureId");
        this.u = u;
        this.v = v;
        this.regionWidth = Math.max(1, regionWidth);
        this.regionHeight = Math.max(1, regionHeight);
        this.textureWidth = Math.max(1, textureWidth);
        this.textureHeight = Math.max(1, textureHeight);
        super.sizing(Sizing.fixed(this.regionWidth), Sizing.fixed(this.regionHeight));
    }

    public static UiTexture of(
            Identifier textureId,
            int u,
            int v,
            int regionWidth,
            int regionHeight,
            int textureWidth,
            int textureHeight) {
        return new UiTexture(textureId, u, v, regionWidth, regionHeight, textureWidth, textureHeight);
    }

    public static UiTexture full(Identifier textureId, int textureWidth, int textureHeight) {
        return new UiTexture(textureId, 0, 0, textureWidth, textureHeight, textureWidth, textureHeight);
    }

    public Identifier textureId() {
        return textureId;
    }

    @Override
    public LayoutEngine.Size measureIntrinsic(int availableWidth, int availableHeight) {
        Insets pad = padding();
        return new LayoutEngine.Size(regionWidth + pad.horizontal(), regionHeight + pad.vertical());
    }

    @Override
    protected void renderContent(UiRenderContext ctx, int mouseX, int mouseY, float partialTick, Rect clipRect) {
        Rect inner = innerBox();
        if (inner.isEmpty()) {
            return;
        }
        ctx.drawTexture(
                textureId,
                inner.x(),
                inner.y(),
                inner.width(),
                inner.height(),
                u,
                v,
                regionWidth,
                regionHeight,
                textureWidth,
                textureHeight);
    }

    @Override
    public UiTexture id(String id) {
        super.id(id);
        return this;
    }

    @Override
    public UiTexture sizing(Sizing both) {
        super.sizing(both);
        return this;
    }

    @Override
    public UiTexture sizing(Sizing horizontal, Sizing vertical) {
        super.sizing(horizontal, vertical);
        return this;
    }

    @Override
    public UiTexture margins(Insets margins) {
        super.margins(margins);
        return this;
    }

    @Override
    public UiTexture padding(Insets padding) {
        super.padding(padding);
        return this;
    }

    @Override
    public UiTexture positioning(Positioning positioning) {
        super.positioning(positioning);
        return this;
    }
}
