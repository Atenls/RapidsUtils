package com.atenls.rapidsutils.equipment;

import com.atenls.rapidsutils.text.MinecraftColorParser;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;

/** DPIM tags are the eligibility boundary; item names are only a color fallback. */
public final class SlotTintColors {
    private static final Resolution INELIGIBLE = new Resolution(false, OptionalInt.empty(), "", false, "", false, ItemFeatures.EMPTY);
    private final Map<String, Integer> colors;

    private SlotTintColors(Map<String, Integer> colors) {
        this.colors = Map.copyOf(colors);
    }

    public static SlotTintColors empty() {
        return new SlotTintColors(Map.of());
    }

    /** Overlay #RRGGBB colors by quality name; omitted qualities retain bundled colors. */
    public SlotTintColors withOverrides(Reader reader) {
        Map<String, Integer> merged = new LinkedHashMap<>(colors);
        JsonParser.parseReader(reader).getAsJsonObject().entrySet().forEach(entry -> {
            String value = entry.getValue().getAsString();
            if (!value.matches("#[0-9a-fA-F]{6}")) {
                throw new IllegalArgumentException("Expected #RRGGBB for quality " + entry.getKey());
            }
            merged.put(normalize(entry.getKey()), Integer.parseInt(value.substring(1), 16));
        });
        return new SlotTintColors(merged);
    }

    public Resolution resolve(String tagsJson) {
        if (tagsJson == null || tagsJson.isBlank() || tagsJson.length() > 262_144) {
            return INELIGIBLE;
        }
        try {
            JsonObject tags = JsonParser.parseString(tagsJson).getAsJsonObject();
            String quality = "";
            OptionalInt color = OptionalInt.empty();
            for (String key : new String[]{"quality-name*", "quality-name"}) {
                var value = tags.get(key);
                if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
                    continue;
                }
                String name = normalize(value.getAsString());
                if (quality.isBlank()) quality = name;
                Integer rgb = colors.get(name);
                if (rgb != null) {
                    quality = name;
                    color = OptionalInt.of(rgb);
                    break;
                }
            }
            String bind = ItemFeatures.tag(tags, "bind");
            return new Resolution(true, color, quality, !bind.isEmpty() && !bind.equalsIgnoreCase("false")
                    && !bind.equals("0"), ItemFeatures.tag(tags, "sets"), !ItemFeatures.tag(tags, "weapon-type").isEmpty(),
                    ItemFeatures.read(tags));
        } catch (RuntimeException exception) {
            return INELIGIBLE;
        }
    }

    private static String normalize(String name) {
        StringBuilder plain = new StringBuilder();
        MinecraftColorParser.parse(name, 0).forEach(segment -> plain.append(segment.text()));
        return plain.toString().strip().toLowerCase(Locale.ROOT);
    }

    public record Resolution(boolean eligible, OptionalInt qualityColor, String quality, boolean bound,
                             String set, boolean weapon, ItemFeatures features) {
        /** Compare restrictions separately from per-item progression and durability. */
        public List<String> restrictionsComparedTo(Resolution other) {
            var added = new ArrayList<String>();
            if (bound && !other.bound) added.add("bound");
            if (!bound && features.marketBlocked() && !other.features.marketBlocked()) added.add("market");
            for (String key : features.restrictions()) {
                if (!other.features.restrictions().contains(key)) added.add(key);
            }
            return added;
        }

        public boolean corners() {
            return quality.equals("卓越") || pulse();
        }

        public boolean pulse() {
            return switch (quality) {
                case "史诗", "传奇", "神话" -> true;
                default -> false;
            };
        }
    }
}
