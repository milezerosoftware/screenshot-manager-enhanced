package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui;

import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.FocusController;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.FocusSource;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Insets;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.LayoutEngine;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Positioning;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Rect;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Sizing;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Base class for all lightweight custom UI nodes (containers and leaf widgets).
 */
public abstract class UiNode implements LayoutEngine.LayoutNode, FocusController.FocusableNode {

    private String id;
    UiContainer parent;
    private BaseUiScreen ownerScreen;

    private Sizing horizontalSizing = Sizing.content();
    private Sizing verticalSizing = Sizing.content();
    private Insets margins = Insets.NONE;
    private Insets padding = Insets.NONE;
    private Positioning positioning = Positioning.layout();
    private UiSurface surface = UiSurface.NONE;
    private Component tooltip;
    private boolean handCursor = false;
    private boolean blocksPointer = false;

    private Rect bounds = Rect.EMPTY;
    private boolean active = true;
    private boolean hovered = false;

    private final List<Runnable> mouseEnterListeners = new ArrayList<>(1);
    private final List<Runnable> mouseLeaveListeners = new ArrayList<>(1);

    void attachToScreen(BaseUiScreen screen) {
        this.ownerScreen = screen;
    }

    public UiNode id(String id) {
        this.id = id;
        return this;
    }

    public String id() {
        return id;
    }

    public UiContainer parent() {
        return parent;
    }

    public boolean hasParent() {
        return parent != null;
    }

    public UiNode root() {
        UiNode current = this;
        while (current.parent != null) {
            current = current.parent;
        }
        return current;
    }

    @Override
    public boolean isAttachedToRoot() {
        UiNode rootNode = root();
        return rootNode.ownerScreen != null
                && rootNode.ownerScreen.isUiMounted()
                && rootNode.ownerScreen.root() == rootNode;
    }

    public FocusController<UiNode> focusController() {
        UiNode rootNode = root();
        return rootNode.ownerScreen != null ? rootNode.ownerScreen.focusController() : null;
    }

    protected void markLayoutDirty() {
        UiNode rootNode = root();
        if (rootNode.ownerScreen != null) {
            rootNode.ownerScreen.markLayoutDirty();
        }
    }

    public UiNode sizing(Sizing both) {
        Objects.requireNonNull(both, "sizing");
        this.horizontalSizing = both;
        this.verticalSizing = both;
        markLayoutDirty();
        return this;
    }

    public UiNode sizing(Sizing horizontal, Sizing vertical) {
        this.horizontalSizing = Objects.requireNonNull(horizontal, "horizontal");
        this.verticalSizing = Objects.requireNonNull(vertical, "vertical");
        markLayoutDirty();
        return this;
    }

    @Override
    public Sizing horizontalSizing() {
        return horizontalSizing;
    }

    @Override
    public Sizing verticalSizing() {
        return verticalSizing;
    }

    public UiNode margins(Insets margins) {
        this.margins = margins != null ? margins : Insets.NONE;
        markLayoutDirty();
        return this;
    }

    @Override
    public Insets margins() {
        return margins;
    }

    public UiNode padding(Insets padding) {
        this.padding = padding != null ? padding : Insets.NONE;
        markLayoutDirty();
        return this;
    }

    @Override
    public Insets padding() {
        return padding;
    }

    public UiNode positioning(Positioning positioning) {
        this.positioning = positioning != null ? positioning : Positioning.layout();
        markLayoutDirty();
        return this;
    }

    @Override
    public Positioning positioning() {
        return positioning;
    }

    public UiNode surface(UiSurface surface) {
        this.surface = surface != null ? surface : UiSurface.NONE;
        return this;
    }

    public UiSurface surface() {
        return surface;
    }

    public UiNode tooltip(Component tooltip) {
        this.tooltip = tooltip;
        return this;
    }

    public Component tooltip() {
        return tooltip;
    }

    public UiNode handCursor(boolean handCursor) {
        this.handCursor = handCursor;
        return this;
    }

    public boolean isHandCursor() {
        return handCursor;
    }

    public UiNode blocksPointer(boolean blocksPointer) {
        this.blocksPointer = blocksPointer;
        return this;
    }

