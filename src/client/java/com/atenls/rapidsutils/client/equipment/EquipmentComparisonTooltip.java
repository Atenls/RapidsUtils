package com.atenls.rapidsutils.client.equipment;

import com.atenls.rapidsutils.client.RapidsUtilsClient;
import com.atenls.rapidsutils.client.render.ItemSlotTintRenderer;
import com.atenls.rapidsutils.client.render.Keycaps;
import com.atenls.rapidsutils.equipment.EquipmentComparison.Change;
import com.atenls.rapidsutils.client.config.RapidsConfig;
import com.atenls.rapidsutils.client.mixin.DrawContextAccessor;
import com.atenls.rapidsutils.equipment.ComparisonLayout;
import com.atenls.rapidsutils.equipment.ComparisonScroll;
import com.atenls.rapidsutils.equipment.EquipmentComparison;
import com.atenls.rapidsutils.equipment.EquipmentSnapshot;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.TooltipBackgroundRenderer;
import net.minecraft.client.gui.tooltip.TooltipComponent;
import net.minecraft.client.gui.tooltip.TooltipPositioner;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.text.Style;
import net.minecraft.text.OrderedText;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Locale;
import java.util.List;
import java.util.Optional;

public final class EquipmentComparisonTooltip {
    private static final int INSET = 4;
    private static final ThreadLocal<Pending> PENDING = new ThreadLocal<>();

    private static final TooltipComponent SECTION_GAP = new TooltipComponent() {
        public int getHeight(TextRenderer font) { return 5; }
        public int getWidth(TextRenderer font) { return 0; }
    };

    private EquipmentComparisonTooltip() { }

    /** Strip the decorative prefix even when the bar and space are separate styled runs. */
    public static Text cleanTitle(Text title) {
        String name = title.getString();
        int start = name.length() - name.stripLeading().length();
        if (name.startsWith("▌", start)) {
            start++;
            while (start < name.length() && Character.isWhitespace(name.charAt(start))) start++;
        }
        if (start == 0 || start == name.length()) return title;
        var result = Text.empty();
        int[] skip = { start };
        title.visit((style, part) -> {
            if (skip[0] < part.length()) result.append(Text.literal(part.substring(skip[0])).setStyle(style));
            skip[0] = Math.max(0, skip[0] - part.length());
            return Optional.empty();
        }, Style.EMPTY);
        return result;
    }

    public static void append(DrawContext context, Slot hovered, ScrollState scroll) {
        Runnable original = ((DrawContextAccessor) context).rapidsutils$getTooltipDrawer();
        MinecraftClient client = MinecraftClient.getInstance();
        if (original == null || client.player == null || hovered == null) return;
        ItemStack candidate = hovered.getStack();
        if (ItemSlotTintRenderer.details(candidate).key().isEmpty()) return;
        List<TooltipComponent> side = comparison(context, hovered, scroll, client, candidate);
        // Preserve the original drawer, including its components and positioner.
        ((DrawContextAccessor) context).rapidsutils$setTooltipDrawer(() -> {
            PENDING.set(new Pending(context, side, scroll));
            try {
                original.run();
            } finally {
                PENDING.remove();
            }
        });
    }

    private static List<TooltipComponent> comparison(DrawContext context, Slot hovered, ScrollState scroll,
                                                     MinecraftClient client, ItemStack candidate) {
        if (!RapidsConfig.get().equipmentComparison || hovered.inventory != client.player.getInventory()
                || InputUtil.isKeyPressed(client.getWindow(), InputUtil.GLFW_KEY_G)) return List.of();
        EquipmentSlot slot = scroll.resolveSlot(candidate);
        if (slot == null) return List.of();
        ItemStack equipped = client.player.getEquippedStack(slot);
        if (candidate == equipped) return List.of();
        return scroll.panel(candidate, equipped, slot, context.getScaledWindowWidth(),
                InputUtil.isKeyPressed(client.getWindow(), InputUtil.GLFW_KEY_V));
    }

