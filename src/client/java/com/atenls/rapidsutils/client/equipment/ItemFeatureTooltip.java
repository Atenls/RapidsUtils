package com.atenls.rapidsutils.client.equipment;

import com.atenls.rapidsutils.equipment.SlotTintColors.Resolution;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

final class ItemFeatureTooltip {
    private static final String PREFIX = "tooltip.rapidsutils.item.";
    private static final int MUTED = 0xA8B8CF;
    private static final int GOLD = 0xF5C978;

    private ItemFeatureTooltip() {}

    static List<Text> lines(Resolution candidate, Resolution equipped) {
        var lines = new ArrayList<Text>();
        var flags = new ArrayList<Text>();
        for (String key : equipped.restrictionsComparedTo(candidate)) {
            flags.add(Text.literal("− ").append(Text.translatable(PREFIX + key)).withColor(0x70E3A6));
        }
        for (String key : candidate.restrictionsComparedTo(equipped)) {
            flags.add(Text.literal("+ ").append(Text.translatable(PREFIX + key)).withColor(0xFFACA1));
        }
        if (!flags.isEmpty()) {
            lines.add(Text.translatable(PREFIX + "limits").withColor(GOLD));
            for (int i = 0; i < flags.size(); i += 2) {
                MutableText line = Text.literal("  ").append(flags.get(i));
                if (i + 1 < flags.size()) line.append(Text.literal("  ·  ").withColor(MUTED)).append(flags.get(i + 1));
                lines.add(line);
            }
        }
        return lines;
    }
}
