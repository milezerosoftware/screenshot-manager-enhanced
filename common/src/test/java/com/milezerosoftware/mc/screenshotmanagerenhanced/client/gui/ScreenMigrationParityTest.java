package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui;

import com.milezerosoftware.mc.screenshotmanagerenhanced.client.util.GalleryDirectoryScanner;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.util.GalleryNavigation;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.util.ScreenshotMetadataFormatter;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.util.ScreenshotMetadataFormatter.InspectorLayout;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.FocusController;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.FocusSource;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.HorizontalAlignment;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Insets;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.LayoutEngine;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Positioning;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Rect;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.ScrollMath;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Sizing;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.VerticalAlignment;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pure-Java parity tests exercising the exact layout geometry, grid/filler alignment,
 * scroll-into-view calculations, responsive inspector overlay/side-by-side layout,
 * and Tab-focus isolation rules required by GalleryScreen and SingleImageScreen.
 */
class ScreenMigrationParityTest {

    private static final class StubLayoutNode implements LayoutEngine.LayoutNode {
        private final Sizing hSizing;
        private final Sizing vSizing;
        private final Insets margins;
        private final Insets padding;
        private final Positioning positioning;
        private final int intrinsicW;
        private final int intrinsicH;
        private Rect bounds = new Rect(0, 0, 0, 0);

        StubLayoutNode(Sizing hSizing, Sizing vSizing, Insets margins, Insets padding, Positioning positioning,
                       int intrinsicW, int intrinsicH) {
            this.hSizing = hSizing;
            this.vSizing = vSizing;
            this.margins = margins;
            this.padding = padding;
            this.positioning = positioning;
            this.intrinsicW = intrinsicW;
            this.intrinsicH = intrinsicH;
        }

        static StubLayoutNode fixed(int w, int h, Insets margins, Positioning positioning) {
            return new StubLayoutNode(Sizing.fixed(w), Sizing.fixed(h), margins, Insets.NONE, positioning, w, h);
        }

        static StubLayoutNode content(int intrinsicW, int intrinsicH, Insets margins, Positioning positioning) {
            return new StubLayoutNode(Sizing.content(), Sizing.content(), margins, Insets.NONE, positioning,
                    intrinsicW, intrinsicH);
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
        public LayoutEngine.Size measureIntrinsic(int availableWidth, int availableHeight) {
            return new LayoutEngine.Size(intrinsicW, intrinsicH);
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
            // Leaf stub
        }
    }

    private static final class StubFocusable implements FocusController.FocusableNode {
        private final String name;
        private final boolean allowKeyboardCycle;
        private boolean attached = true;
        private boolean active = true;
        private boolean greedy = false;

        StubFocusable(String name, boolean allowKeyboardCycle) {
            this.name = name;
            this.allowKeyboardCycle = allowKeyboardCycle;
        }

        String name() {
            return name;
        }

        void setAttached(boolean attached) {
            this.attached = attached;
        }

        void setActive(boolean active) {
            this.active = active;
        }

        void setGreedy(boolean greedy) {
            this.greedy = greedy;
        }

        @Override
        public boolean isAttachedToRoot() {
            return attached;
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public boolean canFocus(FocusSource source) {
            if (!active) {
                return false;
            }
            return allowKeyboardCycle || source != FocusSource.KEYBOARD_CYCLE;
        }

        @Override
        public boolean isGreedyInput() {
            return greedy;
        }
    }

