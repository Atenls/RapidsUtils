package com.atenls.rapidsutils.resources;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class KeycapsTest {
    @Test
    void allKeysHaveDistinctArtworkAndStableAdvancesWhenPressed() throws Exception {
        String keys = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ←↑↓→⎇⌃⇧↕␣⎋⇥↵";
        int[] widths = new int[keys.length()];
        for (String name : List.of("keycaps", "keycaps_pressed")) {
            String root = "/assets/rapidsutils/";
            try (var json = getClass().getResourceAsStream(root + "font/" + name + ".json");
                 var png = getClass().getResourceAsStream(root + "textures/font/" + name + ".png")) {
                assertNotNull(json);
                assertNotNull(png);
                var font = JsonParser.parseReader(new InputStreamReader(json, StandardCharsets.UTF_8))
                        .getAsJsonObject().getAsJsonArray("providers").get(0).getAsJsonObject();
                assertEquals("rapidsutils:font/" + name + ".png", font.get("file").getAsString());
                assertEquals(14, font.get("height").getAsInt());
                assertEquals(11, font.get("ascent").getAsInt());
                var image = ImageIO.read(png);
                var rows = font.getAsJsonArray("chars");
                assertEquals(rows.size() * 14, image.getHeight());
                var sprites = new HashSet<String>();
                for (int i = 0; i < keys.length(); i++) {
                    assertEquals(keys.charAt(i), rows.get(i / 8).getAsString().charAt(i % 8));
                    int cell = image.getWidth() / 8;
                    int occupied = 0;
                    StringBuilder pixels = new StringBuilder();
                    for (int y = 0; y < 14; y++) {
                        for (int x = 0; x < cell; x++) {
                            int pixel = image.getRGB(i % 8 * cell + x, i / 8 * 14 + y);
                            if (pixel >>> 24 != 0) occupied = Math.max(occupied, x + 1);
                            pixels.append((char) pixel);
                        }
                    }
                    assertTrue(sprites.add(pixels.toString()), "Duplicate key: " + keys.charAt(i));
                    assertTrue(occupied >= 13);
                    if (i < 40) assertEquals(13, occupied);
                    if (name.equals("keycaps")) widths[i] = occupied;
                    else assertEquals(widths[i], occupied, "Changed advance: " + keys.charAt(i));
                }
            }
        }
    }
}
