package com.milezerosoftware.mc.screenshotmanagerenhanced.ui;

import com.milezerosoftware.mc.screenshotmanagerenhanced.client.util.GalleryNavigation;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.ScrollMath.ThumbMetrics;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScrollMathTest {

    @Test
    void maxScrollAndOffsetClampingHandleEdgeCases() {
        assertEquals(300, ScrollMath.computeMaxScroll(600, 300));
        assertEquals(0, ScrollMath.computeMaxScroll(300, 300));
        assertEquals(0, ScrollMath.computeMaxScroll(100, 300));
        assertEquals(100, ScrollMath.computeMaxScroll(100, -50));

        assertEquals(0.0, ScrollMath.clampOffset(-25.0, 300));
        assertEquals(120.5, ScrollMath.clampOffset(120.5, 300));
        assertEquals(300.0, ScrollMath.clampOffset(999.0, 300));
        assertEquals(0.0, ScrollMath.clampOffset(50.0, 0));
        assertEquals(0.0, ScrollMath.clampOffset(Double.NaN, 300));
        assertEquals(0.0, ScrollMath.clampOffset(Double.POSITIVE_INFINITY, 300));
    }

    @Test
    void progressAndOffsetConvertRoundTripAndClampCleanly() {
        int maxScroll = 400;
        assertEquals(0.0, ScrollMath.progressToOffset(-0.5, maxScroll));
        assertEquals(100.0, ScrollMath.progressToOffset(0.25, maxScroll));
        assertEquals(400.0, ScrollMath.progressToOffset(1.5, maxScroll));
        assertEquals(0.0, ScrollMath.progressToOffset(Double.NaN, maxScroll));
        assertEquals(0.0, ScrollMath.progressToOffset(0.5, 0));

        assertEquals(0.25, ScrollMath.offsetToProgress(100.0, maxScroll), 1e-9);
        assertEquals(1.0, ScrollMath.offsetToProgress(600.0, maxScroll), 1e-9);
        assertEquals(0.0, ScrollMath.offsetToProgress(-10.0, maxScroll), 1e-9);
        assertEquals(0.0, ScrollMath.offsetToProgress(100.0, 0), 1e-9);

        // Integration with GalleryNavigation.computeTargetScrollOffset
        double target = GalleryNavigation.computeTargetScrollOffset(350, 450, 50.0, 300, maxScroll);
        assertEquals(150.0, target, 1e-9);
        double progress = ScrollMath.offsetToProgress(target, maxScroll);
        assertEquals(target, ScrollMath.progressToOffset(progress, maxScroll), 1e-9);
    }

    @Test
    void wheelDeltaScrollsUpForPositiveAndDownForNegativeAndClamps() {
        // Negative wheelY scrolls down (increases offset)
        assertEquals(18.0, ScrollMath.applyWheelDelta(0.0, -1.0, 18.0, 200), 1e-9);
        // Positive wheelY scrolls up (decreases offset)
        assertEquals(82.0, ScrollMath.applyWheelDelta(100.0, 1.0, 18.0, 200), 1e-9);
        // Clamps at top and bottom
        assertEquals(0.0, ScrollMath.applyWheelDelta(10.0, 5.0, 18.0, 200), 1e-9);
        assertEquals(200.0, ScrollMath.applyWheelDelta(190.0, -5.0, 18.0, 200), 1e-9);
        // Degenerate inputs leave offset clamped/unchanged
        assertEquals(50.0, ScrollMath.applyWheelDelta(50.0, Double.NaN, 18.0, 200), 1e-9);
        assertEquals(50.0, ScrollMath.applyWheelDelta(50.0, -1.0, 0.0, 200), 1e-9);
        assertEquals(0.0, ScrollMath.applyWheelDelta(50.0, -1.0, 18.0, 0), 1e-9);
    }

    @Test
    void thumbMetricsRespectProportionMinimumHeightAndScrollProgress() {
        Rect viewport = new Rect(10, 20, 200, 100);

        // Non-scrollable: thumb fills track
        ThumbMetrics full = ScrollMath.computeThumb(viewport, 80, 0);
        assertEquals(204, full.trackX());
        assertEquals(20, full.trackY());
        assertEquals(ScrollMath.SCROLLBAR_WIDTH, full.trackWidth());
        assertEquals(100, full.trackHeight());
        assertEquals(20, full.thumbY());
        assertEquals(100, full.thumbHeight());

        // 2x content height -> 50% thumb height (50px), travel = 50px
        ThumbMetrics top = ScrollMath.computeThumb(viewport, 200, 0);
        assertEquals(50, top.thumbHeight());
        assertEquals(20, top.thumbY());

        ThumbMetrics mid = ScrollMath.computeThumb(viewport, 200, 50);
        assertEquals(50, mid.thumbHeight());
        assertEquals(45, mid.thumbY());

        ThumbMetrics bottom = ScrollMath.computeThumb(viewport, 200, 100);
        assertEquals(50, bottom.thumbHeight());
        assertEquals(70, bottom.thumbY());

        // Huge content clamps to MIN_THUMB_HEIGHT (20px)
        ThumbMetrics huge = ScrollMath.computeThumb(viewport, 50_000, 25_000);
        assertEquals(ScrollMath.MIN_THUMB_HEIGHT, huge.thumbHeight());
        assertTrue(huge.thumbY() >= viewport.y());
        assertTrue(huge.thumbY() + huge.thumbHeight() <= viewport.bottom());

        // Very short viewport (< MIN_THUMB_HEIGHT) clamps thumb to viewport height
        Rect tinyViewport = new Rect(0, 0, 100, 12);
        ThumbMetrics tiny = ScrollMath.computeThumb(tinyViewport, 500, 200);
        assertEquals(12, tiny.thumbHeight());
    }

    @Test
    void dragDeltaMapsTrackTravelToFullScrollRange() {
        // trackHeight=100, thumbHeight=20 -> travel=80, maxScroll=400 -> 1px drag = 5px scroll
        assertEquals(50.0, ScrollMath.dragDeltaToOffset(0.0, 10.0, 100, 20, 400), 1e-9);
        assertEquals(400.0, ScrollMath.dragDeltaToOffset(0.0, 80.0, 100, 20, 400), 1e-9);
        assertEquals(400.0, ScrollMath.dragDeltaToOffset(300.0, 50.0, 100, 20, 400), 1e-9);
        assertEquals(0.0, ScrollMath.dragDeltaToOffset(100.0, -50.0, 100, 20, 400), 1e-9);

        // Zero travel or NaN leaves clamped startOffset unchanged
        assertEquals(100.0, ScrollMath.dragDeltaToOffset(100.0, 10.0, 20, 20, 400), 1e-9);
        assertEquals(100.0, ScrollMath.dragDeltaToOffset(100.0, Double.NaN, 100, 20, 400), 1e-9);
        assertEquals(0.0, ScrollMath.dragDeltaToOffset(100.0, 10.0, 100, 20, 0), 1e-9);
    }
}
