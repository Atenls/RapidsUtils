package com.atenls.rapidsutils.client.render;

import com.atenls.rapidsutils.client.RapidsUtilsClient;
import com.atenls.rapidsutils.client.config.RapidsConfig;
import com.atenls.rapidsutils.state.PlayerVitalsState.Bar;
import com.atenls.rapidsutils.state.PlayerVitalsState;
import com.atenls.rapidsutils.util.VitalsLabel;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.Identifier;

import java.math.BigDecimal;

public final class PlayerVitalsHudRenderer {
    public static final Identifier ID = Identifier.of(RapidsUtilsClient.MOD_ID, "player_vitals");
    public static final int STATUS_BAR_HEIGHT = 11;

    private static final int GROUP_WIDTH = 182;
    private static final float BAR_WIDTH_RATIO = 0.4F;
    private static final float LOW_HEALTH_THRESHOLD = 0.25F;
    private static final int HEALTH_CRITICAL = 0x77131F;
    private static final int HEALTH_HEALTHY = 0xDD4655;
    private static final int MANA_BLUE = 0x2F91D2;
    private static final int FLAT_HEALTH_CRITICAL = 0x78131D;
    private static final int FLAT_HEALTH_HEALTHY = 0xF07D7D;
    private static final int FLAT_MANA_BLUE = 0x439ED1;
    private static final int TEXT_COLOR = 0xFFFFF8EC;
    private static final int BADGE_WIDTH = 10;
    private static final int TRACK = 0xA3080B0F;
    private static final int TRACK_SOFT = 0x6B090D12;
    private static final int FRAME = 0x7ACFDADC;
    private static final int SILVER = 0xFFC9D9DC;
    private static final int[] LOW_HEALTH_SHAKE_X = {0, -1, 1, -1, 1, 0, 0, 0, 0};
    private static final int[] LOW_HEALTH_SHAKE_Y = {0, 0, 0, 1, 0, 0, 0, 0, 0};

    private final VitalsLabel healthLabel = new VitalsLabel();
    private final VitalsLabel manaLabel = new VitalsLabel(true);
    private final PlayerVitalsState state;
    private final RapidsConfig config;

    public PlayerVitalsHudRenderer(PlayerVitalsState state, RapidsConfig config) {
        this.state = state;
        this.config = config;
    }

    public void render(DrawContext context, RenderTickCounter tickCounter) {
        state.frame().ifPresent(vitals -> renderBars(context, tickCounter, vitals));
    }

    private void renderBars(DrawContext context, RenderTickCounter tickCounter, PlayerVitalsState.Frame frame) {
        long now = System.nanoTime();
        var vitals = frame.vitals();
        int groupWidth = Math.min(GROUP_WIDTH, context.getScaledWindowWidth() - 12);
        int barWidth = Math.round(groupWidth * BAR_WIDTH_RATIO);
        if (barWidth < 48) {
            return;
        }

        RapidsConfig.VitalsBarStyle style = config.vitalsBarStyle;
        int groupX = (context.getScaledWindowWidth() - groupWidth) / 2;
        int y = context.getScaledWindowHeight() - HudStatusBarHeightRegistry.getHeight(ID) - (style.height() - 9);
        float healthRatio = frame.health().ratio();
        int healthColor = style == RapidsConfig.VitalsBarStyle.D
                ? mix(FLAT_HEALTH_CRITICAL, FLAT_HEALTH_HEALTHY, healthRatio)
                : mix(HEALTH_CRITICAL, HEALTH_HEALTHY, healthRatio);
        int manaColor = style == RapidsConfig.VitalsBarStyle.D ? FLAT_MANA_BLUE : MANA_BLUE;
        LowHealthMotion motion = lowHealthMotion(tickCounter, healthRatio);

        drawBar(
                context,
                groupX + motion.x(),
                y + motion.y(),
                barWidth,
                vitals.health(),
                frame.health(), now,
                healthColor,
                true,
                style
        );
        if (motion.dropProgress() >= 0.0F) {
            drawBloodDrop(
                    context,
                    groupX + motion.x(),
                    y + motion.y(),
                    barWidth,
                    healthRatio,
                    healthColor,
                    motion.dropProgress(),
                    style
            );
        }
        drawBar(
                context,
                groupX + groupWidth - barWidth,
                y,
                barWidth,
                vitals.mana(),
                frame.mana(), now,
                manaColor,
                false,
                style
        );
    }

