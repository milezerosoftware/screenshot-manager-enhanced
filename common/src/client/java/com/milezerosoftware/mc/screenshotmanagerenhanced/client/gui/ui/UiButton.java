package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui;

import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.FocusController;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.FocusSource;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Insets;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.LayoutEngine;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Positioning;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Rect;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Sizing;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.function.Predicate;

/**
 * Interactive button widget supporting vanilla nine-slice rendering, custom tile renderers,
 * focus-source filtering (e.g. Tab exclusion on gallery tiles), and dynamic message/active updates.
 */
public class UiButton extends UiNode {

    private static final int ACTIVE_TEXT_COLOR = 0xFFFFFFFF;
    private static final int DISABLED_TEXT_COLOR = 0xFFA0A0A0;
    private static final int DEFAULT_HEIGHT = 20;
    private static final int HORIZONTAL_TEXT_PADDING = 12;

    @FunctionalInterface
    public interface PressAction {
        void onPress(UiButton button);
    }

    @FunctionalInterface
    public interface ButtonRenderer {
        void render(UiRenderContext ctx, UiButton button, float partialTick);
    }

    private Component message;
    private final PressAction onPress;
    private ButtonRenderer customRenderer;
    private Predicate<FocusSource> focusFilter = source -> isActive();

    public UiButton(Component message, PressAction onPress) {
        this.message = message != null ? message : Component.empty();
        this.onPress = onPress;
        super.sizing(Sizing.content(), Sizing.fixed(DEFAULT_HEIGHT));
    }

    public static UiButton of(Component message, PressAction onPress) {
        return new UiButton(message, onPress);
    }

    public UiButton setMessage(Component message) {
        this.message = message != null ? message : Component.empty();
        markLayoutDirty();
        return this;
    }

    public Component message() {
        return message;
    }

    public UiButton active(boolean active) {
        return setActive(active);
    }

    @Override
    public UiButton setActive(boolean active) {
        super.setActive(active);
        return this;
    }

    public UiButton renderer(ButtonRenderer renderer) {
        this.customRenderer = renderer;
        return this;
    }

    public UiButton focusFilter(Predicate<FocusSource> focusFilter) {
        this.focusFilter = focusFilter != null ? focusFilter : source -> isActive();
        return this;
    }

    @Override
    public boolean canFocus(FocusSource source) {
        return isActive() && focusFilter.test(source);
    }

    public void press() {
        if (!isActive()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getSoundManager() != null) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
        if (onPress != null) {
            onPress.onPress(this);
        }
    }

    @Override
    public LayoutEngine.Size measureIntrinsic(int availableWidth, int availableHeight) {
        Insets pad = padding();
        Minecraft mc = Minecraft.getInstance();
        Font font = mc != null ? mc.font : null;
        int textW = (font != null && message != null) ? font.width(message) : 0;
        int width = Math.max(DEFAULT_HEIGHT, textW + HORIZONTAL_TEXT_PADDING) + pad.horizontal();
        int height = DEFAULT_HEIGHT + pad.vertical();
        return new LayoutEngine.Size(width, height);
    }

    @Override
    protected void renderContent(UiRenderContext ctx, int mouseX, int mouseY, float partialTick, Rect clipRect) {
        if (customRenderer != null) {
            customRenderer.render(ctx, this, partialTick);
            return;
        }

        boolean highlighted = isActive() && (isHovered() || isFocused());
        ctx.drawButtonSprite(x(), y(), width(), height(), isActive(), highlighted);

        Minecraft mc = Minecraft.getInstance();
        Font font = mc != null ? mc.font : null;
        if (font == null || message == null || message.getString().isEmpty()) {
            return;
        }

        int textW = font.width(message);
        int textColor = isActive() ? ACTIVE_TEXT_COLOR : DISABLED_TEXT_COLOR;
        int textX = x() + (width() - textW) / 2;
        int textY = y() + (height() - font.lineHeight) / 2 + 1;

        if (textW > width() - 4 && width() > 4) {
            Rect textClip = clipRect.intersect(new Rect(x() + 2, y(), width() - 4, height()));
            if (!textClip.isEmpty()) {
                ctx.enableScissor(textClip.x(), textClip.y(), textClip.right(), textClip.bottom());
                try {
                    ctx.drawText(font, message, x() + 2, textY, textColor, true);
                } finally {
                    ctx.disableScissor();
                }
            }
        } else {
            ctx.drawText(font, message, textX, textY, textColor, true);
        }
    }

    @Override
    public boolean onMouseDown(double mouseX, double mouseY, int button, Rect clipRect) {
        if (button == 0 && isActive() && isPointWithinClippedBounds(mouseX, mouseY, clipRect)) {
            FocusController<UiNode> fc = focusController();
            if (fc != null) {
                if (canFocus(FocusSource.MOUSE_CLICK)) {
                    fc.focus(this, FocusSource.MOUSE_CLICK);
                } else {
                    fc.clearFocus();
                }
            }
            press();
            return true;
        }
        return false;
    }

    @Override
    public boolean onKeyPressed(int keyCode, int modifiers) {
        if (isActive() && (keyCode == InputConstants.KEY_RETURN
                || keyCode == InputConstants.KEY_NUMPADENTER
                || keyCode == InputConstants.KEY_SPACE)) {
            press();
            return true;
        }
        return false;
    }

    @Override
    public UiButton id(String id) {
        super.id(id);
        return this;
    }

    @Override
    public UiButton sizing(Sizing both) {
        super.sizing(both);
        return this;
    }

    @Override
    public UiButton sizing(Sizing horizontal, Sizing vertical) {
        super.sizing(horizontal, vertical);
        return this;
    }

    @Override
    public UiButton margins(Insets margins) {
        super.margins(margins);
        return this;
    }

    @Override
    public UiButton padding(Insets padding) {
        super.padding(padding);
        return this;
    }

    @Override
    public UiButton positioning(Positioning positioning) {
        super.positioning(positioning);
        return this;
    }

    @Override
    public UiButton surface(UiSurface surface) {
        super.surface(surface);
        return this;
    }

    @Override
    public UiButton tooltip(Component tooltip) {
        super.tooltip(tooltip);
        return this;
    }

    @Override
    public UiButton handCursor(boolean handCursor) {
        super.handCursor(handCursor);
        return this;
    }

    @Override
    public UiButton onMouseEnter(Runnable listener) {
        super.onMouseEnter(listener);
        return this;
    }

    @Override
    public UiButton onMouseLeave(Runnable listener) {
        super.onMouseLeave(listener);
        return this;
    }
}
