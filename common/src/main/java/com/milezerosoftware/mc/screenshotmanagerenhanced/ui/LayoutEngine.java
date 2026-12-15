package com.milezerosoftware.mc.screenshotmanagerenhanced.ui;

import java.util.List;
import java.util.Objects;

/**
 * Pure-Java layout measurement and placement engine supporting vertical/horizontal flows,
 * multi-column grids, layered stacks, percentage relative pinning, margins, and padding.
 */
public final class LayoutEngine {

    public record Size(int width, int height) {
        public Size {
            width = Math.max(0, width);
            height = Math.max(0, height);
        }
    }

    public interface LayoutNode {
        Sizing horizontalSizing();

        Sizing verticalSizing();

        Insets margins();

        Insets padding();

        Positioning positioning();

        /**
         * Measures this node's intrinsic border-box size (excluding margins, including padding).
         */
        Size measureIntrinsic(int availableWidth, int availableHeight);

        Rect bounds();

        void setBounds(Rect bounds);

        void layoutChildren(Rect contentBox);
    }

    private LayoutEngine() {
    }

    /**
     * Resolves a single axis size according to sizing mode:
     * <ul>
     *     <li>FIXED   -> {@code sizing.value()}</li>
     *     <li>FILL    -> {@code max(0, round(availableInner * (pct / 100.0)) - marginSpan)}</li>
     *     <li>CONTENT -> {@code max(0, intrinsicSize + sizing.value() * 2)}</li>
     * </ul>
     */
    public static int resolveAxisSize(Sizing sizing, int availableInner, int intrinsicSize, int marginSpan) {
        Objects.requireNonNull(sizing, "sizing");
        return switch (sizing.method()) {
            case FIXED -> Math.max(0, sizing.value());
            case FILL -> {
                int clampedAvail = Math.max(0, availableInner);
                int filled = (int) Math.round(clampedAvail * (sizing.value() / 100.0));
                yield Math.max(0, filled - Math.max(0, marginSpan));
            }
            case CONTENT -> Math.max(0, Math.max(0, intrinsicSize) + sizing.value() * 2);
        };
    }

    public static int alignOffset(int availableSpan, int childFullSpan, HorizontalAlignment align) {
        HorizontalAlignment effective = align != null ? align : HorizontalAlignment.LEFT;
        return switch (effective) {
            case LEFT -> 0;
            case CENTER -> (availableSpan - childFullSpan) / 2;
            case RIGHT -> availableSpan - childFullSpan;
        };
    }

    public static int alignOffset(int availableSpan, int childFullSpan, VerticalAlignment align) {
        VerticalAlignment effective = align != null ? align : VerticalAlignment.TOP;
        return switch (effective) {
            case TOP -> 0;
            case CENTER -> (availableSpan - childFullSpan) / 2;
            case BOTTOM -> availableSpan - childFullSpan;
        };
    }

    /**
     * Places a child via percentage relative positioning within {@code innerBox}:
     * <pre>
     * x = innerBox.x() + margins.left() + round((innerBox.width() - (childW + margins.horizontal())) * (xPct / 100.0))
     * y = innerBox.y() + margins.top()  + round((innerBox.height() - (childH + margins.vertical())) * (yPct / 100.0))
     * </pre>
     */
    public static Rect placeRelative(
            Rect innerBox,
            int childW,
            int childH,
            Insets childMargins,
            int xPct,
            int yPct) {
        Objects.requireNonNull(innerBox, "innerBox");
        Insets m = safeInsets(childMargins);
        int safeW = Math.max(0, childW);
        int safeH = Math.max(0, childH);
        int fullW = safeW + m.horizontal();
        int fullH = safeH + m.vertical();
        int x = innerBox.x() + m.left() + (int) Math.round((innerBox.width() - fullW) * (xPct / 100.0));
        int y = innerBox.y() + m.top() + (int) Math.round((innerBox.height() - fullH) * (yPct / 100.0));
        return new Rect(x, y, safeW, safeH);
    }

    public static Size measureVerticalFlow(
            List<? extends LayoutNode> children,
            int availableWidth,
            int availableHeight,
            int gap,
            Insets padding) {
        Insets pad = safeInsets(padding);
        int innerW = Math.max(0, availableWidth - pad.horizontal());
        int innerH = Math.max(0, availableHeight - pad.vertical());
        int safeGap = Math.max(0, gap);

        int maxFullW = 0;
        int totalFullH = 0;
        int layoutCount = 0;

        if (children != null) {
            for (LayoutNode child : children) {
                if (child == null) {
                    continue;
                }
                Positioning pos = safePositioning(child.positioning());
                if (!pos.isLayout()) {
                    continue;
                }
                Insets m = safeInsets(child.margins());
                Size resolved = resolveChildSize(child, innerW, innerH);
                int fullW = resolved.width() + m.horizontal();
                int fullH = resolved.height() + m.vertical();
                maxFullW = Math.max(maxFullW, fullW);
                totalFullH += fullH;
                layoutCount++;
            }
        }

        if (layoutCount > 1) {
            totalFullH += safeGap * (layoutCount - 1);
        }

        return new Size(maxFullW + pad.horizontal(), totalFullH + pad.vertical());
    }

