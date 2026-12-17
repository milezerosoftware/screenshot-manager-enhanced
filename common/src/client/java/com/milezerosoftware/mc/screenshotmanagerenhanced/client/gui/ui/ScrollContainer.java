package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui;

import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Insets;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.LayoutEngine;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Positioning;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Rect;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.ScrollMath;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Sizing;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.Objects;

/**
 * Vertically scrollable container using exclusively vanilla {@link UiRenderContext#enableScissor}
 * clipping (zero raw OpenGL) and clipped pointer/hover/tooltip dispatch.
 */
public class ScrollContainer extends UiContainer {

    private static final int TRACK_COLOR = 0x44000000;
    private static final int THUMB_COLOR = 0xAAFFFFFF;
    private static final int THUMB_HOVER_COLOR = 0xDDFFFFFF;

    private final UiNode content;
    private double scrollOffset = 0.0;
    private int lastViewportHeight = 0;
    private int lastContentHeight = 0;
    private Rect lastContentBox = Rect.EMPTY;

    private boolean draggingScrollbar = false;
    private double dragStartMouseY = 0.0;
    private double dragStartOffset = 0.0;

    protected ScrollContainer(Sizing horizontal, Sizing vertical, UiNode content) {
        this.content = Objects.requireNonNull(content, "content");
        super.sizing(horizontal, vertical);
        addChildInternal(content);
    }

    public static ScrollContainer vertical(Sizing horizontal, Sizing vertical, UiNode content) {
        return new ScrollContainer(horizontal, vertical, content);
    }

    public UiNode content() {
        return content;
    }

    public double scrollOffset() {
        return scrollOffset;
    }

    public int viewportHeight() {
        return lastViewportHeight;
    }

    public int maxScroll() {
        return ScrollMath.computeMaxScroll(lastContentHeight, lastViewportHeight);
    }

    public void scrollTo(double progress) {
        scrollToOffset(ScrollMath.progressToOffset(progress, maxScroll()));
    }

    public void scrollToOffset(double offset) {
        double clamped = ScrollMath.clampOffset(offset, maxScroll());
        if (Math.abs(clamped - this.scrollOffset) > 1e-9) {
            this.scrollOffset = clamped;
            repositionContentIfLaidOut();
            markLayoutDirty();
        }
    }

    private void repositionContentIfLaidOut() {
        if (lastContentBox.isEmpty()) {
            return;
        }
        layoutContentAtCurrentOffset(lastContentBox);
    }

    @Override
    public LayoutEngine.Size measureIntrinsic(int availableWidth, int availableHeight) {
        Insets pad = padding();
        int innerW = Math.max(0, availableWidth - pad.horizontal());
        int innerH = Math.max(0, availableHeight - pad.vertical());
        LayoutEngine.Size childSize = LayoutEngine.resolveChildSize(content, innerW, innerH);
        Insets m = content.margins();
        return new LayoutEngine.Size(
                childSize.width() + m.horizontal() + pad.horizontal(),
                childSize.height() + m.vertical() + pad.vertical());
    }

    @Override
    public void layoutChildren(Rect contentBox) {
        this.lastContentBox = contentBox != null ? contentBox : Rect.EMPTY;
        this.lastViewportHeight = this.lastContentBox.height();
        layoutContentAtCurrentOffset(this.lastContentBox);
    }

    private void layoutContentAtCurrentOffset(Rect contentBox) {
        Insets contentMargins = content.margins();
        LayoutEngine.Size contentSize = LayoutEngine.resolveChildSize(content, contentBox.width(), contentBox.height());
        this.lastContentHeight = contentSize.height() + contentMargins.vertical();
        this.scrollOffset = ScrollMath.clampOffset(this.scrollOffset, maxScroll());

        int contentX = contentBox.x() + contentMargins.left();
        int contentY = contentBox.y() + contentMargins.top() - (int) Math.round(this.scrollOffset);
        Rect contentBounds = new Rect(contentX, contentY, contentSize.width(), contentSize.height());
        content.setBounds(contentBounds);
        content.layoutChildren(LayoutEngine.innerBoxOf(contentBounds, content.padding()));
    }

    @Override
    protected void renderContent(UiRenderContext ctx, int mouseX, int mouseY, float partialTick, Rect clipRect) {
        Rect viewport = innerBox();
        Rect childClip = clipRect.intersect(viewport);
        if (childClip.isEmpty()) {
            return;
        }

        ctx.enableScissor(childClip.x(), childClip.y(), childClip.right(), childClip.bottom());
        try {
            content.render(ctx, mouseX, mouseY, partialTick, childClip);
        } finally {
            ctx.disableScissor();
        }

        if (maxScroll() > 0) {
            ScrollMath.ThumbMetrics thumb = ScrollMath.computeThumb(viewport, lastContentHeight, scrollOffset);
            if (thumb.trackWidth() > 0 && thumb.trackHeight() > 0) {
                ctx.fill(
                        thumb.trackX(),
                        thumb.trackY(),
                        thumb.trackX() + thumb.trackWidth(),
                        thumb.trackY() + thumb.trackHeight(),
                        TRACK_COLOR);
                boolean highlighted = draggingScrollbar
                        || (childClip.contains(mouseX, mouseY) && thumb.thumbRect().contains(mouseX, mouseY));
                ctx.fill(
                        thumb.trackX(),
                        thumb.thumbY(),
                        thumb.trackX() + thumb.trackWidth(),
                        thumb.thumbY() + thumb.thumbHeight(),
                        highlighted ? THUMB_HOVER_COLOR : THUMB_COLOR);
            }
        }
    }