    @Test
    void galleryTopAndBottomBarsPinLeftCenterRightWithoutOverlap() {
        int[] widths = {427, 854, 1920};
        for (int screenW : widths) {
            // Top bar: padding horizontal 20, height 30
            Rect topInner = new Rect(20, 5, screenW - 40, 30);
            StubLayoutNode topLeft = StubLayoutNode.content(120, 20, Insets.NONE, Positioning.relative(0, 50));
            StubLayoutNode topRight = StubLayoutNode.content(72, 20, Insets.right(0), Positioning.relative(100, 20));

            LayoutEngine.layoutHorizontalFlow(topInner, List.of(topLeft, topRight), 0,
                    HorizontalAlignment.LEFT, VerticalAlignment.CENTER);

            assertEquals(20, topLeft.bounds().x(), "topLeft pinned to left padding edge at w=" + screenW);
            assertEquals(screenW - 20, topRight.bounds().right(), "topRight pinned to right padding edge at w=" + screenW);
            assertTrue(topLeft.bounds().right() < topRight.bounds().x(), "top bar groups must not overlap");

            // Bottom bar: Back (0,50), Pagination (50,50), Open Folder (100,20)
            Rect bottomInner = new Rect(20, 440, screenW - 40, 30);
            StubLayoutNode backBtn = StubLayoutNode.fixed(90, 20, Insets.NONE, Positioning.relative(0, 50));
            StubLayoutNode pagination = StubLayoutNode.content(210, 20, Insets.NONE, Positioning.relative(50, 50));
            StubLayoutNode openFolderBtn = StubLayoutNode.fixed(90, 20, Insets.NONE, Positioning.relative(100, 20));

            LayoutEngine.layoutHorizontalFlow(bottomInner, List.of(backBtn, pagination, openFolderBtn), 0,
                    HorizontalAlignment.LEFT, VerticalAlignment.CENTER);

            assertEquals(20, backBtn.bounds().x());
            assertEquals(screenW - 20, openFolderBtn.bounds().right());
            int expectedCenter = screenW / 2;
            int actualCenter = pagination.bounds().x() + pagination.bounds().width() / 2;
            assertTrue(Math.abs(actualCenter - expectedCenter) <= 1,
                    "pagination bar must be centered horizontally at w=" + screenW);
            if (screenW >= 460) {
                assertTrue(backBtn.bounds().right() <= pagination.bounds().x());
                assertTrue(pagination.bounds().right() <= openFolderBtn.bounds().x());
            }
        }
    }

    @Test
    void galleryGridPreservesColumnAlignmentWithFillersAcross3And6And8Columns() {
        int[] columnCounts = {3, 6, 8};
        int screenWidth = 960;
        int spacing = 6;
        int halfSpacing = spacing / 2;
        int availableWidth = screenWidth - 20 - 10;

        for (int cols : columnCounts) {
            int cellWidth = Math.max(50, (availableWidth - (cols * spacing)) / cols);
            int cellHeight = Math.max(50, (int) (cellWidth * (9.0 / 16.0)));
            int tileHeight = cellHeight + 9 + 4;
            int itemCount = cols + 2; // 1 full row + partial 2nd row of 2 items
            int rows = (int) Math.ceil((double) itemCount / cols);

            StubLayoutNode[][] cells = new StubLayoutNode[rows][cols];
            for (int i = 0; i < itemCount; i++) {
                cells[i / cols][i % cols] = StubLayoutNode.fixed(cellWidth, tileHeight,
                        Insets.of(halfSpacing), Positioning.layout());
            }
            for (int i = itemCount; i < rows * cols; i++) {
                cells[i / cols][i % cols] = StubLayoutNode.fixed(cellWidth, cellHeight,
                        Insets.of(halfSpacing), Positioning.layout());
            }

            Rect gridInner = new Rect(3, 3, availableWidth, 1000);
            LayoutEngine.layoutGrid(gridInner, cells, rows, cols, HorizontalAlignment.CENTER, VerticalAlignment.TOP);

            // Partial row cells must line up directly under columns 0 and 1 of row 0
            assertEquals(cells[0][0].bounds().x(), cells[1][0].bounds().x(),
                    "col 0 must align across rows for cols=" + cols);
            assertEquals(cells[0][1].bounds().x(), cells[1][1].bounds().x(),
                    "col 1 must align across rows for cols=" + cols);

            // Row 1 must start directly below Row 0 including vertical margins
            assertEquals(cells[0][0].bounds().bottom() + spacing, cells[1][0].bounds().y(),
                    "row spacing must equal 2 * halfSpacing for cols=" + cols);
        }
    }

