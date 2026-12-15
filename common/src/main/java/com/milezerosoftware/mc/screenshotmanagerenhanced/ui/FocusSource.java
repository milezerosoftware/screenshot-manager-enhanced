package com.milezerosoftware.mc.screenshotmanagerenhanced.ui;

/**
 * Origin of a focus transition so widgets can allow mouse clicks while excluding keyboard Tab cycling.
 */
public enum FocusSource {
    KEYBOARD_CYCLE,
    MOUSE_CLICK,
    PROGRAMMATIC
}
