package com.atenls.rapidsutils.equipment;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ComparisonLayoutTest {
    @Test
    void keepsVanillaAnchorAndUsesEitherSide() {
        var right = ComparisonLayout.place(1000, 600, 200, 100, 150, 200, 200, 250);
        assertEquals(200, right.x());
        assertEquals(0, right.primaryX());
        assertEquals(162, right.comparisonX());
        assertEquals(1F, right.scale());
        var left = ComparisonLayout.place(1000, 600, 800, 100, 150, 200, 200, 250);
        assertEquals(800, left.x() + left.primaryX());
        assertEquals(212, left.primaryX());
        assertEquals(0, left.comparisonX());
    }

    @Test
    void clipsHeightWithoutShrinkingAndKeepsPanelsSeparate() {
        for (int width : new int[]{640, 960}) {
            var layout = ComparisonLayout.place(width, 240, width - 20, 220, 230, 350, 330, 400);
            assertTrue(layout.x() >= 12);
            assertTrue(layout.y() >= 12);
            assertEquals(1F, layout.scale());
            assertEquals(216, layout.primaryView());
            assertTrue(layout.y() + layout.primaryView() <= 228);
            assertTrue(layout.comparisonX() >= layout.primaryX() + 230 + ComparisonLayout.GAP
                    || layout.primaryX() >= layout.comparisonX() + 330 + ComparisonLayout.GAP);
        }
    }

    @Test
    void stacksOnNarrowWindowsAndOnlyScalesAnIndividuallyOversizedPrimary() {
        for (int width : new int[]{240, 320, 400}) {
            int usable = ComparisonLayout.availableWidth(width);
            var stack = ComparisonLayout.place(width, 240, width - 5, 220, 230, 350, Math.min(330, usable), 400);
            assertTrue(stack.primaryView() * stack.scale() + 12 <= stack.comparisonY());
            assertTrue(stack.y() + stack.comparisonY() + stack.comparisonView() <= 228);
            assertTrue(stack.x() + 230 * stack.scale() <= width - 12);
            assertTrue(stack.x() + Math.min(330, usable) <= width - 12);
            assertEquals(Math.min(1F, usable / 230F), stack.scale());
        }
        var shortMain = ComparisonLayout.place(320, 240, 12, 12, 180, 40, 190, 400);
        assertEquals(40, shortMain.primaryView());
        assertEquals(156, shortMain.comparisonView());
        var shortSide = ComparisonLayout.place(320, 240, 12, 12, 180, 400, 190, 40);
        assertEquals(156, shortSide.primaryView());
        assertEquals(40, shortSide.comparisonView());
    }

    @Test
    void keepsShortPanelsAtNativeHeightAndBoundsVerySmallWindows() {
        var shortPanels = ComparisonLayout.place(1000, 600, 200, 550, 150, 100, 200, 150);
        assertEquals(150, shortPanels.comparisonView());
        assertEquals(438, shortPanels.y());
        var tiny = ComparisonLayout.place(100, 20, 5, 5, 150, 200, 200, 250);
        assertTrue(tiny.scale() * 150 <= 76);
        assertEquals(1, tiny.comparisonView());
    }
}