    public static void layoutVerticalFlow(
            Rect innerBox,
            List<? extends LayoutNode> children,
            int gap,
            HorizontalAlignment hAlign,
            VerticalAlignment vAlign) {
        Objects.requireNonNull(innerBox, "innerBox");
        if (children == null || children.isEmpty()) {
            return;
        }

        int safeGap = Math.max(0, gap);
        int count = children.size();
        Size[] sizes = new Size[count];
        int totalFlowHeight = 0;
        int layoutCount = 0;

        for (int i = 0; i < count; i++) {
            LayoutNode child = children.get(i);
            if (child == null) {
                continue;
            }
            sizes[i] = resolveChildSize(child, innerBox.width(), innerBox.height());
            if (safePositioning(child.positioning()).isLayout()) {
                Insets m = safeInsets(child.margins());
                totalFlowHeight += sizes[i].height() + m.vertical();
                layoutCount++;
            }
        }

        if (layoutCount > 1) {
            totalFlowHeight += safeGap * (layoutCount - 1);
        }

        int cursorY = innerBox.y() + alignOffset(innerBox.height(), totalFlowHeight, vAlign);

        for (int i = 0; i < count; i++) {
            LayoutNode child = children.get(i);
            if (child == null) {
                continue;
            }
            Size size = sizes[i];
            Insets m = safeInsets(child.margins());
            Positioning pos = safePositioning(child.positioning());

            Rect bounds;
            if (pos.isLayout()) {
                int fullW = size.width() + m.horizontal();
                int fullH = size.height() + m.vertical();
                int x = innerBox.x() + alignOffset(innerBox.width(), fullW, hAlign) + m.left();
                int y = cursorY + m.top();
                bounds = new Rect(x, y, size.width(), size.height());
                cursorY += fullH + safeGap;
            } else {
                bounds = placeNonLayoutChild(innerBox, size, m, pos);
            }

            applyBoundsAndLayoutChildren(child, bounds);
        }
    }

    public static Size measureHorizontalFlow(
            List<? extends LayoutNode> children,
            int availableWidth,
            int availableHeight,
            int gap,
            Insets padding) {
        Insets pad = safeInsets(padding);
        int innerW = Math.max(0, availableWidth - pad.horizontal());
        int innerH = Math.max(0, availableHeight - pad.vertical());
        int safeGap = Math.max(0, gap);

        int totalFullW = 0;
        int maxFullH = 0;
        int layoutCount = 0;

        if (children != null) {
            for (LayoutNode child : children) {
                if (child == null) {
                    continue;
                }
                Positioning pos = safePositioning(child.positioning());
                if (!pos.isLayout()) {
                    continue;
                }
                Insets m = safeInsets(child.margins());
                Size resolved = resolveChildSize(child, innerW, innerH);
                int fullW = resolved.width() + m.horizontal();
                int fullH = resolved.height() + m.vertical();
                totalFullW += fullW;
                maxFullH = Math.max(maxFullH, fullH);
                layoutCount++;
            }
        }

        if (layoutCount > 1) {
            totalFullW += safeGap * (layoutCount - 1);
        }

        return new Size(totalFullW + pad.horizontal(), maxFullH + pad.vertical());
    }

    public static void layoutHorizontalFlow(
            Rect innerBox,
            List<? extends LayoutNode> children,
            int gap,
            HorizontalAlignment hAlign,
            VerticalAlignment vAlign) {
        Objects.requireNonNull(innerBox, "innerBox");
        if (children == null || children.isEmpty()) {
            return;
        }

        int safeGap = Math.max(0, gap);
        int count = children.size();
        Size[] sizes = new Size[count];
        int totalFlowWidth = 0;
        int layoutCount = 0;

        for (int i = 0; i < count; i++) {
            LayoutNode child = children.get(i);
            if (child == null) {
                continue;
            }
            sizes[i] = resolveChildSize(child, innerBox.width(), innerBox.height());
            if (safePositioning(child.positioning()).isLayout()) {
                Insets m = safeInsets(child.margins());
                totalFlowWidth += sizes[i].width() + m.horizontal();
                layoutCount++;
            }
        }

        if (layoutCount > 1) {
            totalFlowWidth += safeGap * (layoutCount - 1);
        }

        int cursorX = innerBox.x() + alignOffset(innerBox.width(), totalFlowWidth, hAlign);

        for (int i = 0; i < count; i++) {
            LayoutNode child = children.get(i);
            if (child == null) {
                continue;
            }
            Size size = sizes[i];
            Insets m = safeInsets(child.margins());
            Positioning pos = safePositioning(child.positioning());

            Rect bounds;
            if (pos.isLayout()) {
                int fullW = size.width() + m.horizontal();
                int fullH = size.height() + m.vertical();
                int x = cursorX + m.left();
                int y = innerBox.y() + alignOffset(innerBox.height(), fullH, vAlign) + m.top();
                bounds = new Rect(x, y, size.width(), size.height());
                cursorX += fullW + safeGap;
            } else {
                bounds = placeNonLayoutChild(innerBox, size, m, pos);
            }

            applyBoundsAndLayoutChildren(child, bounds);
        }
    }

