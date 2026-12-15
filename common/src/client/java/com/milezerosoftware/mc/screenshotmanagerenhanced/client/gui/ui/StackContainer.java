package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui;

import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.HorizontalAlignment;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Insets;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.LayoutEngine;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Positioning;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Rect;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Sizing;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.VerticalAlignment;
import net.minecraft.network.chat.Component;

/**
 * Z-layered overlay container. Renders bottom-to-top ({@code 0..n-1}) and dispatches
 * hover, pointer, scroll, tooltip, and cursor queries top-to-bottom ({@code n-1..0}),
 * respecting {@link UiNode#blocksPointer()} on higher layers.
 */
public class StackContainer extends UiContainer {

    private HorizontalAlignment horizontalAlignment = HorizontalAlignment.LEFT;
    private VerticalAlignment verticalAlignment = VerticalAlignment.TOP;

    protected StackContainer(Sizing horizontal, Sizing vertical) {
        super.sizing(horizontal, vertical);
    }

    public static StackContainer of(Sizing horizontal, Sizing vertical) {
        return new StackContainer(horizontal, vertical);
    }

    public StackContainer child(UiNode child) {
        addChildInternal(child);
        return this;
    }

    public StackContainer horizontalAlignment(HorizontalAlignment alignment) {
        this.horizontalAlignment = alignment != null ? alignment : HorizontalAlignment.LEFT;
        markLayoutDirty();
        return this;
    }

    public HorizontalAlignment horizontalAlignment() {
        return horizontalAlignment;
    }

    public StackContainer verticalAlignment(VerticalAlignment alignment) {
        this.verticalAlignment = alignment != null ? alignment : VerticalAlignment.TOP;
        markLayoutDirty();
        return this;
    }

    public VerticalAlignment verticalAlignment() {
        return verticalAlignment;
    }

    @Override
    public LayoutEngine.Size measureIntrinsic(int availableWidth, int availableHeight) {
        return LayoutEngine.measureStack(children, availableWidth, availableHeight, padding());
    }

    @Override
    public void layoutChildren(Rect contentBox) {
        LayoutEngine.layoutStack(contentBox, children, horizontalAlignment, verticalAlignment);
    }

    @Override
    public void updateHover(double mouseX, double mouseY, Rect clipRect) {
        setHoveredState(isPointWithinClippedBounds(mouseX, mouseY, clipRect));
        boolean blocked = false;
        for (int i = children.size() - 1; i >= 0; i--) {
            UiNode child = children.get(i);
            if (blocked) {
                child.updateHover(mouseX, mouseY, Rect.EMPTY);
            } else {
                child.updateHover(mouseX, mouseY, clipRect);
                if (child.blocksPointer() && child.isPointWithinClippedBounds(mouseX, mouseY, clipRect)) {
                    blocked = true;
                }
            }
        }
    }

    @Override
    public boolean onMouseDown(double mouseX, double mouseY, int button, Rect clipRect) {
        if (!isPointWithinClippedBounds(mouseX, mouseY, clipRect)) {
            return false;
        }
        if (fireMouseDownListeners(mouseX, mouseY, button)) {
            return true;
        }
        for (int i = children.size() - 1; i >= 0; i--) {
            UiNode child = children.get(i);
            if (child.onMouseDown(mouseX, mouseY, button, clipRect)) {
                return true;
            }
            if (child.blocksPointer() && child.isPointWithinClippedBounds(mouseX, mouseY, clipRect)) {
                return true;
            }
        }
        return blocksPointer();
    }

    @Override
    public boolean onMouseScroll(double mouseX, double mouseY, double scrollX, double scrollY, Rect clipRect) {
        if (!isPointWithinClippedBounds(mouseX, mouseY, clipRect)) {
            return false;
        }
        if (fireMouseScrollListeners(mouseX, mouseY, scrollY)) {
            return true;
        }
        for (int i = children.size() - 1; i >= 0; i--) {
            UiNode child = children.get(i);
            if (child.onMouseScroll(mouseX, mouseY, scrollX, scrollY, clipRect)) {
                return true;
            }
            if (child.blocksPointer() && child.isPointWithinClippedBounds(mouseX, mouseY, clipRect)) {
                return true;
            }
        }
        return blocksPointer();
    }

    @Override
    public UiNode findHoveredTooltipNode(double mouseX, double mouseY, Rect clipRect) {
        if (!isPointWithinClippedBounds(mouseX, mouseY, clipRect)) {
            return null;
        }
        for (int i = children.size() - 1; i >= 0; i--) {
            UiNode child = children.get(i);
            UiNode found = child.findHoveredTooltipNode(mouseX, mouseY, clipRect);
            if (found != null) {
                return found;
            }
            if (child.blocksPointer() && child.isPointWithinClippedBounds(mouseX, mouseY, clipRect)) {
                return tooltip() != null ? this : null;
            }
        }
        return tooltip() != null ? this : null;
    }

    @Override
    public boolean wantsHandCursor(double mouseX, double mouseY, Rect clipRect) {
        if (!isPointWithinClippedBounds(mouseX, mouseY, clipRect)) {
            return false;
        }
        for (int i = children.size() - 1; i >= 0; i--) {
            UiNode child = children.get(i);
            if (child.wantsHandCursor(mouseX, mouseY, clipRect)) {
                return true;
            }
            if (child.blocksPointer() && child.isPointWithinClippedBounds(mouseX, mouseY, clipRect)) {
                return isHandCursor() && isActive();
            }
        }
        return isHandCursor() && isActive();
    }

    @Override
    public StackContainer id(String id) {
        super.id(id);
        return this;
    }

    @Override
    public StackContainer sizing(Sizing both) {
        super.sizing(both);
        return this;
    }

    @Override
    public StackContainer sizing(Sizing horizontal, Sizing vertical) {
        super.sizing(horizontal, vertical);
        return this;
    }

    @Override
    public StackContainer margins(Insets margins) {
        super.margins(margins);
        return this;
    }

    @Override
    public StackContainer padding(Insets padding) {
        super.padding(padding);
        return this;
    }

    @Override
    public StackContainer positioning(Positioning positioning) {
        super.positioning(positioning);
        return this;
    }

    @Override
    public StackContainer surface(UiSurface surface) {
        super.surface(surface);
        return this;
    }

    @Override
    public StackContainer tooltip(Component tooltip) {
        super.tooltip(tooltip);
        return this;
    }

    @Override
    public StackContainer blocksPointer(boolean blocksPointer) {
        super.blocksPointer(blocksPointer);
        return this;
    }

    @Override
    public StackContainer onMouseScrollListener(MouseScrollListener listener) {
        super.onMouseScrollListener(listener);
        return this;
    }

    @Override
    public StackContainer onMouseDownListener(MouseDownListener listener) {
        super.onMouseDownListener(listener);
        return this;
    }
}
