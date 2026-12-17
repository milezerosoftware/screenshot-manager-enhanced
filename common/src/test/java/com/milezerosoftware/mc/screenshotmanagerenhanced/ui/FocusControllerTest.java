package com.milezerosoftware.mc.screenshotmanagerenhanced.ui;

import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.FocusController.FocusableNode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FocusControllerTest {

    private static class StubFocusable implements FocusableNode {
        boolean attached = true;
        boolean active = true;
        boolean allowTab = true;
        boolean allowMouse = true;
        boolean greedy = false;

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
            if (source == FocusSource.KEYBOARD_CYCLE) {
                return allowTab;
            }
            if (source == FocusSource.MOUSE_CLICK) {
                return allowMouse;
            }
            return true;
        }

        @Override
        public boolean isGreedyInput() {
            return greedy;
        }
    }

    @Test
    void focusTracksOriginAndRejectsIneligibleTargets() {
        FocusController<StubFocusable> controller = new FocusController<>();
        assertNull(controller.focused());
        assertNull(controller.lastFocusSource());
        assertFalse(controller.isFocusedGreedy());

        StubFocusable button = new StubFocusable();
        StubFocusable tile = new StubFocusable();
        tile.allowTab = false;

        // Mouse click focuses button with MOUSE_CLICK
        controller.focus(button, FocusSource.MOUSE_CLICK);
        assertSame(button, controller.focused());
        assertEquals(FocusSource.MOUSE_CLICK, controller.lastFocusSource());

        // Tile allows mouse click, rejects KEYBOARD_CYCLE
        controller.focus(tile, FocusSource.MOUSE_CLICK);
        assertSame(tile, controller.focused());
        assertEquals(FocusSource.MOUSE_CLICK, controller.lastFocusSource());

        controller.focus(button, FocusSource.KEYBOARD_CYCLE);
        assertSame(button, controller.focused());
        controller.focus(tile, FocusSource.KEYBOARD_CYCLE); // Rejected, retains previous focus
        assertSame(button, controller.focused());

        // Detached or inactive node is rejected
        StubFocusable detached = new StubFocusable();
        detached.attached = false;
        controller.focus(detached, FocusSource.MOUSE_CLICK);
        assertSame(button, controller.focused());

        StubFocusable disabled = new StubFocusable();
        disabled.active = false;
        controller.focus(disabled, FocusSource.PROGRAMMATIC);
        assertSame(button, controller.focused());

        // Null clears focus & source
        controller.focus(null, null);
        assertNull(controller.focused());
        assertNull(controller.lastFocusSource());
    }

    @Test
    void cycleFocusExcludesTilesDisabledAndDetachedNodesAndWrapsBothDirections() {
        FocusController<StubFocusable> controller = new FocusController<>();

        StubFocusable upBtn = new StubFocusable();
        StubFocusable disabledBtn = new StubFocusable();
        disabledBtn.active = false;
        StubFocusable imageTile = new StubFocusable();
        imageTile.allowTab = false;
        StubFocusable detachedBtn = new StubFocusable();
        detachedBtn.attached = false;
        StubFocusable folderBtn = new StubFocusable();
        StubFocusable backBtn = new StubFocusable();

        List<StubFocusable> all = List.of(upBtn, disabledBtn, imageTile, detachedBtn, folderBtn, backBtn);

        // Forward Tab cycles: upBtn -> folderBtn -> backBtn -> upBtn
        assertSame(upBtn, controller.cycleFocus(all, false));
        assertEquals(FocusSource.KEYBOARD_CYCLE, controller.lastFocusSource());
        assertSame(folderBtn, controller.cycleFocus(all, false));
        assertSame(backBtn, controller.cycleFocus(all, false));
        assertSame(upBtn, controller.cycleFocus(all, false));

        // Reverse Shift+Tab wraps backward: upBtn -> backBtn -> folderBtn
        assertSame(backBtn, controller.cycleFocus(all, true));
        assertSame(folderBtn, controller.cycleFocus(all, true));

        // Starting reverse cycle from unfocused selects last eligible node
        controller.clearFocus();
        assertSame(backBtn, controller.cycleFocus(all, true));

        // If no candidates are eligible, focus is cleared and null is returned
        assertNull(controller.cycleFocus(List.of(disabledBtn, imageTile, detachedBtn), false));
        assertNull(controller.focused());
    }

    @Test
    void clearDismountedFocusClearsWhenDetachedOrDeactivated() {
        FocusController<StubFocusable> controller = new FocusController<>();
        StubFocusable btn = new StubFocusable();

        assertFalse(controller.clearDismountedFocus());

        controller.focus(btn, FocusSource.KEYBOARD_CYCLE);
        assertFalse(controller.clearDismountedFocus());
        assertSame(btn, controller.focused());

        // Simulate clearChildren() detaching the button
        btn.attached = false;
        assertTrue(controller.clearDismountedFocus());
        assertNull(controller.focused());
        assertNull(controller.lastFocusSource());

        // Re-attach, focus, then disable -> clearDismountedFocus clears it
        btn.attached = true;
        controller.focus(btn, FocusSource.KEYBOARD_CYCLE);
        btn.active = false;
        assertTrue(controller.clearDismountedFocus());
        assertNull(controller.focused());
    }

    @Test
    void isFocusedGreedyReflectsAttachmentAndGreedyFlag() {
        FocusController<StubFocusable> controller = new FocusController<>();
        StubFocusable searchField = new StubFocusable();
        searchField.greedy = true;

        controller.focus(searchField, FocusSource.MOUSE_CLICK);
        assertTrue(controller.isFocusedGreedy());

        searchField.attached = false;
        assertFalse(controller.isFocusedGreedy());

        searchField.attached = true;
        controller.clearFocus();
        assertFalse(controller.isFocusedGreedy());
    }
}
