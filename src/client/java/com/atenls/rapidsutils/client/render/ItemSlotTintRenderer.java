package com.atenls.rapidsutils.client.render;

import com.atenls.rapidsutils.client.RapidsUtilsClient;
import com.atenls.rapidsutils.client.config.RapidsConfig;
import com.atenls.rapidsutils.equipment.SlotTintColors;
import com.atenls.rapidsutils.equipment.InventoryGains;
import com.atenls.rapidsutils.equipment.ItemFeatures;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerInventory;
import com.atenls.rapidsutils.text.MinecraftColorParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

public final class ItemSlotTintRenderer {
    private static final Identifier DIGITS = Identifier.of("rapidsutils", "textures/gui/enhancement.png");
    private static final Identifier TEXTURE = Identifier.of("rapidsutils", "textures/gui/item_slot_tint.png");
    private static final Identifier CENTER_TEXTURE = Identifier.of("rapidsutils", "textures/gui/item_slot_tint_center.png");
    private static final Map<NbtComponent, Details> TAG_CACHE = cache();
    private static final Map<Text, OptionalInt> NAME_CACHE = cache();
    private static SlotTintColors colors = SlotTintColors.empty();

    private static final InventoryGains GAINS = new InventoryGains();
    private static PlayerInventory owner;
    private static NbtComponent[] previous = new NbtComponent[0];
    private static String[] keys = new String[0];

    public record Details(SlotTintColors.Resolution tags, String key, String set, String quality, String uid) {}
    private static final Details EMPTY = new Details(SlotTintColors.empty().resolve(null), "", "", "", "");

