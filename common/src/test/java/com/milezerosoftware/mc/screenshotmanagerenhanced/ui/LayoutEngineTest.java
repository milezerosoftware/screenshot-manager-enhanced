package com.milezerosoftware.mc.screenshotmanagerenhanced.ui;

import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.LayoutEngine.LayoutNode;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.LayoutEngine.Size;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LayoutEngineTest {

    /**
     * Lightweight pure-Java test double implementing {@link LayoutNode}.
     */
    private static class StubNode implements LayoutNode {
        Sizing hSizing;
        Sizing vSizing;
        Insets margins = Insets.NONE;
        Insets padding = Insets.NONE;
        Positioning positioning = Positioning.layout();
        Size intrinsic;
        Rect bounds = Rect.EMPTY;
        Runnable onLayoutChildren;

        StubNode(Sizing hSizing, Sizing vSizing, int intrinsicW, int intrinsicH) {
            this.hSizing = hSizing;
            this.vSizing = vSizing;
            this.intrinsic = new Size(intrinsicW, intrinsicH);
        }

        static StubNode fixed(int w, int h) {
            return new StubNode(Sizing.fixed(w), Sizing.fixed(h), w, h);
        }

        static StubNode content(int intrinsicW, int intrinsicH) {
            return new StubNode(Sizing.content(), Sizing.content(), intrinsicW, intrinsicH);
        }

        StubNode margins(Insets m) {
            this.margins = m;
            return this;
        }

        StubNode padding(Insets p) {
            this.padding = p;
            return this;
        }

        StubNode positioning(Positioning p) {
            this.positioning = p;
            return this;
        }

        @Override
        public Sizing horizontalSizing() {
            return hSizing;
        }

        @Override
        public Sizing verticalSizing() {
            return vSizing;
        }

        @Override
        public Insets margins() {
            return margins;
        }

        @Override
        public Insets padding() {
            return padding;
        }

        @Override
        public Positioning positioning() {
            return positioning;
        }

        @Override
        public Size measureIntrinsic(int availableWidth, int availableHeight) {
            return intrinsic;
        }

        @Override
        public Rect bounds() {
            return bounds;
        }

        @Override
        public void setBounds(Rect bounds) {
            this.bounds = bounds;
        }

        @Override
        public void layoutChildren(Rect contentBox) {
            if (onLayoutChildren != null) {
                onLayoutChildren.run();
            }
        }
    }

    @Test
    void resolveAxisSizeHandlesFixedFillAndContentWithMargins() {
        assertEquals(64, LayoutEngine.resolveAxisSize(Sizing.fixed(64), 500, 10, 8));
        assertEquals(490, LayoutEngine.resolveAxisSize(Sizing.fill(100), 500, 10, 10));
        assertEquals(320, LayoutEngine.resolveAxisSize(Sizing.fill(80), 400, 10, 0));
        assertEquals(290, LayoutEngine.resolveAxisSize(Sizing.fill(75), 400, 10, 10));
        assertEquals(0, LayoutEngine.resolveAxisSize(Sizing.fill(10), 100, 0, 25)); // clamped >= 0
        assertEquals(50, LayoutEngine.resolveAxisSize(Sizing.content(), 500, 50, 10));
        assertEquals(58, LayoutEngine.resolveAxisSize(Sizing.content(4), 500, 50, 10));
    }

    @Test
    void verticalFlowAppliesGapMarginsPaddingAndAlignment() {
        StubNode a = StubNode.fixed(100, 20).margins(Insets.top(4).withBottom(2));
        StubNode b = StubNode.fixed(60, 30);
        List<LayoutNode> children = List.of(a, b);

        // Measure with padding(10) and gap=6:
        // fullA = (100, 26), fullB = (60, 30) -> contentW = 100, contentH = 26 + 6 + 30 = 62 -> +20 padding = (120, 82)
        Size measured = LayoutEngine.measureVerticalFlow(children, 400, 400, 6, Insets.of(10));
        assertEquals(new Size(120, 82), measured);

        // Layout centered horizontally & vertically in innerBox (10, 20, 200, 100)
        // totalFlowH = 62 -> startY = 20 + (100 - 62)/2 = 39
        LayoutEngine.layoutVerticalFlow(
                new Rect(10, 20, 200, 100),
                children,
                6,
                HorizontalAlignment.CENTER,
                VerticalAlignment.CENTER);

        // a: x = 10 + (200 - 100)/2 = 60, y = 39 + 4 = 43
        assertEquals(new Rect(60, 43, 100, 20), a.bounds());
        // cursorY advances by 26 + 6 = 32 -> 71; b: x = 10 + (200 - 60)/2 = 80, y = 71
        assertEquals(new Rect(80, 71, 60, 30), b.bounds());
    }

    @Test
    void horizontalFlowExcludesRelativeChildrenFromLinearAccumulation() {
        // Mirrors GalleryScreen bottomBar: padded horizontalFlow(fill 100, fixed 30)
        // with relative-pinned Left (0, 50), Center (50, 50), Right (100, 20) + a normal linear child
        StubNode backBtn = StubNode.fixed(90, 20).positioning(Positioning.relative(0, 50));
        StubNode pagination = StubNode.fixed(180, 20).positioning(Positioning.relative(50, 50));
        StubNode openFolder = StubNode.fixed(90, 20).positioning(Positioning.relative(100, 20));
        StubNode linearChild = StubNode.fixed(40, 10);

        List<LayoutNode> children = List.of(backBtn, pagination, openFolder, linearChild);

        // Measure only counts LAYOUT children (linearChild: 40x10) + horizontal padding 20*2 = 40
        Size measured = LayoutEngine.measureHorizontalFlow(children, 800, 30, 8, Insets.horizontal(20));
        assertEquals(new Size(80, 10), measured);

        // innerBox after horizontal padding(20) on an 800x30 bar at y=400: (20, 400, 760, 30)
        Rect inner = new Rect(20, 400, 760, 30);
        LayoutEngine.layoutHorizontalFlow(inner, children, 8, HorizontalAlignment.LEFT, VerticalAlignment.CENTER);

        // Left-pinned (0%, 50%): x = 20, y = 400 + round((30 - 20) * 0.5) = 405
        assertEquals(new Rect(20, 405, 90, 20), backBtn.bounds());
        // Center-pinned (50%, 50%): x = 20 + round((760 - 180) * 0.5) = 310, y = 405
        assertEquals(new Rect(310, 405, 180, 20), pagination.bounds());
        // Right-pinned (100%, 20%): x = 20 + (760 - 90) = 690, y = 400 + round(10 * 0.2) = 402
        assertEquals(new Rect(690, 402, 90, 20), openFolder.bounds());
        // Linear child is NOT shifted by the relative-pinned children: starts at x=20, vertically centered at y=410
        assertEquals(new Rect(20, 410, 40, 10), linearChild.bounds());
    }

    @Test
    void gridLayoutSupportsThreeSixAndEightColumnsWithPartialRowFillersAndCentering() {
        for (int cols : new int[]{3, 6, 8}) {
            int itemCount = cols + 2; // 1 full row + partial 2nd row
            int rows = 2;
            int cellW = 80;
            int cellH = 45;
            int margin = 3; // halfSpacing = 3 -> full cell = 86 x 51

            StubNode[][] cells = new StubNode[rows][cols];
            for (int i = 0; i < rows * cols; i++) {
                StubNode cell = StubNode.fixed(cellW, cellH).margins(Insets.of(margin));
                cells[i / cols][i % cols] = cell;
            }

            Size measured = LayoutEngine.measureGrid(cells, rows, cols, 1200, 600, Insets.NONE);
            int expectedTotalW = cols * (cellW + 2 * margin);
            int expectedTotalH = rows * (cellH + 2 * margin);
            assertEquals(new Size(expectedTotalW, expectedTotalH), measured);

            int containerW = expectedTotalW + 40; // 20px slack on each side when centered
            Rect inner = new Rect(10, 50, containerW, expectedTotalH);
            LayoutEngine.layoutGrid(inner, cells, rows, cols, HorizontalAlignment.CENTER, VerticalAlignment.TOP);

            int startX = 10 + 20;
            // First cell (0, 0)
            assertEquals(new Rect(startX + margin, 50 + margin, cellW, cellH), cells[0][0].bounds());
            // Last real item on partial row (1, 1)
            assertEquals(
                    new Rect(startX + (cellW + 2 * margin) + margin, 50 + (cellH + 2 * margin) + margin, cellW, cellH),
                    cells[1][1].bounds());
            // Final filler cell (1, cols - 1) preserves row alignment cleanly
            assertEquals(
                    new Rect(startX + (cols - 1) * (cellW + 2 * margin) + margin, 50 + (cellH + 2 * margin) + margin, cellW, cellH),
                    cells[1][cols - 1].bounds());
        }
    }

    @Test
    void stackLayoutSupportsOverlayRelativePinningWithMarginsAndFillSizing() {
        // Mirrors SingleImageScreen narrow-screen overlay mode:
        // middleStack = (fill 100, fill 75) on a 320x240 viewport -> 320x180
        // child 0: imageContainer (fill 100, fill 100)
        // child 1: inspectorCard (fixed 176, fill 100), relative(100, 50), margins(right = 6)
        StubNode imageContainer = new StubNode(Sizing.fill(100), Sizing.fill(100), 0, 0);
        StubNode inspectorCard = new StubNode(Sizing.fixed(176), Sizing.fill(100), 0, 0)
                .positioning(Positioning.relative(100, 50))
                .margins(Insets.right(6));

        List<LayoutNode> children = new ArrayList<>();
        children.add(imageContainer);
        children.add(inspectorCard);

        Rect stackInner = new Rect(0, 30, 320, 180);
        LayoutEngine.layoutStack(stackInner, children, HorizontalAlignment.CENTER, VerticalAlignment.CENTER);

        assertEquals(new Rect(0, 30, 320, 180), imageContainer.bounds());
        // inspectorCard: fullW = 176 + 6 = 182 -> x = 0 + 0 + (320 - 182) = 138; right edge = 314 (6px right margin)
        assertEquals(new Rect(138, 30, 176, 180), inspectorCard.bounds());
    }

    @Test
    void absolutePositioningPlacesChildAtExplicitOffsetPlusMargins() {
        StubNode abs = StubNode.fixed(40, 20)
                .positioning(Positioning.absolute(15, 25))
                .margins(Insets.of(2, 3, 4, 5));

        LayoutEngine.layoutStack(
                new Rect(100, 200, 300, 300),
                List.of(abs),
                HorizontalAlignment.CENTER,
                VerticalAlignment.CENTER);

        assertEquals(new Rect(100 + 15 + 4, 200 + 25 + 2, 40, 20), abs.bounds());
    }
}
