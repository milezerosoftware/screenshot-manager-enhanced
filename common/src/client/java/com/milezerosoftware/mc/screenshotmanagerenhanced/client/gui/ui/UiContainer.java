package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui;

import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.FocusController;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Rect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Abstract base container managing child nodes, lookup by ID, and pointer/scroll event delegation.
 */
public abstract class UiContainer extends UiNode {

    @FunctionalInterface
    public interface MouseScrollListener {
        boolean onScroll(double mouseX, double mouseY, double scrollY);
    }

    @FunctionalInterface
    public interface MouseDownListener {
        boolean onMouseDown(double mouseX, double mouseY, int button);
    }

    protected final List<UiNode> children = new ArrayList<>();
    private final List<MouseScrollListener> mouseScrollListeners = new ArrayList<>(1);
    private final List<MouseDownListener> mouseDownListeners = new ArrayList<>(1);

    public List<UiNode> children() {
        return Collections.unmodifiableList(children);
    }

    protected void addChildInternal(UiNode child) {
        Objects.requireNonNull(child, "child");
        if (child.parent != null) {
            child.parent.removeChildInternal(child);
        }
        child.parent = this;
        children.add(child);
        markLayoutDirty();
    }

    protected void removeChildInternal(UiNode child) {
        if (child != null && children.remove(child)) {
            child.parent = null;
            FocusController<UiNode> fc = focusController();
            if (fc != null) {
                fc.clearDismountedFocus();
            }
            markLayoutDirty();
        }
    }

    public void clearChildren() {
        if (children.isEmpty()) {
            return;
        }
        for (int i = 0; i < children.size(); i++) {
            children.get(i).parent = null;
        }
        children.clear();
        FocusController<UiNode> fc = focusController();
        if (fc != null) {
            fc.clearDismountedFocus();
        }
        markLayoutDirty();
    }

    public <T extends UiNode> T childById(Class<T> type, String id) {
        if (type == null || id == null) {
            return null;
        }
        if (id.equals(this.id()) && type.isInstance(this)) {
            return type.cast(this);
        }
        for (int i = 0; i < children.size(); i++) {
            UiNode child = children.get(i);
            if (id.equals(child.id()) && type.isInstance(child)) {
                return type.cast(child);
            }
            if (child instanceof UiContainer container) {
                T found = container.childById(type, id);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    public UiContainer onMouseScrollListener(MouseScrollListener listener) {
        if (listener != null) {
            mouseScrollListeners.add(listener);
        }
        return this;
    }

    public UiContainer onMouseDownListener(MouseDownListener listener) {
        if (listener != null) {
            mouseDownListeners.add(listener);
        }
        return this;
    }

    protected boolean fireMouseScrollListeners(double mouseX, double mouseY, double scrollY) {
        for (int i = 0; i < mouseScrollListeners.size(); i++) {
            if (mouseScrollListeners.get(i).onScroll(mouseX, mouseY, scrollY)) {
                return true;
            }
        }
        return false;
    }

    protected boolean fireMouseDownListeners(double mouseX, double mouseY, int button) {
        for (int i = 0; i < mouseDownListeners.size(); i++) {
            if (mouseDownListeners.get(i).onMouseDown(mouseX, mouseY, button)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void renderContent(UiRenderContext ctx, int mouseX, int mouseY, float partialTick, Rect clipRect) {
        for (int i = 0; i < children.size(); i++) {
            children.get(i).render(ctx, mouseX, mouseY, partialTick, clipRect);
        }
    }

    @Override
    public void updateHover(double mouseX, double mouseY, Rect clipRect) {
        super.updateHover(mouseX, mouseY, clipRect);
        for (int i = 0; i < children.size(); i++) {
            children.get(i).updateHover(mouseX, mouseY, clipRect);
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
            if (children.get(i).onMouseDown(mouseX, mouseY, button, clipRect)) {
                return true;
            }
        }
        return blocksPointer();
    }

    @Override
    public boolean onMouseUp(double mouseX, double mouseY, int button) {
        boolean handled = false;
        for (int i = children.size() - 1; i >= 0; i--) {
            if (children.get(i).onMouseUp(mouseX, mouseY, button)) {
                handled = true;
            }
        }
        return handled;
    }

    @Override
    public boolean onMouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        for (int i = children.size() - 1; i >= 0; i--) {
            if (children.get(i).onMouseDragged(mouseX, mouseY, button, deltaX, deltaY)) {
                return true;
            }
        }
        return false;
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
            if (children.get(i).onMouseScroll(mouseX, mouseY, scrollX, scrollY, clipRect)) {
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
            UiNode found = children.get(i).findHoveredTooltipNode(mouseX, mouseY, clipRect);
            if (found != null) {
                return found;
            }
        }
        return super.findHoveredTooltipNode(mouseX, mouseY, clipRect);
    }

    @Override
    public boolean wantsHandCursor(double mouseX, double mouseY, Rect clipRect) {
        if (!isPointWithinClippedBounds(mouseX, mouseY, clipRect)) {
            return false;
        }
        for (int i = children.size() - 1; i >= 0; i--) {
            if (children.get(i).wantsHandCursor(mouseX, mouseY, clipRect)) {
                return true;
            }
        }
        return super.wantsHandCursor(mouseX, mouseY, clipRect);
    }

    @Override
    public void collectFocusable(List<UiNode> out) {
        super.collectFocusable(out);
        for (int i = 0; i < children.size(); i++) {
            children.get(i).collectFocusable(out);
        }
    }
}