    private void drawBar(
            DrawContext context,
            int x,
            int y,
            int width,
            BigDecimal value,
            Bar bar, long now,
            int fillColor,
            boolean health,
            RapidsConfig.VitalsBarStyle style
    ) {
        float ratio = bar.ratio();
        float pulse = health ? bar.heartbeat(now) : 0;
        switch (style) {
            case A -> {
                int badgeX = health ? x + 1 : x + width - BADGE_WIDTH;
                drawGemBar(context, x, y, width, ratio, fillColor, health, pulse);
                VitalsTextRenderer.drawIcon(context, badgeX, y + 1 - Math.round(pulse), health);
                if (health) x += BADGE_WIDTH;
                width -= BADGE_WIDTH;
            }
            case F -> drawGlassBar(context, x, y, width, ratio, fillColor);
            case B -> drawHairlineBar(context, x, y, width, ratio, fillColor);
            case C -> drawFloatingBar(context, x, y, width, ratio, fillColor);
            case D -> drawRoundedFlatBar(context, x, y, width, ratio, fillColor);
            case E -> drawSilverBar(context, x, y, width, ratio, fillColor);
        }

        VitalsLabel label = health ? healthLabel : manaLabel;
        drawFeedback(context, x, y, width, bar, now, health, style);
        if (style == RapidsConfig.VitalsBarStyle.F) {
            VitalsTextRenderer.drawSmooth(context, label.format(value, 0), x, y, width, style.height(), TEXT_COLOR);
        } else {
            VitalsTextRenderer.drawPixels(context, label, value, x, y, width, style.height(), health);
        }
    }

    private static void drawFeedback(DrawContext context, int x, int y, int width, Bar bar, long now,
                                     boolean health, RapidsConfig.VitalsBarStyle style) {
        int inset = trackInset(style);
        int left = x + inset;
        int span = width - 2 * inset;
        int edge = left + filledWidth(span, bar.ratio());
        int trail = left + filledWidth(span, bar.trail(now, health));
        int top = y + (style == RapidsConfig.VitalsBarStyle.C ? 3 : 2);
        int bottom = y + style.height() - (style.height() == 9 ? 1 : 2);
        if (trail > edge) {
            context.fill(edge, top, trail, bottom, health ? 0xFFFFAA9D : 0xFF8DE3FF);
        }
        float healing = bar.healing(now);
        if (healing > 0) {
            int start = left + filledWidth(span, bar.healStart());
            if (edge > start) context.fill(start, top, edge, bottom, alphaColor(healing, 0x67F3AC));
        }
    }

    private static int trackInset(RapidsConfig.VitalsBarStyle style) {
        return switch (style) {
            case A, B, D -> 1;
            case E -> 2;
            case C, F -> 0;
        };
    }

    private static void drawGemBar(DrawContext context, int x, int y, int width, float ratio,
                                   int color, boolean health, float pulse) {
        int right = x + width;
        int frame = 0xFF000000 | mix(0x171522, 0xA9213A, pulse);
        context.fill(x + 2, y, right - 2, y + 11, frame);
        context.fill(x + 1, y + 1, x + 2, y + 10, frame);
        context.fill(right - 2, y + 1, right - 1, y + 10, frame);
        context.fill(x, y + 2, x + 1, y + 9, frame);
        context.fill(right - 1, y + 2, right, y + 9, frame);

        int left = x + 1 + (health ? BADGE_WIDTH : 0);
        int end = right - 1 - (health ? 0 : BADGE_WIDTH);
        int edge = left + filledWidth(end - left, ratio);
        int track = health ? 0xFF392333 : 0xFF202D48;
        context.fill(left + 1, y + 1, end - 1, y + 10, track);
        context.fill(left, y + 2, end, y + 9, track);
        context.fill(left + 1, y + 9, end - 1, y + 10, 0xFF494354);
        if (edge == left) return;

        int bright = health ? 0xFFFF8573 : 0xFF65E2FF;
        int deep = health ? 0xFF86183F : 0xFF3343A6;
        context.fill(left, y + 2, edge, y + 6, 0xFF000000 | color);
        context.fill(left, y + 6, edge, y + 9, 0xFF000000 | mix(color, deep, 0.45F));
        int bevelEnd = Math.min(edge, end - 1);
        if (bevelEnd > left + 1) {
            context.fill(left + 1, y + 1, bevelEnd, y + 2, bright);
            context.fill(left + 1, y + 9, bevelEnd, y + 10, deep);
        }
        if (edge < end) context.fill(edge - 1, y + 2, edge, y + 9, bright);
    }

