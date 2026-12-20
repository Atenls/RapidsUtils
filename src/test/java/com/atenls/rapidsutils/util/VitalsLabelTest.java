package com.atenls.rapidsutils.util;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VitalsLabelTest {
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