    private static List<TooltipComponent> buildPanel(ItemStack candidate, ItemStack equipped, EquipmentSlot slot,
                                                     int width, boolean showUnchanged) {
        Optional<EquipmentSnapshot> next = DpimEquipmentReader.read(candidate);
        Optional<EquipmentSnapshot> old = DpimEquipmentReader.read(equipped);
        // A malformed managed baseline must never silently become a zero-attribute item.
        if (next.isEmpty() || (!equipped.isEmpty() && old.isEmpty() && isManaged(equipped))) {
            return List.of();
        }
        List<EquipmentComparison.Row> rows = EquipmentComparison.compare(next.get(), old.orElse(EquipmentSnapshot.empty()));
        var before = ItemSlotTintRenderer.details(equipped);
        var after = ItemSlotTintRenderer.details(candidate);
        boolean setChanged = !before.set().equalsIgnoreCase(after.set());
        boolean qualityChanged = !before.quality().equalsIgnoreCase(after.quality());
        var featureLines = ItemFeatureTooltip.lines(after.tags(), before.tags());
        var changes = rows.stream().filter(row -> row.change(false) != Change.SAME).toList();
        if (changes.isEmpty() && !setChanged && !qualityChanged && featureLines.isEmpty()) return List.of();
        boolean hasSame = changes.size() != rows.size();

        List<Text> comparison = new ArrayList<>();
        comparison.add(Text.translatable("tooltip.rapidsutils.compare.slot." + slot.getName())
                .formatted(Formatting.GRAY));
        comparison.add(equipped.isEmpty() ? Text.translatable("tooltip.rapidsutils.compare.empty").formatted(Formatting.GRAY)
                : Text.translatable("tooltip.rapidsutils.compare.equipped", cleanTitle(equipped.getName())).formatted(Formatting.GRAY));
        if (qualityChanged) {
            comparison.add(Text.translatable("tooltip.rapidsutils.compare.quality").formatted(Formatting.GRAY)
                    .append(quality(before)).append(" → ").append(quality(after)));
        }
        if (setChanged) {
            comparison.add(Text.translatable("tooltip.rapidsutils.compare.set",
                    setName(before.set()), setName(after.set())).formatted(Formatting.GRAY));
        }
        if (!equipped.isEmpty() && old.isEmpty()) {
            comparison.add(Text.translatable("tooltip.rapidsutils.compare.no_attributes").formatted(Formatting.GRAY));
        }
        if (!featureLines.isEmpty()) {
            comparison.add(Text.empty());
            comparison.addAll(featureLines);
        }
        var groups = new EnumMap<Change, List<Text>>(Change.class);
        for (var row : showUnchanged ? rows : changes) {
            var display = EquipmentAttributeDisplays.get(row.key().name(), row.displayName());
            Change change = row.change(display.lowerIsBetter());
            boolean percent = row.key().percent() || display.percent() || row.key().name().endsWith("_PERCENT");
            String unit = percent ? "%" : "";
            var line = Text.literal("  ").append(Text.literal(display.icon() + display.name()).withColor(display.color()));
            line.append(Text.literal("  " + range(row.before().min(), row.before().max()) + unit).formatted(Formatting.GRAY));
            if (change != Change.SAME) {
                line.append(Text.literal(" → " + range(row.after().min(), row.after().max()) + unit).withColor(0xF7F7FC));
            }
            if (!display.suffix().isBlank()) {
                line.append(Text.literal(plainSuffix(display.suffix())).formatted(Formatting.GRAY));
            }
            if (change != Change.SAME) {
                String delta = row.minDelta().compareTo(row.maxDelta()) == 0 ? signed(row.minDelta())
                        : signed(row.minDelta()) + " ~ " + signed(row.maxDelta());
                line.append(Text.literal("  (" + delta + unit + ")").withColor(change.color));
            }
            groups.computeIfAbsent(change, ignored -> new ArrayList<>()).add(line);
        }
        for (var entry : groups.entrySet()) {
            Change change = entry.getKey();
            var lines = entry.getValue();
            comparison.add(Text.empty());
            String key = "tooltip.rapidsutils.compare." + change.name().toLowerCase(Locale.ROOT);
            comparison.add(Text.literal("▌ ").withColor(change.color).append(Text.translatable(key, lines.size())));
            comparison.addAll(lines);
        }
        comparison.add(Text.empty());
        var result = components(comparison, width);
        var hints = Text.empty().formatted(Formatting.GRAY);
        if (hasSame) hints.append(Text.translatable("tooltip.rapidsutils.compare.unchanged", Keycaps.key('V', showUnchanged))).append("   ");
        hints.append(Text.translatable("tooltip.rapidsutils.compare.hide", Keycaps.key('G', false)));
        for (var line : MinecraftClient.getInstance().textRenderer.wrapLines(hints, width)) {
            result.add(new KeyHint(line));
        }
        return result;
    }