    private static void drawGlassBar(
            DrawContext context,
            int x,
            int y,
            int width,
            float ratio,
            int color
    ) {
        int filledWidth = filledWidth(width, ratio);
        context.fill(x, y + 1, x + width, y + 9, TRACK_SOFT);
        context.fill(x, y + 1, x + filledWidth, y + 9, 0xFF000000 | color);
        if (filledWidth > 1) {
            context.fill(x + 1, y + 1, x + filledWidth, y + 2,
                    0xFF000000 | mix(color, 0xFFFFFF, 0.42F));
        }
        context.fill(x, y + 8, x + filledWidth, y + 9,
                0xFF000000 | mix(color, 0x000000, 0.42F));
    }

    private static void drawHairlineBar(
            DrawContext context,
            int x,
            int y,
            int width,
            float ratio,
            int color
    ) {
        context.fill(x + 1, y, x + width - 1, y + 1, FRAME);
        context.fill(x, y + 1, x + 1, y + 10, FRAME);
        context.fill(x + width - 1, y + 1, x + width, y + 10, FRAME);
        context.fill(x + 1, y + 10, x + width - 1, y + 11, FRAME);

        int innerWidth = width - 2;
        int filledWidth = filledWidth(innerWidth, ratio);
        context.fill(x + 1, y + 1, x + width - 1, y + 10, TRACK);
        context.fill(x + 1, y + 1, x + 1 + filledWidth, y + 10, 0xFF000000 | color);
        if (filledWidth > 1) {
            context.fill(x + 2, y + 1, x + 1 + filledWidth, y + 2,
                    0xFF000000 | mix(color, 0xFFFFFF, 0.42F));
        }
    }

    private static void drawFloatingBar(
            DrawContext context,
            int x,
            int y,
            int width,
            float ratio,
            int color
    ) {
        int filledWidth = filledWidth(width, ratio);
        context.fill(x, y + 4, x + width, y + 7, TRACK_SOFT);
        context.fill(x, y + 3, x + filledWidth, y + 8, 0xFF000000 | color);
        if (filledWidth > 1) {
            context.fill(x + 1, y + 3, x + filledWidth, y + 4,
                    0xFF000000 | mix(color, 0xFFFFFF, 0.42F));
        }
        context.fill(x, y + 7, x + filledWidth, y + 8,
                0xFF000000 | mix(color, 0x000000, 0.42F));
        if (filledWidth == 0) return;
        int capX = x + filledWidth - 1;
        context.fill(capX, y + 2, capX + 1, y + 9,
                0xFF000000 | mix(color, 0xFFFFFF, 0.32F));
    }

    private static void drawSilverBar(
            DrawContext context,
            int x,
            int y,
            int width,
            float ratio,
            int color
    ) {
        int innerWidth = width - 4;
        int filledWidth = filledWidth(innerWidth, ratio);
        context.fill(x + 2, y + 1, x + width - 2, y + 10, TRACK_SOFT);
        context.fill(x + 2, y + 1, x + 2 + filledWidth, y + 10, 0xFF000000 | color);
        if (filledWidth > 1) {
            context.fill(x + 3, y + 1, x + 2 + filledWidth, y + 2,
                    0xFF000000 | mix(color, 0xFFFFFF, 0.42F));
        }

        context.fill(x, y + 2, x + 1, y + 9, SILVER);
        context.fill(x + 1, y + 1, x + 2, y + 10, SILVER);
        context.fill(x + width - 2, y + 1, x + width - 1, y + 10, SILVER);
        context.fill(x + width - 1, y + 2, x + width, y + 9, SILVER);
        int centerX = x + width / 2;
        context.fill(centerX, y, centerX + 1, y + 2, SILVER);
        context.fill(centerX, y + 9, centerX + 1, y + 11, SILVER);
    }

    private static void drawRoundedFlatBar(
            DrawContext context,
            int x,
            int y,
            int width,
            float ratio,
            int color
    ) {
        int borderColor = mix(color, 0x090A0C, 0.58F);
        fillRounded(context, x, y, width, 11, 3, 0xFF000000 | borderColor);

        int innerX = x + 1;
        int innerY = y + 1;
        int innerWidth = width - 2;
        int innerHeight = 9;
        fillRounded(context, innerX, innerY, innerWidth, innerHeight, 2, alphaColor(0.2F, color));

        int filledWidth = filledWidth(innerWidth, ratio);
        if (filledWidth > 0) {
            fillRoundedClipped(
                    context,
                    innerX,
                    innerY,
                    innerWidth,
                    innerHeight,
                    2,
                    0xFF000000 | color,
                    innerX + filledWidth
            );
        }
    }