    public boolean blocksPointer() {
        return blocksPointer;
    }

    @Override
    public Rect bounds() {
        return bounds;
    }

    @Override
    public void setBounds(Rect bounds) {
        this.bounds = bounds != null ? bounds : Rect.EMPTY;
    }

    public int x() {
        return bounds.x();
    }

    public int y() {
        return bounds.y();
    }

    public int width() {
        return bounds.width();
    }

    public int height() {
        return bounds.height();
    }

    public Rect innerBox() {
        return LayoutEngine.innerBoxOf(bounds, padding);
    }

    public boolean containsPoint(double x, double y) {
        return bounds.contains(x, y);
    }

    protected boolean isPointWithinClippedBounds(double x, double y, Rect clipRect) {
        return clipRect != null && !clipRect.isEmpty() && clipRect.contains(x, y) && bounds.contains(x, y);
    }

    @Override
    public boolean isActive() {
        return active;
    }

    public UiNode setActive(boolean active) {
        this.active = active;
        if (!active) {
            FocusController<UiNode> fc = focusController();
            if (fc != null && fc.focused() == this) {
                fc.clearDismountedFocus();
            }
        }
        return this;
    }

    public boolean isHovered() {
        return hovered;
    }

    public boolean isFocused() {
        FocusController<UiNode> fc = focusController();
        return fc != null && fc.focused() == this && isAttachedToRoot();
    }

    public UiNode onMouseEnter(Runnable listener) {
        if (listener != null) {
            this.mouseEnterListeners.add(listener);
        }
        return this;
    }

    public UiNode onMouseLeave(Runnable listener) {
        if (listener != null) {
            this.mouseLeaveListeners.add(listener);
        }
        return this;
    }

    protected final void setHoveredState(boolean nowHovered) {
        if (this.hovered == nowHovered) {
            return;
        }
        this.hovered = nowHovered;
        List<Runnable> listeners = nowHovered ? mouseEnterListeners : mouseLeaveListeners;
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).run();
        }
    }

    @Override
    public boolean canFocus(FocusSource source) {
        return false;
    }

    @Override
    public boolean isGreedyInput() {
        return false;
    }

    @Override
    public void layoutChildren(Rect contentBox) {
        // Leaf nodes have no children.
    }

    public void render(UiRenderContext ctx, int mouseX, int mouseY, float partialTick, Rect clipRect) {
        if (bounds.isEmpty() || clipRect == null || clipRect.isEmpty() || bounds.intersect(clipRect).isEmpty()) {
            return;
        }
        surface.draw(ctx, this);
        renderContent(ctx, mouseX, mouseY, partialTick, clipRect);
    }

    protected abstract void renderContent(UiRenderContext ctx, int mouseX, int mouseY, float partialTick, Rect clipRect);

    public void updateHover(double mouseX, double mouseY, Rect clipRect) {
        setHoveredState(isPointWithinClippedBounds(mouseX, mouseY, clipRect));
    }

    public boolean onMouseDown(double mouseX, double mouseY, int button, Rect clipRect) {
        return false;
    }

    public boolean onMouseUp(double mouseX, double mouseY, int button) {
        return false;
    }

    public boolean onMouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        return false;
    }

    public boolean onMouseScroll(double mouseX, double mouseY, double scrollX, double scrollY, Rect clipRect) {
        return false;
    }

    public boolean onKeyPressed(int keyCode, int modifiers) {
        return false;
    }

    public UiNode findHoveredTooltipNode(double mouseX, double mouseY, Rect clipRect) {
        if (tooltip != null && isPointWithinClippedBounds(mouseX, mouseY, clipRect)) {
            return this;
        }
        return null;
    }

    public boolean wantsHandCursor(double mouseX, double mouseY, Rect clipRect) {
        return handCursor && isActive() && isPointWithinClippedBounds(mouseX, mouseY, clipRect);
    }

    public void collectFocusable(List<UiNode> out) {
        if (isActive() && canFocus(FocusSource.KEYBOARD_CYCLE)) {
            out.add(this);
        }
    }
}