    private record KeyHint(OrderedText line) implements TooltipComponent {
        public int getHeight(TextRenderer font) { return Keycaps.HEIGHT; }
        public int getWidth(TextRenderer font) { return font.getWidth(line); }

        public void drawText(DrawContext context, TextRenderer font, int x, int y) {
            context.drawText(font, line, x, y + Keycaps.BASELINE_OFFSET, 0xFFFFFFFF, false);
        }
    }

    private static Text setName(String name) {
        return name.isBlank() ? Text.translatable("tooltip.rapidsutils.compare.none") : Text.literal(name);
    }

    private static Text quality(ItemSlotTintRenderer.Details item) {
        return Text.literal(item.quality().isBlank() ? "—" : item.quality())
                .withColor(item.tags().qualityColor().orElse(0xAAAAAA));
    }

    public static boolean renderPending(DrawContext context, TextRenderer font, List<TooltipComponent> main,
                                         int mouseX, int mouseY, TooltipPositioner positioner, Identifier style) {
        Pending pending = PENDING.get();
        if (pending == null || pending.context() != context || main.isEmpty()) {
            return false;
        }
        // Consume before calling native drawing again, preventing recursive interception.
        PENDING.remove();
        List<TooltipComponent> side = pending.side();
        int mainWidth = width(main, font);
        int mainHeight = height(main, font);
        ScrollState scroll = pending.scroll();
        if (side.isEmpty()) {
            var pos = positioner.getPosition(context.getScaledWindowWidth(), context.getScaledWindowHeight(),
                    mouseX, mouseY, mainWidth, mainHeight);
            TooltipBackgroundRenderer.render(context, pos.x(), pos.y(), mainWidth, mainHeight, style);
            context.createNewRootLayer();
            context.getMatrices().pushMatrix();
            try {
                context.getMatrices().translate(pos.x(), pos.y());
                drawContents(context, font, main, 0, mainWidth, mainHeight, true);
            } finally {
                context.getMatrices().popMatrix();
            }
            return true;
        }
        int sideWidth = scroll.sideWidth;
        int sideHeight = scroll.sideHeight;
        var anchor = positioner.getPosition(context.getScaledWindowWidth(), context.getScaledWindowHeight(),
                mouseX, mouseY, mainWidth, mainHeight);
        var layout = ComparisonLayout.place(context.getScaledWindowWidth(), context.getScaledWindowHeight(),
                anchor.x(), anchor.y(), mainWidth, mainHeight, sideWidth, sideHeight);
        scroll.primary.configure(mainHeight, mainHeight, layout.primaryView());
        scroll.secondary.configure(sideHeight, sideHeight, layout.comparisonView());
        scroll.rendered = true;
        var matrices = context.getMatrices();
        matrices.pushMatrix();
        try {
            matrices.translate(layout.x(), layout.y());
            matrices.pushMatrix();
            try {
                matrices.translate(layout.primaryX(), 0);
                matrices.scale(layout.scale(), layout.scale());
                drawFrame(context, 0, 0, mainWidth, layout.primaryView(), mainHeight, scroll.primary, style);
            } finally {
                matrices.popMatrix();
            }
            drawFrame(context, layout.comparisonX(), layout.comparisonY(), sideWidth, layout.comparisonView(), sideHeight, scroll.secondary, style);
            context.createNewRootLayer();
            matrices.pushMatrix();
            try {
                matrices.translate(layout.primaryX(), 0);
                matrices.scale(layout.scale(), layout.scale());
                drawPanel(context, font, main, 0, mainWidth, mainHeight, layout.primaryView(), scroll.primary, true);
            } finally {
                matrices.popMatrix();
            }
            matrices.translate(layout.comparisonX(), layout.comparisonY());
            drawPanel(context, font, side, INSET, sideWidth - INSET, sideHeight, layout.comparisonView(), scroll.secondary, false);
        } finally {
            matrices.popMatrix();
        }
        return true;
    }

    private static void drawFrame(DrawContext context, int x, int y, int width, int view, int height,
                                  ComparisonScroll scroll, Identifier style) {
        int offset = scroll.offset(height, view);
        int top = offset > 0 ? 6 : 0;
        int bottom = offset < height - view ? 6 : 0;
        TooltipBackgroundRenderer.render(context, x, y - top, width, view + top + bottom, style);
    }

