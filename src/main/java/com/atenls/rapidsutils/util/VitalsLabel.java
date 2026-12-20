package com.atenls.rapidsutils.util;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/** One last-value cache per bar. A zero width selects the smooth font. */
public final class VitalsLabel {
    private final boolean integerOnly;
    private BigDecimal previous;
    private int available;
    private String text;
    private int length;

    public VitalsLabel() {
        this(false);
    }

    public VitalsLabel(boolean integerOnly) {
        this.integerOnly = integerOnly;
    }

    public String format(BigDecimal value, int width) {
        if (value.equals(previous) && width == available) return text;
        previous = value;
        available = width;
        if (integerOnly) {
            text = value.setScale(0, RoundingMode.HALF_UP).toPlainString();
            // The smooth bar also needs a bounded label for extreme protocol values.
            if (width == 0 && text.length() > 10) text = scientific(value, 1);
        } else {
            text = RoundingUtil.longFormat(value);
        }
        // Protocol values can exceed the billion suffix by hundreds of digits.
        length = width == 0 ? 0 : pixelWidth(text);
        for (int precision = integerOnly ? 1 : 3; length > width && precision > 0; precision--) {
            text = scientific(value, precision);
            length = pixelWidth(text);
        }
        return text;
    }

    private static String scientific(BigDecimal value, int precision) {
        BigDecimal rounded = value.round(new MathContext(precision, RoundingMode.HALF_UP));
        int exponent = rounded.precision() - rounded.scale() - 1;
        return rounded.movePointLeft(exponent).stripTrailingZeros().toPlainString() + "E" + exponent;
    }

    public int pixelWidth() {
        return length;
    }

    private static int pixelWidth(String text) {
        int width = 1; // Adjacent glyphs share an outline pixel.
        for (int i = 0; i < text.length(); i++) {
            width += pixelAdvance(text.charAt(i));
        }
        return width;
    }

    public static int pixelAdvance(char c) {
        return switch (c) {
            case '.' -> 3;
            case 'K', 'B', 'E' -> 5;
            default -> 6;
        };
    }
}
