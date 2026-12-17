package com.milezerosoftware.mc.screenshotmanagerenhanced.ui;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure-Java focus controller tracking active focused node, focus origin ({@link FocusSource}),
 * Tab-cycle exclusion, stale/dismounted focus cleanup, and greedy-input passthrough.
 */
public final class FocusController<T extends FocusController.FocusableNode> {

    public interface FocusableNode {
        boolean isAttachedToRoot();

        boolean isActive();

        boolean canFocus(FocusSource source);

        default boolean isGreedyInput() {
            return false;
        }
    }

    private T focused;
    private FocusSource lastFocusSource;

    public T focused() {
        return focused;
    }

    public FocusSource lastFocusSource() {
        return lastFocusSource;
    }

    /**
     * Focuses {@code node} with {@code source}, or clears focus if {@code node == null}.
     * Ignores nodes that are detached, inactive, or reject the given {@link FocusSource}.
     */
    public void focus(T node, FocusSource source) {
        if (node == null) {
            clearFocus();
            return;
        }
        FocusSource effectiveSource = source != null ? source : FocusSource.PROGRAMMATIC;
        if (!node.isAttachedToRoot() || !node.isActive() || !node.canFocus(effectiveSource)) {
            return;
        }
        this.focused = node;
        this.lastFocusSource = effectiveSource;
    }

    public void clearFocus() {
        this.focused = null;
        this.lastFocusSource = null;
    }

    /**
     * Clears focus if the currently focused node is no longer attached to the active root
     * or is no longer active.
     *
     * @return {@code true} if stale focus was cleared, {@code false} otherwise.
     */
    public boolean clearDismountedFocus() {
        if (focused != null && (!focused.isAttachedToRoot() || !focused.isActive())) {
            clearFocus();
            return true;
        }
        return false;
    }

    /**
     * Cycles keyboard focus forward or backward through {@code orderedCandidates},
     * filtering to nodes that are attached, active, and accept {@link FocusSource#KEYBOARD_CYCLE}.
     */
    public T cycleFocus(List<T> orderedCandidates, boolean reverse) {
        clearDismountedFocus();

        if (orderedCandidates == null || orderedCandidates.isEmpty()) {
            clearFocus();
            return null;
        }

        List<T> eligible = new ArrayList<>();
        for (T candidate : orderedCandidates) {
            if (candidate != null
                    && candidate.isAttachedToRoot()
                    && candidate.isActive()
                    && candidate.canFocus(FocusSource.KEYBOARD_CYCLE)) {
                eligible.add(candidate);
            }
        }

        if (eligible.isEmpty()) {
            clearFocus();
            return null;
        }

        int currentIdx = -1;
        if (focused != null) {
            for (int i = 0; i < eligible.size(); i++) {
                if (eligible.get(i) == focused) {
                    currentIdx = i;
                    break;
                }
            }
        }

        int nextIdx;
        if (currentIdx < 0) {
            nextIdx = reverse ? eligible.size() - 1 : 0;
        } else if (reverse) {
            nextIdx = (currentIdx - 1 + eligible.size()) % eligible.size();
        } else {
            nextIdx = (currentIdx + 1) % eligible.size();
        }

        T next = eligible.get(nextIdx);
        focus(next, FocusSource.KEYBOARD_CYCLE);
        return next;
    }

    public boolean isFocusedGreedy() {
        return focused != null && focused.isAttachedToRoot() && focused.isGreedyInput();
    }
}