    @Test
    void galleryScrollIntoViewIntegratesGridLayoutWithScrollMathAndNavigation() {
        int cols = 3;
        int pageSize = GalleryDirectoryScanner.pageSizeForColumns(cols); // 24 items = 8 rows
        int rows = pageSize / cols;
        int cellWidth = 240;
        int tileHeight = 148;
        int halfSpacing = 3;

        StubLayoutNode[][] cells = new StubLayoutNode[rows][cols];
        for (int i = 0; i < pageSize; i++) {
            cells[i / cols][i % cols] = StubLayoutNode.fixed(cellWidth, tileHeight,
                    Insets.of(halfSpacing), Positioning.layout());
        }

        LayoutEngine.Size contentSize = LayoutEngine.measureGrid(cells, rows, cols, 800, 10000, Insets.of(3));
        Rect contentInner = new Rect(3, 3, 794, contentSize.height() - 6);
        LayoutEngine.layoutGrid(contentInner, cells, rows, cols, HorizontalAlignment.CENTER, VerticalAlignment.TOP);

        int viewportHeight = 320;
        int maxScroll = ScrollMath.computeMaxScroll(contentSize.height(), viewportHeight);
        assertTrue(maxScroll > 0, "8 rows of tiles must overflow a 320px viewport");

        // Jump to row 5 (index 15) -> must scroll down so row 5 bottom aligns with viewport bottom
        StubLayoutNode targetCell = cells[5][0];
        int itemTop = targetCell.bounds().y() - targetCell.margins().top();
        int itemBottom = itemTop + targetCell.bounds().height() + targetCell.margins().vertical();

        double offset = GalleryNavigation.computeTargetScrollOffset(itemTop, itemBottom, 0.0, viewportHeight, maxScroll);
        assertTrue(offset > 0.0 && offset <= maxScroll);
        assertEquals(itemBottom - viewportHeight, offset, 1e-6);

        // Progress round-trip preserves exact target offset
        double progress = ScrollMath.offsetToProgress(offset, maxScroll);
        assertEquals(offset, ScrollMath.progressToOffset(progress, maxScroll), 1e-6);

        // Jumping back up to row 0 aligns top to 0
        StubLayoutNode topCell = cells[0][0];
        int topItemTop = topCell.bounds().y() - topCell.margins().top();
        int topItemBottom = topItemTop + topCell.bounds().height() + topCell.margins().vertical();
        double backOffset = GalleryNavigation.computeTargetScrollOffset(
                topItemTop, topItemBottom, offset, viewportHeight, maxScroll);
        assertTrue(backOffset <= topItemTop);
    }

    @Test
    void galleryTabFocusExcludesImageTilesAndDisabledButtonsAndClearsDismountedFocus() {
        FocusController<StubFocusable> fc = new FocusController<>();

        StubFocusable upBtn = new StubFocusable("up", true);
        StubFocusable gridToggle = new StubFocusable("grid-toggle", true);
        StubFocusable folderBtn = new StubFocusable("folder-0", true);
        StubFocusable tile0 = new StubFocusable("tile-0", false);
        StubFocusable tile1 = new StubFocusable("tile-1", false);
        StubFocusable backBtn = new StubFocusable("back", true);
        StubFocusable prevBtn = new StubFocusable("prev", true);
        prevBtn.setActive(false);
        StubFocusable nextBtn = new StubFocusable("next", true);

        List<StubFocusable> all = List.of(upBtn, gridToggle, folderBtn, tile0, tile1, backBtn, prevBtn, nextBtn);

        // Forward Tab cycle must visit only active non-tile buttons in order and wrap around
        List<String> visited = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            StubFocusable focused = fc.cycleFocus(all, false);
            visited.add(focused.name());
        }
        assertEquals(List.of("up", "grid-toggle", "folder-0", "back", "next", "up"), visited);
        assertEquals(FocusSource.KEYBOARD_CYCLE, fc.lastFocusSource());

        // Clicking an image tile focuses via MOUSE_CLICK, never KEYBOARD_CYCLE
        fc.focus(tile0, FocusSource.MOUSE_CLICK);
        assertSame(tile0, fc.focused());
        assertEquals(FocusSource.MOUSE_CLICK, fc.lastFocusSource());

        // Detaching focused widget (e.g. clearChildren / page change) clears stale focus
        fc.focus(folderBtn, FocusSource.KEYBOARD_CYCLE);
        folderBtn.setAttached(false);
        assertTrue(fc.clearDismountedFocus());
        assertNull(fc.focused());
        assertNull(fc.lastFocusSource());

        // Greedy input check works only while attached
        StubFocusable textInput = new StubFocusable("search", true);
        textInput.setGreedy(true);
        fc.focus(textInput, FocusSource.MOUSE_CLICK);
        assertTrue(fc.isFocusedGreedy());
        textInput.setAttached(false);
        assertFalse(fc.isFocusedGreedy());
    }

