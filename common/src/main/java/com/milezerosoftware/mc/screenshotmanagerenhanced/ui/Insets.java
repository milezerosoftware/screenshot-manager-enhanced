package com.milezerosoftware.mc.screenshotmanagerenhanced.ui;

/**
 * Immutable rectangular spacing for component margins and container padding.
 */
public record Insets(int top, int bottom, int left, int right) {

    public static final Insets NONE = new Insets(0, 0, 0, 0);

    public static Insets of(int all) {
        return new Insets(all, all, all, all);
    }

    public static Insets of(int vertical, int horizontal) {
        return new Insets(vertical, vertical, horizontal, horizontal);
    }

    public static Insets of(int top, int bottom, int left, int right) {
        return new Insets(top, bottom, left, right);
    }

    public static Insets top(int px) {
        return new Insets(px, 0, 0, 0);
    }

    public static Insets bottom(int px) {
        return new Insets(0, px, 0, 0);
    }

    public static Insets left(int px) {
        return new Insets(0, 0, px, 0);
    }

    public static Insets right(int px) {
        return new Insets(0, 0, 0, px);
    }

    public static Insets horizontal(int px) {
        return new Insets(0, 0, px, px);
    }

    public static Insets vertical(int px) {
        return new Insets(px, px, 0, 0);
    }

    public Insets withTop(int px) {
        return new Insets(px, bottom, left, right);
    }

    public Insets withBottom(int px) {
        return new Insets(top, px, left, right);
    }

    public Insets withLeft(int px) {
        return new Insets(top, bottom, px, right);
    }

    public Insets withRight(int px) {
        return new Insets(top, bottom, left, px);
    }

    public int horizontal() {
        return left + right;
    }

    public int vertical() {
        return top + bottom;
    }
}
