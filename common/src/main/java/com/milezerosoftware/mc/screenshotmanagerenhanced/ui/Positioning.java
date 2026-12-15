package com.milezerosoftware.mc.screenshotmanagerenhanced.ui;

import java.util.Objects;

/**
 * Positioning mode for a UI node within its parent container.
 */
public record Positioning(Type type, int x, int y) {

    public enum Type {
        LAYOUT,
        RELATIVE,
        ABSOLUTE
    }

    private static final Positioning LAYOUT_INSTANCE = new Positioning(Type.LAYOUT, 0, 0);

    public Positioning {
        Objects.requireNonNull(type, "type");
    }

    public static Positioning layout() {
        return LAYOUT_INSTANCE;
    }

    public static Positioning relative(int xPercent, int yPercent) {
        return new Positioning(Type.RELATIVE, xPercent, yPercent);
    }

    public static Positioning absolute(int x, int y) {
        return new Positioning(Type.ABSOLUTE, x, y);
    }

    public boolean isLayout() {
        return type == Type.LAYOUT;
    }

    public boolean isRelative() {
        return type == Type.RELATIVE;
    }

    public boolean isAbsolute() {
        return type == Type.ABSOLUTE;
    }
}
