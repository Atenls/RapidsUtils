package com.atenls.rapidsutils.equipment;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.util.HashSet;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ItemFeaturesTest {
    private final SlotTintColors colors = SlotTintColors.empty();

    @Test
    void parsesNumericStringsAndServerColors() {
        var features = colors.resolve("""
                {"attr-level":"60","grade-name":"&6Fine","grade-color":"#EEDDAA",
                 "quality-highlight":"&#EE77EE","enhance-level":"12","level-up-count":4,
                 "reroll-count":"3.0","element-convert-count":"2","durability":"7","max-durability":35}
                """).features();
        assertEquals(60, features.level());
        assertEquals("Fine", features.grade());
        assertEquals(0xEEDDAA, features.gradeColor().orElseThrow());
        assertEquals(0xEE77EE, features.highlight().orElseThrow());
        assertEquals(12, features.enhancement());
        assertEquals(4, features.upgrades());
        assertEquals(3, features.rerolls());
        assertEquals(2, features.conversions());
        assertEquals(.2F, features.fraction());
        assertEquals(0xFF665F, features.durabilityColor());
    }

    @Test
    void separatesMarketAndBindingAndUsesFactoryKeyPresence() {
        var item = colors.resolve("""
                {"antimarket":true,"no-enhance":false,"no-levelup":true,"no-attrup":1,
                 "no-reforge":"true","no-dissociate":true,"no-element-convert":true}
                """);
        assertFalse(item.bound());
        assertTrue(item.features().marketBlocked());
        assertEquals(List.of("no-enhance", "no-levelup", "no-attrup", "no-reforge", "no-dissociate",
                "no-element-convert"), item.features().restrictions());
        assertTrue(colors.resolve("{\"bind\":true}").bound());
        assertTrue(colors.resolve("{\"AntiMarket\":false}").features().marketBlocked());
    }

    @Test
    void ignoresInvalidValuesAndClampsDurabilityWithoutLosingOtherTags() {
        var item = colors.resolve("""
                {"durability":-1,"max-durability":0,"attr-level":"%lv%","enhance-level":1e9999,
                 "grade-name":"%grade%","reroll-count":2.5,"bind":true}
                """);
        assertTrue(item.bound());
        assertFalse(item.features().hasProgress(true));
        assertEquals(1F, colors.resolve("{\"durability\":12,\"max-durability\":10}").features().fraction());
        assertTrue(colors.resolve("{\"durability\":0,\"max-durability\":10}").features().hasDurability());
    }

    @Test
    void countsAloneDoNotCreateAnEmptyComparisonPanelByDefault() {
        var counts = colors.resolve("""
                {"level-up-count":3,"reroll-count":1,"element-convert-count":2}
                """).features();
        assertFalse(counts.hasProgress(false));
        assertTrue(counts.hasProgress(true));
        assertTrue(colors.resolve("{\"enhance-level\":12}").features().hasProgress(false));
    }

    @Test
    void badgeAtlasHasTenDifferentDigitsAndAPlus() throws Exception {
        try (var stream = getClass().getResourceAsStream("/assets/rapidsutils/textures/gui/enhancement.png")) {
            assertNotNull(stream);
            var atlas = ImageIO.read(stream);
            assertEquals(33, atlas.getWidth());
            assertEquals(5, atlas.getHeight());
            var masks = new HashSet<Integer>();
            for (int i = 0; i < 11; i++) {
                int mask = 0;
                for (int y = 0; y < 5; y++) {
                    for (int x = 0; x < 3; x++) {
                        mask = mask * 2 + (atlas.getRGB(3 * i + x, y) >>> 31);
                    }
                }
                assertNotEquals(0, mask);
                assertTrue(masks.add(mask));
            }
        }
    }
}
