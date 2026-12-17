package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui;

import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.FocusController;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.LayoutEngine;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Rect;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Sizing;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight base screen hosting a {@link FlowContainer} root, {@link FocusController},
 * dirty-tracked layout pass, pre-render & post-layout frame hooks, and cross-version input dispatch.
 */
public abstract class BaseUiScreen extends VersionedScreen {

    protected FlowContainer uiRoot;
    protected FocusController<UiNode> focusController = new FocusController<>();

    private final List<Runnable> preRenderHooks = new ArrayList<>();
    private boolean layoutDirty = true;
    private int lastLayoutWidth = -1;
    private int lastLayoutHeight = -1;

    protected BaseUiScreen() {
        super(Component.empty());
    }

    protected BaseUiScreen(Component title) {
        super(title != null ? title : Component.empty());
    }

    protected abstract void buildUi(FlowContainer root);

    /**
     * Optional per-frame hook invoked immediately after {@link #ensureLayout()} and before rendering.
     */
    protected void onPostLayoutFrame() {
    }

    protected final boolean isUiMounted() {
        return uiRoot != null;
    }

    protected final FlowContainer root() {
        return uiRoot;
    }

    protected final FocusController<UiNode> focusController() {
        return focusController;
    }

    protected final void addPreRenderHook(Runnable hook) {
        if (hook != null) {
            preRenderHooks.add(hook);
        }
    }

    protected final void markLayoutDirty() {
        this.layoutDirty = true;
    }

    protected final void ensureLayout() {
        if (this.uiRoot == null) {
            return;
        }
        int safeW = Math.max(0, this.width);
        int safeH = Math.max(0, this.height);
        if (!this.layoutDirty && this.lastLayoutWidth == safeW && this.lastLayoutHeight == safeH) {
            return;
        }
        this.layoutDirty = false;
        this.lastLayoutWidth = safeW;
        this.lastLayoutHeight = safeH;

        Rect screenBounds = new Rect(0, 0, safeW, safeH);
        this.uiRoot.setBounds(screenBounds);
        this.uiRoot.layoutChildren(LayoutEngine.innerBoxOf(screenBounds, this.uiRoot.padding()));
        this.focusController.clearDismountedFocus();
    }

    protected final void rebuildUi() {
        if (this.uiRoot == null) {
            return;
        }
        this.focusController.clearFocus();
        this.preRenderHooks.clear();
        this.uiRoot.clearChildren();
        this.uiRoot.surface(UiSurface.NONE);
        this.layoutDirty = true;
        buildUi(this.uiRoot);
        ensureLayout();
    }

    @Override
    protected void init() {
        super.init();
        this.preRenderHooks.clear();
        this.focusController.clearFocus();
        if (this.uiRoot != null) {
            this.uiRoot.attachToScreen(null);
        }
        this.uiRoot = FlowContainer.vertical(Sizing.fixed(Math.max(0, this.width)), Sizing.fixed(Math.max(0, this.height)));
        this.uiRoot.attachToScreen(this);
        this.layoutDirty = true;
        this.lastLayoutWidth = -1;
        this.lastLayoutHeight = -1;
        buildUi(this.uiRoot);
        ensureLayout();
    }

    @Override
    public void removed() {
        super.removed();
        this.preRenderHooks.clear();
        this.focusController.clearFocus();
        if (this.uiRoot != null) {
            this.uiRoot.attachToScreen(null);
            this.uiRoot = null;
        }
        this.layoutDirty = true;
        this.lastLayoutWidth = -1;
        this.lastLayoutHeight = -1;
    }

    @Override
    protected void renderUi(UiRenderContext ctx, int mouseX, int mouseY, float partialTick) {
        if (this.uiRoot == null) {
            return;
        }

        if (!this.preRenderHooks.isEmpty()) {
            List<Runnable> snapshot = List.copyOf(this.preRenderHooks);
            for (int i = 0; i < snapshot.size(); i++) {
                snapshot.get(i).run();
                if (this.uiRoot == null) {
                    return;
                }
            }
        }

        ensureLayout();
        onPostLayoutFrame();
        if (this.uiRoot == null) {
            return;
        }
        ensureLayout();

        Rect screenClip = new Rect(0, 0, Math.max(0, this.width), Math.max(0, this.height));
        this.uiRoot.updateHover(mouseX, mouseY, screenClip);
        this.uiRoot.render(ctx, mouseX, mouseY, partialTick, screenClip);

        UiNode tooltipNode = this.uiRoot.findHoveredTooltipNode(mouseX, mouseY, screenClip);
        if (tooltipNode != null && tooltipNode.tooltip() != null && this.font != null) {
            ctx.setTooltip(this.font, tooltipNode.tooltip(), mouseX, mouseY);
        }

        if (this.uiRoot.wantsHandCursor(mouseX, mouseY, screenClip)) {
            ctx.requestHandCursor();
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.uiRoot == null) {
            return super.mouseClicked(event, doubleClick);
        }
        ensureLayout();
        Rect screenClip = new Rect(0, 0, Math.max(0, this.width), Math.max(0, this.height));
        boolean handled = this.uiRoot.onMouseDown(event.x(), event.y(), event.button(), screenClip);
        if (!handled) {
            this.focusController.clearFocus();
        }
        return handled || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.uiRoot == null) {
            return super.mouseReleased(event);
        }
        boolean handled = this.uiRoot.onMouseUp(event.x(), event.y(), event.button());
        return handled || super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (this.uiRoot == null) {
            return super.mouseDragged(event, deltaX, deltaY);
        }
        boolean handled = this.uiRoot.onMouseDragged(event.x(), event.y(), event.button(), deltaX, deltaY);
        return handled || super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.uiRoot == null) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        ensureLayout();
        Rect screenClip = new Rect(0, 0, Math.max(0, this.width), Math.max(0, this.height));
        boolean handled = this.uiRoot.onMouseScroll(mouseX, mouseY, scrollX, scrollY, screenClip);
        return handled || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.uiRoot == null) {
            return super.keyPressed(event);
        }
        this.focusController.clearDismountedFocus();

        int keyCode = event.key();
        if (keyCode == InputConstants.KEY_TAB) {
            List<UiNode> candidates = new ArrayList<>();
            this.uiRoot.collectFocusable(candidates);
            this.focusController.cycleFocus(candidates, event.hasShiftDown());
            return true;
        }

        UiNode focused = this.focusController.focused();
        if (focused != null && focused.isAttachedToRoot() && focused.isActive()) {
            if (focused.onKeyPressed(keyCode, event.modifiers())) {
                return true;
            }
        }

        return super.keyPressed(event);
    }
}
