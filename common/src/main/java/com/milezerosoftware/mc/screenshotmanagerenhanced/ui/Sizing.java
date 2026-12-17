package com.milezerosoftware.mc.screenshotmanagerenhanced.ui;

import java.util.Objects;

/**
 * Immutable axis sizing specification (fixed pixels, percentage fill, or content-wrapped).
 */
public record Sizing(Method method, int value) {

    public enum Method {
        FIXED,
        FILL,
        CONTENT
    }

    public Sizing {
        Objects.requireNonNull(method, "method");
        if (method == Method.FILL) {
            value = Math.max(0, Math.min(100, value));
        } else {
            value = Math.max(0, value);
        }
    }

    public static Sizing fixed(int pixels) {
        return new Sizing(Method.FIXED, Math.max(0, pixels));
    }

    public static Sizing fill(int percent) {
        return new Sizing(Method.FILL, Math.max(0, Math.min(100, percent)));
    }

    public static Sizing fill() {
        return fill(100);
    }

    public static Sizing content() {
        return content(0);
    }

    public static Sizing content(int padding) {
        return new Sizing(Method.CONTENT, Math.max(0, padding));
    }

    public boolean isFixed() {
        return method == Method.FIXED;
    }

    public boolean isFill() {
        return method == Method.FILL;
    }

    public boolean isContent() {
        return method == Method.CONTENT;
    }
}
