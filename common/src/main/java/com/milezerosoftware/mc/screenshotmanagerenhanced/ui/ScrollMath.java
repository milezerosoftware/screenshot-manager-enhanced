package com.milezerosoftware.mc.screenshotmanagerenhanced.ui;

import java.util.Objects;

/**
 * Pure-Java vertical scroll offset clamping, wheel/drag mapping, and scrollbar thumb geometry.
 */
public final class ScrollMath {

    public static final int SCROLLBAR_WIDTH = 6;
    public static final int MIN_THUMB_HEIGHT = 20;
    public static final double DEFAULT_SCROLL_STEP = 18.0;

    public record ThumbMetrics(
            int trackX,
            int trackY,
            int trackWidth,
            int trackHeight,
            int thumbY,
            int thumbHeight) {

        public Rect trackRect() {
            return new Rect(trackX, trackY, trackWidth, trackHeight);
        }

        public Rect thumbRect() {
            return new Rect(trackX, thumbY, trackWidth, thumbHeight);
        }
    }

    private ScrollMath() {
    }

    public static int computeMaxScroll(int contentHeight, int viewportHeight) {
        return Math.max(0, contentHeight - Math.max(0, viewportHeight));
    }

    public static double clampOffset(double offset, int maxScroll) {
        if (maxScroll <= 0 || !Double.isFinite(offset)) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(maxScroll, offset));
    }

    public static double progressToOffset(double progress, int maxScroll) {
        if (maxScroll <= 0 || !Double.isFinite(progress)) {
            return 0.0;
        }
        double clamped = Math.max(0.0, Math.min(1.0, progress));
        return clamped * maxScroll;
    }

    public static double offsetToProgress(double offset, int maxScroll) {
        if (maxScroll <= 0 || !Double.isFinite(offset)) {
            return 0.0;
        }
        return clampOffset(offset, maxScroll) / maxScroll;
    }

    /**
     * Applies a vertical mouse wheel delta to {@code currentOffset}.
     * Positive {@code wheelY} scrolls up (decreases offset); negative {@code wheelY} scrolls down (increases offset).
     */
    public static double applyWheelDelta(double currentOffset, double wheelY, double stepPixels, int maxScroll) {
        if (maxScroll <= 0) {
            return 0.0;
        }
        double safeCurrent = clampOffset(currentOffset, maxScroll);
        if (!Double.isFinite(wheelY) || !Double.isFinite(stepPixels) || stepPixels <= 0.0) {
            return safeCurrent;
        }
        return clampOffset(safeCurrent - (wheelY * stepPixels), maxScroll);
    }

    public static ThumbMetrics computeThumb(Rect viewport, int contentHeight, double scrollOffset) {
        Objects.requireNonNull(viewport, "viewport");
        int safeW = Math.max(0, viewport.width());
        int safeH = Math.max(0, viewport.height());
        int trackWidth = Math.min(SCROLLBAR_WIDTH, safeW);
        int trackX = viewport.x() + safeW - trackWidth;
        int trackY = viewport.y();
        int maxScroll = computeMaxScroll(contentHeight, safeH);

        if (safeH <= 0 || maxScroll <= 0) {
            return new ThumbMetrics(trackX, trackY, trackWidth, safeH, trackY, safeH);
        }

        double visibleRatio = (double) safeH / Math.max(1, contentHeight);
        int minThumb = Math.min(MIN_THUMB_HEIGHT, safeH);
        int thumbHeight = Math.max(minThumb, Math.min(safeH, (int) Math.round(safeH * visibleRatio)));
        int travel = Math.max(0, safeH - thumbHeight);
        double progress = offsetToProgress(scrollOffset, maxScroll);
        int thumbY = trackY + (int) Math.round(travel * progress);

        return new ThumbMetrics(trackX, trackY, trackWidth, safeH, thumbY, thumbHeight);
    }

    public static double dragDeltaToOffset(
            double startOffset,
            double deltaY,
            int trackHeight,
            int thumbHeight,
            int maxScroll) {
        if (maxScroll <= 0) {
            return 0.0;
        }
        double safeStart = clampOffset(startOffset, maxScroll);
        int travel = trackHeight - thumbHeight;
        if (travel <= 0 || !Double.isFinite(deltaY)) {
            return safeStart;
        }
        double offsetDelta = (deltaY / travel) * maxScroll;
        return clampOffset(safeStart + offsetDelta, maxScroll);
    }
}