    private static void drawPanel(DrawContext context, TextRenderer font, List<TooltipComponent> lines,
                                  int x, int width, int height, int viewportHeight, ComparisonScroll scroll, boolean primary) {
        if (height <= viewportHeight) {
            drawContents(context, font, lines, x, width, height, primary);
            return;
        }
        int offset = scroll.offset(height, viewportHeight);
        // Establish the viewport before translating the content; DrawContext transforms scissors.
        context.enableScissor(x - 2, 0, x + width + 2, viewportHeight + 2);
        context.getMatrices().pushMatrix();
        try {
            context.getMatrices().translate(0, -offset);
            drawContents(context, font, lines, x, width, height, primary);
        } finally {
            context.getMatrices().popMatrix();
            context.disableScissor();
        }
        if (offset > 0) {
            drawScrollArrow(context, x, width, -6, true);
        }
        if (offset < height - viewportHeight) {
            drawScrollArrow(context, x, width, viewportHeight + 3, false);
        }
    }

    private static void drawScrollArrow(DrawContext context, int x, int width, int y, boolean up) {
        // A seven-pixel chevron with a soft shadow and tapered rules in the frame padding.
        int center = x + width / 2;
        int ruleLength = Math.max(0, Math.min(11, width / 2 - 8));
        for (int i = 0; i < ruleLength; i++) {
            int alpha = 32 + (ruleLength - i) * 5;
            int color = (alpha << 24) | 0x9283B0;
            context.fill(center - 7 - i, y + 2, center - 6 - i, y + 3, color);
            context.fill(center + 6 + i, y + 2, center + 7 + i, y + 3, color);
        }
        for (int i = 0; i < 4; i++) {
            int row = y + (up ? i : 3 - i);
            int color = i == 0 ? 0xFFF0E8FF : i == 3 ? 0xFF8E829F : 0xFFC2B6D4;
            context.fill(center - i, row + 1, center - i + 1, row + 2, 0xB010081C);
            context.fill(center + i, row + 1, center + i + 1, row + 2, 0xB010081C);
            context.fill(center - i, row, center - i + 1, row + 1, color);
            context.fill(center + i, row, center + i + 1, row + 1, color);
        }
    }

    private static void drawContents(DrawContext context, TextRenderer font, List<TooltipComponent> lines,
                                     int x, int width, int height, boolean primary) {
        // Match vanilla's text pass, item pass, and two-pixel spacing after the first component.
        int y = 0;
        for (int index = 0; index < lines.size(); index++) {
            TooltipComponent line = lines.get(index);
            int left = primary && index == 0 ? x + (width - line.getWidth(font)) / 2 : x;
            line.drawText(context, font, left, y);
            y += line.getHeight(font) + (index == 0 ? 2 : 0);
        }
        y = 0;
        for (int index = 0; index < lines.size(); index++) {
            TooltipComponent line = lines.get(index);
            line.drawItems(font, x, y, width, height, context);
            y += line.getHeight(font) + (index == 0 ? 2 : 0);
        }
    }

    private record Pending(DrawContext context, List<TooltipComponent> side, ScrollState scroll) { }

    /** Owned by one inventory screen, so offsets cannot leak between screens or players. */
    public static final class ScrollState {
        private final ComparisonScroll primary = new ComparisonScroll();
        private final ComparisonScroll secondary = new ComparisonScroll();
        private Slot hovered;
        private ItemStack candidate = ItemStack.EMPTY;
        private ItemStack equipped = ItemStack.EMPTY;
        private boolean rendered;
        private EquipmentSlot target;
        private List<TooltipComponent> cached;
        private int revision;
        private int screenWidth;
        private boolean filtered;
        private int sideWidth;
        private int sideHeight;

        public void beginFrame(Slot slot) {
            rendered = false;
            if (hovered != slot) {
                clear();
                hovered = slot;
            }
        }

        private EquipmentSlot resolveSlot(ItemStack next) {
            if (revision != RapidsUtilsClient.textRevision() || !ItemStack.areEqual(candidate, next)) {
                revision = RapidsUtilsClient.textRevision();
                candidate = next.copy();
                target = slot(next);
                cached = null;
            }
            return target;
        }

        private List<TooltipComponent> panel(ItemStack next, ItemStack old, EquipmentSlot slot, int width, boolean showUnchanged) {
            if (cached == null || filtered != showUnchanged || screenWidth != width || !ItemStack.areEqual(equipped, old)) {
                primary.reset();
                secondary.reset();
                equipped = old.copy();
                screenWidth = width;
                filtered = showUnchanged;
                cached = buildPanel(next, old, slot, Math.max(1, ComparisonLayout.availableWidth(width) - INSET), showUnchanged);
                TextRenderer font = MinecraftClient.getInstance().textRenderer;
                sideWidth = width(cached, font) + INSET;
                sideHeight = height(cached, font);
            }
            return cached;
        }