    public static Size measureGrid(
            LayoutNode[][] cells,
            int rows,
            int columns,
            int availableWidth,
            int availableHeight,
            Insets padding) {
        Insets pad = safeInsets(padding);
        if (cells == null || rows <= 0 || columns <= 0) {
            return new Size(pad.horizontal(), pad.vertical());
        }

        int innerW = Math.max(0, availableWidth - pad.horizontal());
        int innerH = Math.max(0, availableHeight - pad.vertical());
        int cellAvailW = innerW / columns;
        int cellAvailH = innerH / rows;

        int[] colWidths = new int[columns];
        int[] rowHeights = new int[rows];

        for (int r = 0; r < rows && r < cells.length; r++) {
            LayoutNode[] rowArr = cells[r];
            if (rowArr == null) {
                continue;
            }
            for (int c = 0; c < columns && c < rowArr.length; c++) {
                LayoutNode cell = rowArr[c];
                if (cell == null) {
                    continue;
                }
                Insets m = safeInsets(cell.margins());
                Size resolved = resolveChildSize(cell, cellAvailW, cellAvailH);
                colWidths[c] = Math.max(colWidths[c], resolved.width() + m.horizontal());
                rowHeights[r] = Math.max(rowHeights[r], resolved.height() + m.vertical());
            }
        }

        int totalW = 0;
        for (int cw : colWidths) {
            totalW += cw;
        }
        int totalH = 0;
        for (int rh : rowHeights) {
            totalH += rh;
        }

        return new Size(totalW + pad.horizontal(), totalH + pad.vertical());
    }

    public static void layoutGrid(
            Rect innerBox,
            LayoutNode[][] cells,
            int rows,
            int columns,
            HorizontalAlignment hAlign,
            VerticalAlignment vAlign) {
        Objects.requireNonNull(innerBox, "innerBox");
        if (cells == null || rows <= 0 || columns <= 0) {
            return;
        }

        int cellAvailW = innerBox.width() / columns;
        int cellAvailH = innerBox.height() / rows;

        int[] colWidths = new int[columns];
        int[] rowHeights = new int[rows];
        Size[][] resolvedSizes = new Size[rows][columns];

        for (int r = 0; r < rows && r < cells.length; r++) {
            LayoutNode[] rowArr = cells[r];
            if (rowArr == null) {
                continue;
            }
            for (int c = 0; c < columns && c < rowArr.length; c++) {
                LayoutNode cell = rowArr[c];
                if (cell == null) {
                    continue;
                }
                Insets m = safeInsets(cell.margins());
                Size resolved = resolveChildSize(cell, cellAvailW, cellAvailH);
                resolvedSizes[r][c] = resolved;
                colWidths[c] = Math.max(colWidths[c], resolved.width() + m.horizontal());
                rowHeights[r] = Math.max(rowHeights[r], resolved.height() + m.vertical());
            }
        }

        int totalW = 0;
        for (int cw : colWidths) {
            totalW += cw;
        }
        int totalH = 0;
        for (int rh : rowHeights) {
            totalH += rh;
        }

        int startX = innerBox.x() + alignOffset(innerBox.width(), totalW, hAlign);
        int curY = innerBox.y() + alignOffset(innerBox.height(), totalH, vAlign);

        for (int r = 0; r < rows && r < cells.length; r++) {
            LayoutNode[] rowArr = cells[r];
            int curX = startX;
            if (rowArr != null) {
                for (int c = 0; c < columns && c < rowArr.length; c++) {
                    LayoutNode cell = rowArr[c];
                    if (cell != null && resolvedSizes[r][c] != null) {
                        Size size = resolvedSizes[r][c];
                        Insets m = safeInsets(cell.margins());
                        int fullW = size.width() + m.horizontal();
                        int fullH = size.height() + m.vertical();
                        int x = curX + alignOffset(colWidths[c], fullW, hAlign) + m.left();
                        int y = curY + alignOffset(rowHeights[r], fullH, vAlign) + m.top();
                        applyBoundsAndLayoutChildren(cell, new Rect(x, y, size.width(), size.height()));
                    }
                    curX += colWidths[c];
                }
            }
            curY += rowHeights[r];
        }
    }

