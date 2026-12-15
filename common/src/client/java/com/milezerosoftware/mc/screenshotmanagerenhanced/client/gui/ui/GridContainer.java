package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui;

import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.HorizontalAlignment;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Insets;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.LayoutEngine;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Positioning;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Rect;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Sizing;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.VerticalAlignment;

/**
 * Multi-column grid container (supporting 3, 6, 8, or arbitrary column counts)
 * backed by {@link LayoutEngine#measureGrid} and {@link LayoutEngine#layoutGrid}.
 */
public class GridContainer extends UiContainer {

    private final int rows;
    private final int columns;
    private final UiNode[][] cells;
    private HorizontalAlignment horizontalAlignment = HorizontalAlignment.LEFT;
    private VerticalAlignment verticalAlignment = VerticalAlignment.TOP;

    protected GridContainer(Sizing horizontal, Sizing vertical, int rows, int columns) {
        if (rows < 0 || columns < 0) {
            throw new IllegalArgumentException("Grid dimensions must be non-negative: " + rows + "x" + columns);
        }
        this.rows = rows;
        this.columns = columns;
        this.cells = new UiNode[rows][columns];
        super.sizing(horizontal, vertical);
    }

    public static GridContainer of(Sizing horizontal, Sizing vertical, int rows, int columns) {
        return new GridContainer(horizontal, vertical, rows, columns);
    }

    public int rows() {
        return rows;
    }

    public int columns() {
        return columns;
    }

    public GridContainer child(UiNode cell, int row, int col) {
        if (row < 0 || row >= rows || col < 0 || col >= columns) {
            throw new IndexOutOfBoundsException(
                    "Grid cell (" + row + ", " + col + ") out of bounds for " + rows + "x" + columns);
        }
        UiNode existing = cells[row][col];
        if (existing != null) {
            removeChildInternal(existing);
        }
        cells[row][col] = cell;
        if (cell != null) {
            addChildInternal(cell);
        } else {
            markLayoutDirty();
        }
        return this;
    }

    @Override
    public void clearChildren() {
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < columns; c++) {
                cells[r][c] = null;
            }
        }
        super.clearChildren();
    }

    public GridContainer horizontalAlignment(HorizontalAlignment alignment) {
        this.horizontalAlignment = alignment != null ? alignment : HorizontalAlignment.LEFT;
        markLayoutDirty();
        return this;
    }

    public HorizontalAlignment horizontalAlignment() {
        return horizontalAlignment;
    }

    public GridContainer verticalAlignment(VerticalAlignment alignment) {
        this.verticalAlignment = alignment != null ? alignment : VerticalAlignment.TOP;
        markLayoutDirty();
        return this;
    }

    public VerticalAlignment verticalAlignment() {
        return verticalAlignment;
    }

    @Override
    public LayoutEngine.Size measureIntrinsic(int availableWidth, int availableHeight) {
        return LayoutEngine.measureGrid(cells, rows, columns, availableWidth, availableHeight, padding());
    }

    @Override
    public void layoutChildren(Rect contentBox) {
        LayoutEngine.layoutGrid(contentBox, cells, rows, columns, horizontalAlignment, verticalAlignment);
    }

    @Override
    public GridContainer id(String id) {
        super.id(id);
        return this;
    }

    @Override
    public GridContainer sizing(Sizing both) {
        super.sizing(both);
        return this;
    }

    @Override
    public GridContainer sizing(Sizing horizontal, Sizing vertical) {
        super.sizing(horizontal, vertical);
        return this;
    }

    @Override
    public GridContainer margins(Insets margins) {
        super.margins(margins);
        return this;
    }

    @Override
    public GridContainer padding(Insets padding) {
        super.padding(padding);
        return this;
    }

    @Override
    public GridContainer positioning(Positioning positioning) {
        super.positioning(positioning);
        return this;
    }

    @Override
    public GridContainer surface(UiSurface surface) {
        super.surface(surface);
        return this;
    }

    @Override
    public GridContainer onMouseScrollListener(MouseScrollListener listener) {
        super.onMouseScrollListener(listener);
        return this;
    }

    @Override
    public GridContainer onMouseDownListener(MouseDownListener listener) {
        super.onMouseDownListener(listener);
        return this;
    }
}
