package com.milezerosoftware.mc.screenshotmanagerenhanced.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SizingAndInsetsTest {

    @Test
    void sizingFactoriesAndClampingWorkAsExpected() {
        Sizing fixed = Sizing.fixed(42);
        assertTrue(fixed.isFixed());
        assertFalse(fixed.isFill());
        assertFalse(fixed.isContent());
        assertEquals(42, fixed.value());
        assertEquals(0, Sizing.fixed(-15).value());

        Sizing fillDefault = Sizing.fill();
        assertTrue(fillDefault.isFill());
        assertEquals(100, fillDefault.value());
        assertEquals(0, Sizing.fill(-10).value());
        assertEquals(100, Sizing.fill(150).value());
        assertEquals(75, Sizing.fill(75).value());

        Sizing content = Sizing.content();
        assertTrue(content.isContent());
        assertEquals(0, content.value());
        assertEquals(4, Sizing.content(4).value());
        assertEquals(0, Sizing.content(-3).value());

        assertThrows(NullPointerException.class, () -> new Sizing(null, 10));
    }

    @Test
    void insetsFactoriesModifiersAndSpansComputeCorrectly() {
        assertEquals(new Insets(0, 0, 0, 0), Insets.NONE);
        assertEquals(0, Insets.NONE.horizontal());
        assertEquals(0, Insets.NONE.vertical());

        Insets all = Insets.of(5);
        assertEquals(new Insets(5, 5, 5, 5), all);
        assertEquals(10, all.horizontal());
        assertEquals(10, all.vertical());

        Insets vh = Insets.of(4, 12);
        assertEquals(new Insets(4, 4, 12, 12), vh);
        assertEquals(24, vh.horizontal());
        assertEquals(8, vh.vertical());

        assertEquals(new Insets(1, 2, 3, 4), Insets.of(1, 2, 3, 4));
        assertEquals(new Insets(5, 0, 0, 0), Insets.top(5));
        assertEquals(new Insets(0, 6, 0, 0), Insets.bottom(6));
        assertEquals(new Insets(0, 0, 7, 0), Insets.left(7));
        assertEquals(new Insets(0, 0, 0, 8), Insets.right(8));
        assertEquals(new Insets(0, 0, 20, 20), Insets.horizontal(20));
        assertEquals(new Insets(4, 4, 0, 0), Insets.vertical(4));

        Insets modified = Insets.top(5).withBottom(6).withLeft(7).withRight(8);
        assertEquals(new Insets(5, 6, 7, 8), modified);
        assertEquals(15, modified.horizontal());
        assertEquals(11, modified.vertical());
        assertEquals(new Insets(9, 6, 7, 8), modified.withTop(9));
    }

    @Test
    void positioningFactoriesExposeExpectedTypesAndCoordinates() {
        Positioning layout = Positioning.layout();
        assertTrue(layout.isLayout());
        assertFalse(layout.isRelative());
        assertFalse(layout.isAbsolute());
        assertEquals(0, layout.x());
        assertEquals(0, layout.y());

        Positioning rel = Positioning.relative(100, 50);
        assertTrue(rel.isRelative());
        assertFalse(rel.isLayout());
        assertEquals(100, rel.x());
        assertEquals(50, rel.y());

        Positioning abs = Positioning.absolute(12, 34);
        assertTrue(abs.isAbsolute());
        assertEquals(12, abs.x());
        assertEquals(34, abs.y());

        assertThrows(NullPointerException.class, () -> new Positioning(null, 0, 0));
    }

    @Test
    void rectContainsAndIntersectHandleOverlappingDisjointAndEmptyCases() {
        Rect a = new Rect(10, 20, 100, 50);
        assertEquals(110, a.right());
        assertEquals(70, a.bottom());
        assertFalse(a.isEmpty());

        // Inclusive top-left, exclusive bottom-right
        assertTrue(a.contains(10, 20));
        assertTrue(a.contains(109.99, 69.99));
        assertFalse(a.contains(9.99, 20));
        assertFalse(a.contains(10, 19.99));
        assertFalse(a.contains(110, 20));
        assertFalse(a.contains(10, 70));

        // Partial overlap
        Rect b = new Rect(60, 40, 80, 60);
        assertEquals(new Rect(60, 40, 50, 30), a.intersect(b));
        assertEquals(new Rect(60, 40, 50, 30), b.intersect(a));

        // Contained rect
        Rect inner = new Rect(20, 30, 10, 10);
        assertEquals(inner, a.intersect(inner));

        // Disjoint rects produce empty intersection with non-negative dimensions
        Rect disjoint = new Rect(200, 200, 30, 30);
        Rect interDisjoint = a.intersect(disjoint);
        assertTrue(interDisjoint.isEmpty());
        assertEquals(0, interDisjoint.width());
        assertEquals(0, interDisjoint.height());

        // Touching edge produces empty intersection
        Rect touching = new Rect(110, 20, 40, 50);
        assertTrue(a.intersect(touching).isEmpty());

        // Empty / null rect
        Rect empty = new Rect(10, 20, 0, 50);
        assertTrue(empty.isEmpty());
        assertFalse(empty.contains(10, 25));
        assertTrue(a.intersect(empty).isEmpty());
        assertTrue(a.intersect(null).isEmpty());
    }
}