    public static Size measureStack(
            List<? extends LayoutNode> children,
            int availableWidth,
            int availableHeight,
            Insets padding) {
        Insets pad = safeInsets(padding);
        int innerW = Math.max(0, availableWidth - pad.horizontal());
        int innerH = Math.max(0, availableHeight - pad.vertical());

        int maxFullW = 0;
        int maxFullH = 0;

        if (children != null) {
            for (LayoutNode child : children) {
                if (child == null) {
                    continue;
                }
                Insets m = safeInsets(child.margins());
                Size resolved = resolveChildSize(child, innerW, innerH);
                maxFullW = Math.max(maxFullW, resolved.width() + m.horizontal());
                maxFullH = Math.max(maxFullH, resolved.height() + m.vertical());
            }
        }

        return new Size(maxFullW + pad.horizontal(), maxFullH + pad.vertical());
    }

    public static void layoutStack(
            Rect innerBox,
            List<? extends LayoutNode> children,
            HorizontalAlignment hAlign,
            VerticalAlignment vAlign) {
        Objects.requireNonNull(innerBox, "innerBox");
        if (children == null || children.isEmpty()) {
            return;
        }

        for (LayoutNode child : children) {
            if (child == null) {
                continue;
            }
            Size size = resolveChildSize(child, innerBox.width(), innerBox.height());
            Insets m = safeInsets(child.margins());
            Positioning pos = safePositioning(child.positioning());

            Rect bounds;
            if (pos.isLayout()) {
                int fullW = size.width() + m.horizontal();
                int fullH = size.height() + m.vertical();
                int x = innerBox.x() + alignOffset(innerBox.width(), fullW, hAlign) + m.left();
                int y = innerBox.y() + alignOffset(innerBox.height(), fullH, vAlign) + m.top();
                bounds = new Rect(x, y, size.width(), size.height());
            } else {
                bounds = placeNonLayoutChild(innerBox, size, m, pos);
            }

            applyBoundsAndLayoutChildren(child, bounds);
        }
    }

    public static Size resolveChildSize(LayoutNode child, int availableInnerW, int availableInnerH) {
        Objects.requireNonNull(child, "child");
        Sizing hs = child.horizontalSizing() != null ? child.horizontalSizing() : Sizing.content();
        Sizing vs = child.verticalSizing() != null ? child.verticalSizing() : Sizing.content();
        Insets m = safeInsets(child.margins());

        int knownW = hs.isContent()
                ? Math.max(0, availableInnerW - m.horizontal())
                : resolveAxisSize(hs, availableInnerW, 0, m.horizontal());
        int knownH = vs.isContent()
                ? Math.max(0, availableInnerH - m.vertical())
                : resolveAxisSize(vs, availableInnerH, 0, m.vertical());

        if (!hs.isContent() && !vs.isContent()) {
            return new Size(knownW, knownH);
        }

        Size intrinsic = child.measureIntrinsic(knownW, knownH);
        int intrinsicW = intrinsic != null ? intrinsic.width() : 0;
        int intrinsicH = intrinsic != null ? intrinsic.height() : 0;

        int finalW = resolveAxisSize(hs, availableInnerW, intrinsicW, m.horizontal());
        int finalH = resolveAxisSize(vs, availableInnerH, intrinsicH, m.vertical());
        return new Size(finalW, finalH);
    }

    public static Rect innerBoxOf(Rect bounds, Insets padding) {
        Insets p = safeInsets(padding);
        int iw = Math.max(0, bounds.width() - p.horizontal());
        int ih = Math.max(0, bounds.height() - p.vertical());
        return new Rect(bounds.x() + p.left(), bounds.y() + p.top(), iw, ih);
    }

    private static Rect placeNonLayoutChild(Rect innerBox, Size size, Insets margins, Positioning pos) {
        if (pos.isRelative()) {
            return placeRelative(innerBox, size.width(), size.height(), margins, pos.x(), pos.y());
        }
        int x = innerBox.x() + pos.x() + margins.left();
        int y = innerBox.y() + pos.y() + margins.top();
        return new Rect(x, y, size.width(), size.height());
    }

    private static void applyBoundsAndLayoutChildren(LayoutNode child, Rect bounds) {
        child.setBounds(bounds);
        child.layoutChildren(innerBoxOf(bounds, child.padding()));
    }

    private static Insets safeInsets(Insets insets) {
        return insets != null ? insets : Insets.NONE;
    }

    private static Positioning safePositioning(Positioning positioning) {
        return positioning != null ? positioning : Positioning.layout();
    }
}