        public boolean scroll(Slot slot, double vertical) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (!rendered || slot == null || slot != hovered || !RapidsConfig.get().equipmentComparison
                    || !ItemStack.areEqual(candidate, slot.getStack())
                    || !(InputUtil.isKeyPressed(client.getWindow(), InputUtil.GLFW_KEY_LEFT_ALT)
                    || InputUtil.isKeyPressed(client.getWindow(), InputUtil.GLFW_KEY_RIGHT_ALT))) {
                return false;
            }
            if (vertical == 0 || !Double.isFinite(vertical) || !(primary.active() || secondary.active())) {
                return false;
            }
            var window = client.getWindow();
            boolean mainOnly = InputUtil.isKeyPressed(window, InputUtil.GLFW_KEY_LEFT_SHIFT)
                    || InputUtil.isKeyPressed(window, InputUtil.GLFW_KEY_RIGHT_SHIFT);
            boolean sideOnly = InputUtil.isKeyPressed(window, InputUtil.GLFW_KEY_LEFT_CONTROL)
                    || InputUtil.isKeyPressed(window, InputUtil.GLFW_KEY_RIGHT_CONTROL);
            if (!sideOnly || mainOnly) primary.scroll(vertical);
            if (!mainOnly || sideOnly) secondary.scroll(vertical);
            return true;
        }

        public void clear() {
            primary.reset();
            secondary.reset();
            hovered = null;
            cached = null;
            target = null;
            candidate = ItemStack.EMPTY;
            equipped = ItemStack.EMPTY;
            rendered = false;
        }
    }

    private static EquipmentSlot slot(ItemStack stack) {
        EquippableComponent equippable = stack.get(DataComponentTypes.EQUIPPABLE);
        if (equippable != null && switch (equippable.slot()) {
            case HEAD, CHEST, LEGS, FEET, OFFHAND -> true;
            default -> false;
        }) {
            return equippable.slot();
        }
        if (stack.isOf(Items.SHIELD)) {
            return EquipmentSlot.OFFHAND;
        }
        if (stack.isIn(ItemTags.SWORDS) || stack.isIn(ItemTags.AXES) || stack.isIn(ItemTags.SPEARS)
                || stack.isOf(Items.BOW)
                || stack.isOf(Items.CROSSBOW) || stack.isOf(Items.TRIDENT) || stack.isOf(Items.MACE)
                || ItemSlotTintRenderer.details(stack).tags().weapon()) {
            return EquipmentSlot.MAINHAND;
        }
        return null;
    }

    private static boolean isManaged(ItemStack stack) {
        var custom = stack.get(DataComponentTypes.CUSTOM_DATA);
        return custom != null && !custom.copyNbt().getCompoundOrEmpty("PublicBukkitValues")
                .getString("dpitemmanager:item_id", "").isBlank();
    }

    private static String range(BigDecimal min, BigDecimal max) {
        return min.compareTo(max) == 0 ? EquipmentComparison.format(min)
                : EquipmentComparison.format(min) + " ~ " + EquipmentComparison.format(max);
    }

    private static String signed(BigDecimal value) {
        return (value.signum() > 0 ? "+" : "") + EquipmentComparison.format(value);
    }

    private static String plainSuffix(String value) {
        return value.replaceAll("(?i)[&§][0-9a-fk-or]|&?#?[<]#[0-9a-f]{6}[>]|&#[0-9a-f]{6}", "");
    }

    private static List<TooltipComponent> components(List<Text> lines, int width) {
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        var result = new ArrayList<TooltipComponent>();
        for (Text line : lines) {
            if (line.getString().isEmpty()) {
                result.add(SECTION_GAP);
            } else if (font.getWidth(line) <= width) {
                result.add(TooltipComponent.of(line.asOrderedText()));
            } else {
                for (var part : font.wrapLines(line, width)) result.add(TooltipComponent.of(part));
            }
        }
        return result;
    }

    private static int width(List<TooltipComponent> lines, TextRenderer font) {
        return lines.stream().mapToInt(line -> line.getWidth(font)).max().orElse(0);
    }

    private static int height(List<TooltipComponent> lines, TextRenderer font) {
        return lines.stream().mapToInt(line -> line.getHeight(font)).sum() + (lines.size() == 1 ? -2 : 0);
    }
}