    @Override
    public void updateHover(double mouseX, double mouseY, Rect clipRect) {
        setHoveredState(isPointWithinClippedBounds(mouseX, mouseY, clipRect));
        Rect childClip = clipRect != null ? clipRect.intersect(innerBox()) : Rect.EMPTY;
        content.updateHover(mouseX, mouseY, childClip);
    }

    @Override
    public boolean onMouseDown(double mouseX, double mouseY, int button, Rect clipRect) {
        if (!isPointWithinClippedBounds(mouseX, mouseY, clipRect)) {
            return false;
        }
        if (fireMouseDownListeners(mouseX, mouseY, button)) {
            return true;
        }

        Rect viewport = innerBox();
        Rect childClip = clipRect.intersect(viewport);
        if (childClip.isEmpty()) {
            return blocksPointer();
        }

        if (button == InputConstants.MOUSE_BUTTON_LEFT && maxScroll() > 0) {
            ScrollMath.ThumbMetrics thumb = ScrollMath.computeThumb(viewport, lastContentHeight, scrollOffset);
            if (thumb.trackRect().contains(mouseX, mouseY)) {
                if (!thumb.thumbRect().contains(mouseX, mouseY)) {
                    int travel = Math.max(1, thumb.trackHeight() - thumb.thumbHeight());
                    double targetThumbTop = mouseY - thumb.trackY() - (thumb.thumbHeight() / 2.0);
                    double progress = Math.max(0.0, Math.min(1.0, targetThumbTop / travel));
                    scrollTo(progress);
                }
                this.draggingScrollbar = true;
                this.dragStartMouseY = mouseY;
                this.dragStartOffset = this.scrollOffset;
                return true;
            }
        }

        if (content.onMouseDown(mouseX, mouseY, button, childClip)) {
            return true;
        }
        return blocksPointer();
    }

    @Override
    public boolean onMouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingScrollbar && button == InputConstants.MOUSE_BUTTON_LEFT) {
            int max = maxScroll();
            if (max > 0) {
                ScrollMath.ThumbMetrics thumb = ScrollMath.computeThumb(innerBox(), lastContentHeight, dragStartOffset);
                double nextOffset = ScrollMath.dragDeltaToOffset(
                        dragStartOffset,
                        mouseY - dragStartMouseY,
                        thumb.trackHeight(),
                        thumb.thumbHeight(),
                        max);
                scrollToOffset(nextOffset);
            }
            return true;
        }
        return content.onMouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean onMouseUp(double mouseX, double mouseY, int button) {
        boolean wasDragging = this.draggingScrollbar;
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            this.draggingScrollbar = false;
        }
        boolean childHandled = content.onMouseUp(mouseX, mouseY, button);
        return wasDragging || childHandled;
    }

    @Override
    public boolean onMouseScroll(double mouseX, double mouseY, double scrollX, double scrollY, Rect clipRect) {
        if (!isPointWithinClippedBounds(mouseX, mouseY, clipRect)) {
            return false;
        }
        if (fireMouseScrollListeners(mouseX, mouseY, scrollY)) {
            return true;
        }
        Rect childClip = clipRect.intersect(innerBox());
        if (!childClip.isEmpty() && content.onMouseScroll(mouseX, mouseY, scrollX, scrollY, childClip)) {
            return true;
        }
        int max = maxScroll();
        if (max > 0 && scrollY != 0.0) {
            double next = ScrollMath.applyWheelDelta(scrollOffset, scrollY, ScrollMath.DEFAULT_SCROLL_STEP, max);
            scrollToOffset(next);
            return true;
        }
        return blocksPointer();
    }

    @Override
    public UiNode findHoveredTooltipNode(double mouseX, double mouseY, Rect clipRect) {
        if (!isPointWithinClippedBounds(mouseX, mouseY, clipRect)) {
            return null;
        }
        Rect childClip = clipRect.intersect(innerBox());
        if (!childClip.isEmpty()) {
            UiNode found = content.findHoveredTooltipNode(mouseX, mouseY, childClip);
            if (found != null) {
                return found;
            }
        }
        return tooltip() != null ? this : null;
    }

    @Override
    public boolean wantsHandCursor(double mouseX, double mouseY, Rect clipRect) {
        if (!isPointWithinClippedBounds(mouseX, mouseY, clipRect)) {
            return false;
        }
        Rect childClip = clipRect.intersect(innerBox());
        if (!childClip.isEmpty() && content.wantsHandCursor(mouseX, mouseY, childClip)) {
            return true;
        }
        return isHandCursor() && isActive();
    }

    @Override
    public ScrollContainer id(String id) {
        super.id(id);
        return this;
    }

    @Override
    public ScrollContainer sizing(Sizing both) {
        super.sizing(both);
        return this;
    }

    @Override
    public ScrollContainer sizing(Sizing horizontal, Sizing vertical) {
        super.sizing(horizontal, vertical);
        return this;
    }

    @Override
    public ScrollContainer margins(Insets margins) {
        super.margins(margins);
        return this;
    }

    @Override
    public ScrollContainer padding(Insets padding) {
        super.padding(padding);
        return this;
    }

    @Override
    public ScrollContainer positioning(Positioning positioning) {
        super.positioning(positioning);
        return this;
    }

    @Override
    public ScrollContainer surface(UiSurface surface) {
        super.surface(surface);
        return this;
    }

    @Override
    public ScrollContainer blocksPointer(boolean blocksPointer) {
        super.blocksPointer(blocksPointer);
        return this;
    }

    @Override
    public ScrollContainer onMouseScrollListener(MouseScrollListener listener) {
        super.onMouseScrollListener(listener);
        return this;
    }

    @Override
    public ScrollContainer onMouseDownListener(MouseDownListener listener) {
        super.onMouseDownListener(listener);
        return this;
    }
}
