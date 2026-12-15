package com.milezerosoftware.mc.screenshotmanagerenhanced.ui;

/**
 * Immutable axis-aligned integer rectangle used for layout bounds and scissor clipping.
 */
public record Rect(int x, int y, int width, int height) {

    public static final Rect EMPTY = new Rect(0, 0, 0, 0);

    public int right() {
        return x + width;
    }

    public int bottom() {
        return y + height;
    }

    public boolean isEmpty() {
        return width <= 0 || height <= 0;
    }

    public boolean contains(double px, double py) {
        return !isEmpty() && px >= x && px < right() && py >= y && py < bottom();
    }

    /**
     * Returns the clipped intersection of this rectangle with {@code other}.
     * Width and height are always non-negative.
     */
    public Rect intersect(Rect other) {
        if (other == null || this.isEmpty() || other.isEmpty()) {
            return EMPTY;
        }
        int ix1 = Math.max(this.x, other.x);
        int iy1 = Math.max(this.y, other.y);
        int ix2 = Math.min(this.right(), other.right());
        int iy2 = Math.min(this.bottom(), other.bottom());
        int iw = Math.max(0, ix2 - ix1);
        int ih = Math.max(0, iy2 - iy1);
        if (iw == 0 || ih == 0) {
            return new Rect(ix1, iy1, 0, 0);
        }
        return new Rect(ix1, iy1, iw, ih);
    }
}
