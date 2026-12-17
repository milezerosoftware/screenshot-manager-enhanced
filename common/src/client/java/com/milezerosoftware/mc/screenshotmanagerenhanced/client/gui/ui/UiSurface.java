package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui;

import java.util.Objects;

/**
 * Composable background/border renderer attached to any {@link UiNode}.
 */
@FunctionalInterface
public interface UiSurface {

    void draw(UiRenderContext ctx, UiNode node);

    UiSurface NONE = (ctx, node) -> {
    };

    UiSurface VANILLA_TRANSLUCENT = (ctx, node) -> ctx.fillGradient(
            node.x(),
            node.y(),
            node.x() + node.width(),
            node.y() + node.height(),
            0xC0101010,
            0xD0101010);

    static UiSurface flat(int argbColor) {
        return (ctx, node) -> ctx.fill(
                node.x(),
                node.y(),
                node.x() + node.width(),
                node.y() + node.height(),
                argbColor);
    }

    static UiSurface outline(int argbColor) {
        return (ctx, node) -> ctx.drawOutline(
                node.x(),
                node.y(),
                node.width(),
                node.height(),
                argbColor);
    }

    default UiSurface and(UiSurface next) {
        Objects.requireNonNull(next, "next");
        return (ctx, node) -> {
            this.draw(ctx, node);
            next.draw(ctx, node);
        };
    }
}
