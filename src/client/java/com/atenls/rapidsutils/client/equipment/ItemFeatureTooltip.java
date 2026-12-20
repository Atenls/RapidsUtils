package com.atenls.rapidsutils.client.equipment;

import com.atenls.rapidsutils.equipment.ItemFeatures;
import com.atenls.rapidsutils.equipment.SlotTintColors.Resolution;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Progress is descriptive: a higher reroll count is not necessarily an improvement. */
final class ItemFeatureTooltip {
    private static final String PREFIX = "tooltip.rapidsutils.item.";
    private static final int MUTED = 0xA8B8CF;
    private static final int VALUE = 0xEBEFF8;
    private static final int GOLD = 0xF5C978;

    private ItemFeatureTooltip() {}

    static List<Text> lines(Resolution candidate, Resolution equipped, boolean changesOnly, boolean showCounts) {
        var lines = new ArrayList<Text>();
        ItemFeatures next = candidate.features();
        ItemFeatures old = equipped == null ? null : equipped.features();
        if (next.hasProgress(showCounts) || old != null && old.hasProgress(showCounts)) {
            add(lines, "level", old == null ? null : level(old), level(next), VALUE, changesOnly);
            add(lines, "grade", old == null ? null : old.grade(), next.grade(),
                    next.gradeColor().orElse(VALUE), changesOnly);
            counter(lines, "enhance", old == null ? null : old.enhancement(), next.enhancement(),
                    next.enhancementColor(), changesOnly);
            if (showCounts) {
                counter(lines, "upgrades", old == null ? null : old.upgrades(), next.upgrades(), VALUE, changesOnly);
                counter(lines, "rerolls", old == null ? null : old.rerolls(), next.rerolls(), VALUE, changesOnly);
                counter(lines, "conversions", old == null ? null : old.conversions(), next.conversions(), VALUE, changesOnly);
            }
            add(lines, "durability", old == null ? null : durability(old), durability(next),
                    next.durabilityColor(), changesOnly);
        }

        // Restrictions refer to the hovered item only, and must remain visible in changes-only mode.
        var flags = new ArrayList<Text>();
        if (candidate.bound()) flags.add(Text.translatable(PREFIX + "bound").withColor(GOLD));
        else if (next.marketBlocked()) flags.add(Text.translatable(PREFIX + "market").withColor(0xFF9489));
        for (String key : next.restrictions()) flags.add(Text.translatable(PREFIX + key).withColor(0xFFACA1));
        if (!flags.isEmpty()) {
            if (!lines.isEmpty()) lines.add(Text.empty());
            lines.add(Text.translatable(PREFIX + "limits").withColor(GOLD));
            for (int i = 0; i < flags.size(); i += 2) {
                MutableText line = Text.literal("  ").append(flags.get(i));
                if (i + 1 < flags.size()) line.append(Text.literal("  ·  ").withColor(MUTED)).append(flags.get(i + 1));
                lines.add(line);
            }
        }
        return lines;
    }

    private static String level(ItemFeatures item) {
        return item.level() < 0 ? "" : Integer.toString(item.level());
    }

    private static String durability(ItemFeatures item) {
        return item.hasDurability() ? item.durability() + "/" + item.maximum() : "";
    }

    private static void counter(List<Text> lines, String label, Integer before, int after,
                                int color, boolean changesOnly) {
        if (after == 0 && (before == null || before == 0)) return;
        String prefix = label.equals("enhance") ? "+" : "";
        add(lines, label, before == null ? null : prefix + before, prefix + after, color, changesOnly);
    }

    private static void add(List<Text> lines, String label, String before, String after, int color, boolean changesOnly) {
        boolean changed = before != null && !before.equals(after);
        if (!changed && (after.isBlank() || changesOnly && before != null)) return;
        MutableText line = Text.translatable(PREFIX + label).withColor(MUTED).append("  ");
        if (changed) line.append(before.isBlank() ? "— → " : before + " → ");
        lines.add(line.append(Text.literal(after.isBlank() ? "—" : after).withColor(after.isBlank() ? MUTED : color)));
    }
}