    private static int filledWidth(int width, float ratio) {
        int filledWidth = Math.round(width * ratio);
        return ratio > 0.0F ? Math.max(1, filledWidth) : 0;
    }

    private static void fillRounded(
            DrawContext context,
            int x,
            int y,
            int width,
            int height,
            int radius,
            int color
    ) {
        fillRoundedClipped(context, x, y, width, height, radius, color, x + width);
    }

    private static void fillRoundedClipped(
            DrawContext context,
            int x,
            int y,
            int width,
            int height,
            int radius,
            int color,
            int clipRight
    ) {
        int actualRadius = Math.min(radius, Math.min(width / 2, height / 2));
        for (int row = 0; row < height; row++) {
            int distanceFromEdge = Math.min(row, height - row - 1);
            int inset = 0;
            if (distanceFromEdge < actualRadius) {
                double vertical = actualRadius - distanceFromEdge - 0.5D;
                inset = (int) Math.ceil(actualRadius
                        - Math.sqrt(actualRadius * actualRadius - vertical * vertical));
            }
            int rowStart = x + inset;
            int rowEnd = Math.min(x + width - inset, clipRight);
            if (rowEnd > rowStart) {
                context.fill(rowStart, y + row, rowEnd, y + row + 1, color);
            }
        }
    }

    private static LowHealthMotion lowHealthMotion(RenderTickCounter tickCounter, float healthRatio) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (healthRatio <= 0 || healthRatio > LOW_HEALTH_THRESHOLD || client.world == null) {
            return LowHealthMotion.NONE;
        }

        double animationTick = client.world.getTime() + tickCounter.getTickProgress(false);
        long wholeTick = (long) Math.floor(animationTick);
        long cycle = Math.floorDiv(wholeTick, 60L);
        int cycleTick = (int) Math.floorMod(wholeTick, 60L);
        int eventStart = 8 + (int) Math.floorMod(cycle * 1_103_515_245L + 12_345L, 31L);
        int eventTick = cycleTick - eventStart;
        if (eventTick < 0 || eventTick >= 9) {
            return LowHealthMotion.NONE;
        }

        int intensity = healthRatio <= 0.1F ? 2 : 1;
        float dropProgress = eventTick < 2 ? -1.0F : (eventTick - 2) / 6.0F;
        return new LowHealthMotion(
                LOW_HEALTH_SHAKE_X[eventTick] * intensity,
                LOW_HEALTH_SHAKE_Y[eventTick],
                dropProgress
        );
    }

    private static void drawBloodDrop(
            DrawContext context,
            int x,
            int y,
            int width,
            float ratio,
            int color,
            float progress,
            RapidsConfig.VitalsBarStyle style
    ) {
        int inset = trackInset(style);
        if (style == RapidsConfig.VitalsBarStyle.A) {
            x += BADGE_WIDTH;
            width -= BADGE_WIDTH;
        }
        int innerWidth = width - inset * 2;
        int dropX = Math.clamp(
                x + inset + Math.round(innerWidth * ratio) - 1,
                x + inset,
                x + width - inset - 1
        );
        int dropY = y + style.height() + Math.round(progress * 4.0F);
        int alpha = Math.round((1.0F - progress * 0.35F) * 255.0F);
        context.fill(dropX, dropY, dropX + 1, dropY + 2, (alpha << 24) | color);
    }

    private static int mix(int first, int second, float weight) {
        float clamped = Math.clamp(weight, 0.0F, 1.0F);
        int red = Math.round(((first >> 16) & 0xFF) * (1.0F - clamped) + ((second >> 16) & 0xFF) * clamped);
        int green = Math.round(((first >> 8) & 0xFF) * (1.0F - clamped) + ((second >> 8) & 0xFF) * clamped);
        int blue = Math.round((first & 0xFF) * (1.0F - clamped) + (second & 0xFF) * clamped);
        return (red << 16) | (green << 8) | blue;
    }

    private static int alphaColor(float opacity, int rgb) {
        int alpha = Math.round(Math.clamp(opacity, 0.0F, 1.0F) * 255.0F);
        return (alpha << 24) | (rgb & 0xFFFFFF);
    }

    private record LowHealthMotion(int x, int y, float dropProgress) {
        private static final LowHealthMotion NONE = new LowHealthMotion(0, 0, -1.0F);
    }
}
