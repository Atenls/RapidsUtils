package com.atenls.rapidsutils.util;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VitalsLabelTest {
    @Test
    void manaUsesWholeNumbersForBothFonts() {
        var mana = new VitalsLabel(true);
        for (int width : new int[]{0, 63}) {
            assertEquals("48", mana.format(new BigDecimal("48.49"), width));
            assertEquals("49", mana.format(new BigDecimal("48.50"), width));
            assertEquals("1250", mana.format(new BigDecimal("1250.1"), width));
            assertEquals("0", mana.format(new BigDecimal("-0.1"), width));
            assertEquals("1E255", mana.format(new BigDecimal("1.23E255"), width));
            assertTrue(mana.pixelWidth() <= width);
        }
        assertEquals("48.5", new VitalsLabel().format(new BigDecimal("48.5"), 63));
    }

    @Test
    void reusesOnlyMatchingValuesAndWidths() {
        var label = new VitalsLabel();
        var value = new BigDecimal("-1.23E+255");
        String wide = label.format(value, 63);
        assertEquals("-1.23E255", wide);
        assertSame(wide, label.format(new BigDecimal("-1.23E+255"), 63));
        assertEquals("-1E255", label.format(value, 38));
        assertTrue(label.pixelWidth() <= 38);
        assertEquals(RoundingUtil.longFormat(value), label.format(value, 0));
        assertEquals("1.25K", label.format(BigDecimal.valueOf(1250), 38));
        assertEquals(27, label.pixelWidth());
    }
}
