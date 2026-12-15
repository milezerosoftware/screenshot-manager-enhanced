package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui;

import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.HorizontalAlignment;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Insets;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.LayoutEngine;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Positioning;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Rect;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Sizing;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.VerticalAlignment;
import net.minecraft.network.chat.Component;

import java.util.Objects;

/**
 * Linear vertical or horizontal flow container backed by {@link LayoutEngine}.
 * Children with {@link Positioning.Type#RELATIVE} or {@link Positioning.Type#ABSOLUTE}
 * are excluded from linear flow accumulation and placed independently against the inner box.
 */
public class FlowContainer extends UiContainer {

    public enum Axis {
        VERTICAL,
        HORIZONTAL
    }

    private final Axis axis;
    private int gap = 0;
    private HorizontalAlignment horizontalAlignment = HorizontalAlignment.LEFT;
    private VerticalAlignment verticalAlignment = VerticalAlignment.TOP;

    protected FlowContainer(Axis axis, Sizing horizontal, Sizing vertical) {
        this.axis = Objects.requireNonNull(axis, "axis");
        super.sizing(horizontal, vertical);
    }

    public static FlowContainer vertical(Sizing horizontal, Sizing vertical) {
        return new FlowContainer(Axis.VERTICAL, horizontal, vertical);
    }

    public static FlowContainer horizontal(Sizing horizontal, Sizing vertical) {
        return new FlowContainer(Axis.HORIZONTAL, horizontal, vertical);
    }

    public Axis axis() {
        return axis;
    }

    public FlowContainer child(UiNode child) {
        addChildInternal(child);
        return this;
    }

    public FlowContainer gap(int gap) {
        this.gap = Math.max(0, gap);
        markLayoutDirty();
        return this;
    }

    public int gap() {
        return gap;
    }

    public FlowContainer horizontalAlignment(HorizontalAlignment alignment) {
        this.horizontalAlignment = alignment != null ? alignment : HorizontalAlignment.LEFT;
        markLayoutDirty();
        return this;
    }

    public HorizontalAlignment horizontalAlignment() {
        return horizontalAlignment;
    }

    public FlowContainer verticalAlignment(VerticalAlignment alignment) {
        this.verticalAlignment = alignment != null ? alignment : VerticalAlignment.TOP;
        markLayoutDirty();
        return this;
    }

    public VerticalAlignment verticalAlignment() {
        return verticalAlignment;
    }

    @Override
    public LayoutEngine.Size measureIntrinsic(int availableWidth, int availableHeight) {
        if (axis == Axis.VERTICAL) {
            return LayoutEngine.measureVerticalFlow(children, availableWidth, availableHeight, gap, padding());
        }
        return LayoutEngine.measureHorizontalFlow(children, availableWidth, availableHeight, gap, padding());
    }

    @Override
    public void layoutChildren(Rect contentBox) {
        if (axis == Axis.VERTICAL) {
            LayoutEngine.layoutVerticalFlow(contentBox, children, gap, horizontalAlignment, verticalAlignment);
        } else {
            LayoutEngine.layoutHorizontalFlow(contentBox, children, gap, horizontalAlignment, verticalAlignment);
        }
    }

    @Override
    public FlowContainer id(String id) {
        super.id(id);
        return this;
    }

    @Override
    public FlowContainer sizing(Sizing both) {
        super.sizing(both);
        return this;
    }

    @Override
    public FlowContainer sizing(Sizing horizontal, Sizing vertical) {
        super.sizing(horizontal, vertical);
        return this;
    }

    @Override
    public FlowContainer margins(Insets margins) {
        super.margins(margins);
        return this;
    }

    @Override
    public FlowContainer padding(Insets padding) {
        super.padding(padding);
        return this;
    }

    @Override
    public FlowContainer positioning(Positioning positioning) {
        super.positioning(positioning);
        return this;
    }

    @Override
    public FlowContainer surface(UiSurface surface) {
        super.surface(surface);
        return this;
    }

    @Override
    public FlowContainer tooltip(Component tooltip) {
        super.tooltip(tooltip);
        return this;
    }

    @Override
    public FlowContainer handCursor(boolean handCursor) {
        super.handCursor(handCursor);
        return this;
    }

    @Override
    public FlowContainer blocksPointer(boolean blocksPointer) {
        super.blocksPointer(blocksPointer);
        return this;
    }

    @Override
    public FlowContainer onMouseScrollListener(MouseScrollListener listener) {
        super.onMouseScrollListener(listener);
        return this;
    }

    @Override
    public FlowContainer onMouseDownListener(MouseDownListener listener) {
        super.onMouseDownListener(listener);
        return this;
    }

    @Override
    public FlowContainer onMouseEnter(Runnable listener) {
        super.onMouseEnter(listener);
        return this;
    }

    @Override
    public FlowContainer onMouseLeave(Runnable listener) {
        super.onMouseLeave(listener);
        return this;
    }
}
