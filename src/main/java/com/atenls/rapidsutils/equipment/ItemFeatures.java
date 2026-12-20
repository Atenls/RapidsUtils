package com.atenls.rapidsutils.equipment;

import com.atenls.rapidsutils.text.MinecraftColorParser;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/** Parsed once per immutable item component, together with the slot tint. */
public record ItemFeatures(int level, String grade, OptionalInt gradeColor, OptionalInt highlight,
                           int enhancement, int upgrades, int rerolls, int conversions,
                           int durability, int maximum, boolean marketBlocked, List<String> restrictions) {
    private static final List<String> FACTORY_FLAGS = List.of("no-enhance", "no-levelup", "no-attrup",
            "no-reforge", "no-dissociate", "no-element-convert");
    static final ItemFeatures EMPTY = read(new JsonObject());

    static ItemFeatures read(JsonObject tags) {
        List<String> restrictions = new ArrayList<>();
        // DPEquipmentFactory checks containsKey, including flags with a literal false value.
        for (String key : FACTORY_FLAGS) {
            if (tags.has(key)) restrictions.add(key);
        }
        boolean market = tags.keySet().stream().anyMatch(key -> key.equalsIgnoreCase("antimarket")
                || key.equals("禁止交易") || key.equals("灵魂牵引") || key.equals("秘钥"));
        String rawGrade = tag(tags, "grade-name");
        StringBuilder grade = new StringBuilder();
        if (!rawGrade.startsWith("%")) {
            MinecraftColorParser.parse(rawGrade, 0, 32).forEach(part -> grade.append(part.text()));
        }
        OptionalInt gradeColor = color(tags, "grade-color");
        return new ItemFeatures(number(tags, "attr-level", -1), grade.toString().strip(),
                gradeColor.isPresent() ? gradeColor : MinecraftColorParser.firstColor(rawGrade),
                color(tags, "quality-highlight"), number(tags, "enhance-level", 0),
                number(tags, "level-up-count", 0), number(tags, "reroll-count", 0),
                number(tags, "element-convert-count", 0), number(tags, "durability", -1),
                number(tags, "max-durability", -1), market, List.copyOf(restrictions));
    }

    static String tag(JsonObject tags, String key) {
        var value = tags.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString().strip() : "";
    }

    private static OptionalInt color(JsonObject tags, String key) {
        String value = tag(tags, key);
        return MinecraftColorParser.firstColor(value.startsWith("#") ? "&" + value : value);
    }

    private static int number(JsonObject tags, String key, int fallback) {
        String value = tag(tags, key);
        if (value.isEmpty() || value.length() > 16) return fallback;
        try {
            if (value.indexOf('E') >= 0 || value.indexOf('e') >= 0) return fallback;
            int result = new java.math.BigDecimal(value).intValueExact();
            return result >= 0 ? result : fallback;
        } catch (ArithmeticException | NumberFormatException ignored) {
            return fallback;
        }
    }

    public boolean hasDurability() {
        return maximum > 0 && durability >= 0;
    }

    public float fraction() {
        return hasDurability() ? Math.min(1F, (float) durability / maximum) : 0;
    }

    public int durabilityColor() {
        return fraction() <= 0.2F ? 0xFF665F : fraction() <= 0.5F ? 0xFFC758 : 0x70E3A6;
    }

    public int enhancementColor() {
        if (enhancement >= 20) return 0xFF8B84;
        if (enhancement >= 15) return 0xFFC95E;
        if (enhancement >= 10) return 0xE4A7FF;
        if (enhancement >= 5) return 0x82DCFF;
        return 0xCEFACB;
    }

    public boolean hasCounts() {
        return upgrades > 0 || rerolls > 0 || conversions > 0;
    }

    public boolean hasProgress(boolean showCounts) {
        return level >= 0 || !grade.isEmpty() || enhancement > 0 || hasDurability()
                || (showCounts && hasCounts());
    }
}