    @Test
    void singleImageInspectorSwitchesBetweenSideBySideAndNarrowOverlayCleanly() {
        // Wide screen (854x480): side-by-side horizontal flow
        InspectorLayout wide = ScreenshotMetadataFormatter.computeLayout(854, 480, true);
        assertFalse(wide.overlayMode());

        int middleH = (int) Math.round(480 * 0.75);
        Rect middleInner = new Rect(
                ScreenshotMetadataFormatter.HORIZONTAL_MARGIN,
                40,
                854 - (ScreenshotMetadataFormatter.HORIZONTAL_MARGIN * 2),
                middleH);
        StubLayoutNode imagePane = StubLayoutNode.fixed(wide.leftPaneWidth(), middleH, Insets.NONE, Positioning.layout());
        StubLayoutNode inspectorCard = StubLayoutNode.fixed(wide.panelWidth(), middleH, Insets.NONE, Positioning.layout());

        LayoutEngine.layoutHorizontalFlow(middleInner, List.of(imagePane, inspectorCard),
                ScreenshotMetadataFormatter.PANEL_GAP, HorizontalAlignment.CENTER, VerticalAlignment.CENTER);

        assertEquals(wide.leftPaneWidth(), imagePane.bounds().width());
        assertEquals(wide.panelWidth(), inspectorCard.bounds().width());
        assertEquals(imagePane.bounds().right() + ScreenshotMetadataFormatter.PANEL_GAP, inspectorCard.bounds().x());
        assertTrue(inspectorCard.bounds().right() <= 854 - ScreenshotMetadataFormatter.HORIZONTAL_MARGIN + 1);

        // Narrow screen (320x240): overlay stack pinned right with 6px margin
        InspectorLayout narrow = ScreenshotMetadataFormatter.computeLayout(320, 240, true);
        assertTrue(narrow.overlayMode());

        Rect stackInner = new Rect(0, 30, 320, (int) Math.round(240 * 0.75));
        StubLayoutNode fullImagePane = new StubLayoutNode(
                Sizing.fill(100), Sizing.fill(100), Insets.NONE, Insets.NONE, Positioning.layout(), 0, 0);
        StubLayoutNode overlayCard = new StubLayoutNode(
                Sizing.fixed(narrow.panelWidth()), Sizing.fill(100),
                Insets.right(6), Insets.NONE, Positioning.relative(100, 50), narrow.panelWidth(), 0);

        LayoutEngine.layoutStack(stackInner, List.of(fullImagePane, overlayCard),
                HorizontalAlignment.LEFT, VerticalAlignment.TOP);

        assertEquals(0, fullImagePane.bounds().x());
        assertEquals(320, fullImagePane.bounds().width());
        assertEquals(320 - 6, overlayCard.bounds().right(), "overlay card pinned 6px from right edge");
        assertTrue(overlayCard.bounds().x() >= 0, "overlay card must stay within narrow viewport");
    }

    @Test
    void singleImageFooterPinsLeftAndRightButtonGroupsWithoutOverlap() {
        int[] widths = {427, 854, 1920};
        for (int screenW : widths) {
            int maxImgH = Math.max(1, (int) (480 * 0.65));
            int[] refFit = GalleryDirectoryScanner.fitWithinBounds(16, 9, Math.max(1, (int) (screenW * 0.80)), maxImgH);
            int controlWidth = ScreenshotMetadataFormatter.computeFooterWidth(screenW, refFit[0], 315);

            int footerX = (screenW - controlWidth) / 2;
            Rect footerInner = new Rect(footerX, 420, controlWidth, 30);
            // Left group: [Back 50][5][Copy 50][5][Delete 50][5][Info 45] = 210px
            StubLayoutNode leftGroup = StubLayoutNode.content(210, 20, Insets.NONE, Positioning.relative(0, 50));
            // Right group: [Prev 30][5][Next 30] = 65px
            StubLayoutNode rightGroup = StubLayoutNode.content(65, 20, Insets.NONE, Positioning.relative(100, 50));

            LayoutEngine.layoutStack(footerInner, List.of(leftGroup, rightGroup),
                    HorizontalAlignment.LEFT, VerticalAlignment.CENTER);

            assertEquals(footerX, leftGroup.bounds().x(), "left group pinned to footer left at w=" + screenW);
            assertEquals(footerX + controlWidth, rightGroup.bounds().right(),
                    "right group pinned to footer right at w=" + screenW);
            assertTrue(leftGroup.bounds().right() < rightGroup.bounds().x(),
                    "left and right footer groups must not overlap at w=" + screenW);
        }
    }

    @Test
    void clientMouseHandlersUseInputConstantsMouseButtonLeftNotHardcodedZero() throws IOException {
        Path uiDir = Path.of("src/client/java/com/milezerosoftware/mc/screenshotmanagerenhanced/client/gui/ui");
        assertTrue(Files.isDirectory(uiDir), "Expected UI directory at " + uiDir.toAbsolutePath());

        for (String fileName : List.of("UiButton.java", "ScrollContainer.java")) {
            String source = Files.readString(uiDir.resolve(fileName));
            assertTrue(source.contains("InputConstants.MOUSE_BUTTON_LEFT"),
                    fileName + " must use InputConstants.MOUSE_BUTTON_LEFT for GLFW/SDL3 compatibility");
            assertFalse(source.contains("button == 0"),
                    fileName + " must not hardcode button == 0 (breaks SDL3 on MC 26.3+)");
        }
    }
}