    public static Details details(ItemStack stack) {
        NbtComponent custom = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (custom == null || stack.isEmpty()) return EMPTY;
        return TAG_CACHE.computeIfAbsent(custom, component -> {
            var pdc = component.copyNbt().getCompoundOrEmpty("PublicBukkitValues");
            var tags = colors.resolve(pdc.getString("dpitemmanager:tags", ""));
            String id = pdc.getString("dpitemmanager:item_id", "");
            String uid = pdc.getString("dpitemmanager:uid", "");
            String set = tags.set().isBlank() ? pdc.getString("dpitemmanager:set_id", "").strip() : tags.set();
            String quality = tags.quality().isBlank() ? pdc.getString("dpitemmanager:quality", "") : tags.quality();
            return new Details(tags, id.isBlank() ? "" : id + "/" + uid, set, quality, uid);
        });
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null || !RapidsConfig.get().itemSlotTint || RapidsConfig.get().itemSlotTintOpacity <= 0) {
            if (owner != null) clear();
            return;
        }
        var inventory = client.player.getInventory();
        int size = inventory.size() + 1;
        if (owner != inventory || previous.length != size) {
            GAINS.begin(0);
            owner = inventory;
            previous = new NbtComponent[size];
            keys = new String[size];
            java.util.Arrays.fill(keys, "");
        }
        GAINS.begin(size);
        for (int i = 0; i < size; i++) {
            ItemStack stack = i == size - 1 ? client.player.currentScreenHandler.getCursorStack() : inventory.getStack(i);
            NbtComponent component = stack.isEmpty() ? null : stack.get(DataComponentTypes.CUSTOM_DATA);
            if (component != previous[i]) {
                previous[i] = component;
                keys[i] = details(stack).key();
            }
            GAINS.sample(i, keys[i], stack.getCount());
        }
        GAINS.finish();
    }

    private ItemSlotTintRenderer() { }

    public static void load() {
        clear();
        colors = SlotTintColors.empty();
        try (Reader reader = new InputStreamReader(ItemSlotTintRenderer.class.getResourceAsStream(
                "/assets/rapidsutils/quality_colors.json"), StandardCharsets.UTF_8)) {
            colors = colors.withOverrides(reader);
        } catch (Exception exception) {
            RapidsUtilsClient.LOGGER.warn("Failed to load bundled slot tint colors", exception);
        }
        Path overrides = FabricLoader.getInstance().getConfigDir().resolve("rapidsutils-quality-colors.json");
        if (Files.isRegularFile(overrides)) {
            try (Reader reader = Files.newBufferedReader(overrides, StandardCharsets.UTF_8)) {
                colors = colors.withOverrides(reader);
            } catch (Exception exception) {
                RapidsUtilsClient.LOGGER.warn("Failed to load slot tint color overrides", exception);
            }
        }
    }

    public static void drawSlots(DrawContext context, List<Slot> slots) {
        RapidsConfig config = RapidsConfig.get();
        if (!config.itemSlotTint || config.itemSlotTintOpacity <= 0) {
            return;
        }
        float glow = 0.08F + 0.08F * (float) Math.sin(System.nanoTime() / 400_000_000.0);
        boolean drawn = false;
        for (Slot slot : slots) {
            if (slot.isEnabled() && slot.hasStack()) {
                drawn |= draw(context, slot, config, glow);
            }
        }
        if (drawn) {
            // Keep every item above every tint.
            context.createNewRootLayer();
        }
    }

    private static boolean draw(DrawContext context, Slot slot, RapidsConfig config, float glow) {
        var tags = details(slot.getStack()).tags();
        OptionalInt color = color(slot.getStack(), tags);
        if (color.isEmpty()) {
            return false;
        }
        float opacity = config.itemSlotTintOpacity;
        if (tags.pulse()) opacity += glow * (1 - opacity);
        int argb = (Math.round(opacity * 255) << 24) | color.getAsInt();
        // Center a 16-pixel circle on the 16-pixel item. The base controls edge opacity;
        // the radial overlay increases opacity to 100% at the center using source-over blending.
        context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, slot.x, slot.y,
                0F, 0F, 16, 16, 32, 32, 32, 32, argb);
        if (config.itemSlotTintOpacity < 1F) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, CENTER_TEXTURE, slot.x, slot.y,
                    0F, 0F, 16, 16, 32, 32, 32, 32, 0xFF000000 | color.getAsInt());
        }
        return true;
    }

    public static OptionalInt color(ItemStack stack) {
        return color(stack, details(stack).tags());
    }

    private static OptionalInt color(ItemStack stack, SlotTintColors.Resolution resolution) {
        if (!resolution.eligible()) {
            return OptionalInt.empty();
        }
        if (resolution.qualityColor().isPresent()) {
            return resolution.qualityColor();
        }
        return NAME_CACHE.computeIfAbsent(stack.getName(), ItemSlotTintRenderer::nameColor);
    }

    public static void drawBadges(DrawContext context, List<Slot> slots) {
        var config = RapidsConfig.get();
        if (!config.itemSlotTint || config.itemSlotTintOpacity <= 0) return;
        double phase = System.nanoTime() / 400_000_000.0;
        int pulse = 175 + (int) (60 * Math.sin(phase));
        for (Slot slot : slots) {
            if (!slot.isEnabled() || !slot.hasStack()) continue;
            Details item = details(slot.getStack());
            var tags = item.tags();
            if (!tags.eligible()) continue;
            int x = slot.x;
            int y = slot.y;
            float gain = slot.inventory == owner ? GAINS.strength(slot.getIndex(), item.key()) : 0;
            if (tags.corners() || gain > 0) {
                int rgb = tags.features().highlight().orElse(tags.qualityColor().orElse(0xFFE095));
                int alpha = tags.pulse() ? pulse : 170;
                if (gain > 0) {
                    rgb = 0xFFF2AA;
                    alpha = Math.round(255 * gain);
                }
                int color = (alpha << 24) | rgb;
                context.fill(x, y, x + 5, y + 1, color);
                context.fill(x, y + 1, x + 1, y + 5, color);
                context.fill(x + 11, y, x + 16, y + 1, color);
                context.fill(x + 15, y + 1, x + 16, y + 5, color);
                if (gain > 0) {
                    context.fill(x, y + 6, x + 1, y + 10, color);
                    context.fill(x + 15, y + 6, x + 16, y + 10, color);
                }
            }
            ItemFeatures features = tags.features();
            if (features.enhancement() > 0) drawEnhancement(context, x, y, features);
            if (features.hasDurability()) {
                // The native bar occupies rows 13–14. Stack counts cover the lower right.
                int row = y + (slot.getStack().getCount() > 1 ? 7 : 15);
                int pixels = features.durability() == 0 ? 0 : Math.max(1, Math.round(14 * features.fraction()));
                context.fill(x + 1, row, x + 15, row + 1, 0xFF261D2A);
                if (pixels > 0) {
                    context.fill(x + 1, row, x + 1 + pixels, row + 1, 0xFF000000 | features.durabilityColor());
                }
            }
            if (tags.bound()) {
                // Leave the stack count and durability strip unobstructed.
                context.fill(x + 11, y, x + 16, y + 7, 0xFF181626);
                context.fill(x + 12, y + 1, x + 15, y + 4, 0xFFFFDF92);
                context.fill(x + 13, y + 2, x + 14, y + 4, 0xFF181626);
                context.fill(x + 11, y + 3, x + 16, y + 6, 0xFF905E32);
                context.fill(x + 12, y + 3, x + 15, y + 6, 0xFFFFCC72);
                context.fill(x + 13, y + 4, x + 14, y + 5, 0xFF754626);
            } else if (features.marketBlocked()) {
                context.fill(x + 11, y, x + 16, y + 7, 0xFF291623);
                context.fill(x + 12, y + 1, x + 15, y + 6, 0xFFFF5965);
                context.fill(x + 11, y + 2, x + 16, y + 5, 0xFFD53B52);
                context.fill(x + 12, y + 3, x + 15, y + 4, 0xFFFFF8EF);
            }
        }
    }

    private static void drawEnhancement(DrawContext context, int x, int y, ItemFeatures features) {
        int level = features.enhancement();
        int color = 0xFF000000 | features.enhancementColor();
        context.fill(x, y, x + (level < 10 ? 8 : 11), y + 7, 0xF20F1421);
        // Only two digits fit next to a lock. Use 99+ for higher custom caps.
        digit(context, x, y + 1, level > 99 ? 9 : 10, color);
        // Use a compact leading 1
        // to leave a separator before the status icon on +10 through +19.
        if (level >= 10 && level < 20) {
            context.fill(x + 4, y + 1, x + 5, y + 6, color);
            context.fill(x + 3, y + 2, x + 4, y + 3, color);
            digit(context, x + 7, y + 1, level % 10, color);
        } else {
            if (level >= 20) digit(context, x + 4, y + 1, Math.min(9, level / 10), color);
            digit(context, x + (level < 10 ? 4 : 8), y + 1, level > 99 ? 10 : level % 10, color);
        }
    }

    private static void digit(DrawContext context, int x, int y, int index, int color) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, DIGITS, x, y, index * 3F, 0F, 3, 5, 3, 5, 33, 5, color);
    }

    private static OptionalInt nameColor(Text name) {
        // Names normally arrive as styled text; also support literal legacy / hex color codes.
        Optional<Integer> first = name.visit((style, text) -> {
            OptionalInt encoded = MinecraftColorParser.firstColor(text);
            if (encoded.isPresent()) {
                return Optional.of(encoded.getAsInt());
            }
            if (!text.isBlank() && style.getColor() != null) {
                return Optional.of(style.getColor().getRgb());
            }
            return Optional.empty();
        }, Style.EMPTY);
        return first.isPresent() ? OptionalInt.of(first.get()) : OptionalInt.empty();
    }

    public static void clear() {
        owner = null;
        previous = new NbtComponent[0];
        keys = new String[0];
        GAINS.begin(0);
        TAG_CACHE.clear();
        NAME_CACHE.clear();
    }

    private static <K, V> Map<K, V> cache() {
        return new LinkedHashMap<>(256, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
                return size() > 256;
            }
        };
    }
}
