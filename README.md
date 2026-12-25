# RapidsUtils
## Cross-server player opacity

On Paper servers using RapidsGhostPlayers, open Mod Menu → RapidsUtils → 跨服玩家. The four opacity sliders cover the body (45%), armor and cape (45%), held items (55%) and name (75%). Each accepts 5–100%. Disabling the effect restores vanilla rendering. The same values are stored in the ghostPlayers object in config/rapidsutils.json as enabled, opacity, equipmentOpacity, heldItemOpacity and nameTagOpacity (fractions).

The optional rapids:ghosts play payload uses version byte 1 followed by operation 0 (clear), 1 (add) or 2 (remove). Add/remove append a big-endian int entity ID and the two UUID longs. Only a matching remote player already in the client world can be marked. Unload, world change and disconnect clear the relevant markers. Semi-transparent armor and regular held items suppress glint. Specialized renderers and Fabric mesh items may retain their original appearance.

RapidsUtils is a client-only Fabric mod for Minecraft 1.21.11. It receives UTF-8 JSON sent by a Bukkit/Paper server on the `rapidsclientdata:data` and `rapidsclientdata:player` plugin messaging channels and presents server-controlled data in the HUD.

The receiver is registered before the client connects. Fabric advertises the registered play channel to the server through Minecraft's channel registration payload after join, so Bukkit can detect the listener without Fabric or RapidsUtils on the server.

## Requirements

- Minecraft 1.21.11
- Fabric Loader 0.19.3 or newer
- Fabric API 0.141.4+1.21.11 or newer
- Java 21

The server does not need Fabric or this mod. It only needs to send the documented Bukkit plugin message payload.

When the server advertises the incoming Plugin Messaging channel `rapidsclientdata:version`, the client sends its mod version once per backend-server join. A Velocity-style switch produces another Game Join without disconnecting the client, so the version is reported again to the new backend. Registration may arrive before or after the world change and Game Join; either order results in one report, while ordinary dimension changes do not trigger another report. The message body is the raw UTF-8 version string, currently `20261226-0038`.

## Equipment skill cooldowns

With ZeroAttribute, a cyan overlay fills the entire 16×16 DPIM item slot and recedes counterclockwise from twelve o'clock.
It follows the item's UID across hotbar and local inventory slots. Toggle 技能冷却 in settings
(`skillCooldowns`). Vanilla cooldowns and item tinting remain independent.

The optional S2C channel `rapidsclientdata:skill_cooldowns` carries binary full snapshots.
Each starts with version 1 and a count (both unsigned bytes, at most 64 entries). Each entry
contains the 16-byte UUID, total ticks and remaining ticks (two positive big-endian int32
values). A zero count clears all overlays. Invalid packets are ignored. The HUD estimates
elapsed time at 20 TPS and accepts corrections from ZA. World changes and disconnect clear state.

## Wire protocol

The complete plugin message body is one UTF-8 JSON document:

```json
{
  "version": 1,
  "topic": "dungeon",
  "sequence": 42,
  "full": true,
  "duration": 60,
  "index": 5,
  "x": 160,
  "y": 90,
  "opacity": 0.75,
  "fadeIn": 5,
  "fadeOut": 15,
  "data": {
    "floor": "§bFrozen Vault",
    "wave": 3,
    "party": ["§aAtenls", "§7PlayerTwo"]
  }
}
```

GuoScript sends the base shape from `sendClientData(player, topic, data, duration, index)` and `broadcastClientData(topic, data, duration, index)`. The original seven outer keys remain required. The optional `x`, `y`, `opacity`, `fadeIn`, and `fadeOut` keys may be omitted or set to `null`.

- `version` must currently be `1`.
- `topic` identifies an independently displayed data group.
- `sequence` must increase within a topic. Duplicate or older snapshots are ignored.
- `full` must currently be `true`.
- `duration` and `index` are preserved as immutable JSON values. A numeric `duration` is the HUD lifetime in client ticks. `null` falls back to the topic's client-side `displaySeconds`; `-1` keeps the topic visible until it is replaced, removed, or the connection is cleared. Other non-numeric values use the same fallback behavior as `null`.
- A numeric `index` orders HUD panels from lowest to highest. `null` and other non-numeric values fall back to the topic's client-side `index`; custom topics default to `10`. Equal indexes retain the topics' stable first-seen order.
- Numeric `x` and `y` values specify the center of that topic's panel, not its top-left corner. A floating-point value from `0` inclusive to `1` exclusive is a fraction of the scaled screen size, so `x: 0.5, y: 0.5` places the panel at screen center. Other numbers are scaled HUD pixel coordinates. Either axis may be supplied independently. An omitted, `null`, or non-numeric axis keeps the normal client-side position for that axis. A topic with a server-provided `y` is positioned independently and does not consume space in the normal vertical stack.
- Numeric `opacity` overrides the topic panel background opacity. Values are clamped to `0.0` through `1.0`; omitted, `null`, and non-numeric values use the client's configured background opacity.
- Numeric non-negative `fadeIn` and `fadeOut` values control the panel animation in client ticks. They default to `5` and `15`; `0` disables that phase. Fade-in starts only when a topic first becomes active, while later snapshots for the same active topic update its content and expiration without restarting the animation. Fade-out starts after the latest snapshot's `duration` expires. Once the fade-out completes, a later snapshot for that topic starts a new fade-in.
- Completed topics are expired on client ticks even when the HUD is disabled, hidden with F1, or cannot fit on screen. A new snapshot arriving after the old fade-out completes also starts a new fade-in before the next cleanup tick. Updates during an unfinished fade-out retain the original fade-in start. Client fallback durations are read from the current topic configuration for both rendering and expiry.
- `data` may be any JSON object, array, string, number, boolean, or null. `null` and an empty object `{}` are removal messages for that topic. Their sequence is retained, so an older packet cannot restore removed data.

Malformed messages, unsupported versions, partial updates, and stale sequences are ignored. Topic snapshots and sequence baselines are cleared when the client world changes or the connection closes. Clearing on a world change allows a Velocity/Bungee-style backend switch to accept the new server's sequence range even though the client remains connected to the proxy. Legacy Minecraft colors (`§0`-`§f`), `§r`, and `§x§R§R§G§G§B§B` colors in string values are displayed directly. Templates also support RGB colors in the form `&#rrggbb`.

Numeric envelope control fields (`version`, `sequence`, `duration`, `index`, `x`, `y`, `opacity`, `fadeIn`, and `fadeOut`) are validated before a snapshot is accepted. Each number may contain at most 256 characters and 128 significant digits, with a decimal scale between -128 and 128 inclusive (scale is fractional digits minus the exponent). Out-of-range numbers reject the entire message and preserve the last valid snapshot and sequence. Existing null/non-numeric fallback rules remain unchanged. These arithmetic limits do not truncate arbitrary `data` values or template text.

At most 1,024 distinct topic IDs are tracked between world changes or disconnects. Deleted and expired topics still occupy a slot to retain their sequence baselines, including IDs first seen in a removal message. Once full, messages for new IDs are ignored and a debug log records the capacity rejection; existing IDs can still be updated, removed, or reactivated with a newer sequence. No existing topic or sequence baseline is evicted to make room. World changes and disconnects clear both the data and capacity accounting. Servers should reuse fixed business topic IDs rather than generate a new ID for each event.

## Player vitals override

The `rapidsclientdata:player` message body is a separate UTF-8 JSON document containing all six numeric fields:

```json
{
  "health": 72.5,
  "health_max": 100,
  "health_regen": 2.25,
  "mana": 48,
  "mana_max": 80,
  "mana_regen": 3
}
```

The first valid message activates the player-vitals override. While active, the vanilla health row is suppressed and the health and mana bars share one 182-pixel-wide row in the vanilla health and hunger row position. Each bar occupies roughly 40% of that row: health is aligned left and mana is aligned right.

Select a style in Mod Menu or set `vitalsBarStyle` in `config/rapidsutils.json`. The default **A** uses an 11-pixel beveled frame with a heart on the left and a four-pointed mana star on the right. The icons sit outside the measured fill. **B** uses a hairline frame, **C** floats over a narrow track, **D** uses a rounded flat fill, and **E** adds silver end caps. **F** retains the previous nine-pixel misted glass and smooth font.

Styles A–E use 5×7 numerals and smaller five-pixel suffixes with a one-pixel burgundy or navy outline, aligned to whole GUI pixels. Oversized values switch to scientific notation. Run `java tools/GenerateVitalsPixels.java` to regenerate the pixel font and icons.

Values and fill update immediately. Mana labels round to the nearest integer (half up) while the bar uses the full server value. Lost health stays pale red for 300 ms and recedes over 320 ms. Spent mana recedes in light blue over 260 ms. New health flashes green for 420 ms. Style A pulses the heart and frame below or at 25% health, faster at 10%. Zero health disables the warning.

Health shifts from dark red to bright red as it fills. Mana stays blue. At 25% health or below, the health bar occasionally performs a short pixel shake and drops a small blood pixel from the current fill edge.

Style F values use a dedicated smooth renderer with [Roboto Mono](https://github.com/googlefonts/RobotoMono) Medium (weight 500), subset to printable ASCII as **Rapids Vitals**. The font and derived atlases remain under SIL OFL 1.1; see the bundled `assets/rapidsutils/font/ofl_roboto_mono.txt`. Digits and letters use six-pixel monospaced advances, with a compact 2.5-pixel decimal point, and approximately seven GUI pixels of visible height. Style F centers the cap area without a shadow.

The renderer bypasses Minecraft's nearest-sampled font atlas. A retained 16x master (112-pixel cap height) supplies area-filtered atlases for GUI scales 1 through 8; higher scales use the 16x atlas. Glyphs are drawn at HUD size using linear texture sampling and coverage alpha, with origins aligned to physical pixels. Transparent texels retain white RGB to prevent dark fringes. The same metrics apply at every density, so changing GUI scale does not alter the bar layout. This improves small text antialiasing; GUI scale 1 still has only seven physical pixels of cap height. Other HUD text and the Force Unicode Font option are unaffected. No extra resource pack or setting is required. Texture resources reload normally with F3+T; layout metrics are bundled with the mod.

Rebuild the static font and atlases with `python tools/generate_vitals_font.py path/to/RobotoMono-variable.ttf` (fonttools 4.64.0 and Pillow 12.3.0). The script verifies the reviewed upstream variable-font revision and produces the bundled static TTF plus atlases; the HUD uses the prefiltered textures rather than the vanilla font provider.

Only the rounded and compacted current value is drawn in each bar. Maximum and regeneration values remain part of the required payload and still determine fill ratios where applicable, but are no longer rendered as text.

All six keys are required and must be JSON numbers. Invalid messages are ignored without replacing the last valid snapshot. The override is cleared on a client-world change or disconnect, so the vanilla health row returns until another valid `rapidsclientdata:player` message arrives.

All six player-vitals numbers use the same character, precision, and scale limits as numeric envelope control fields, preventing extreme exponents from reaching ratio calculations or value formatting.

## Hotbar and experience

Choose **快捷栏** in Mod Menu and save, or set `hotbarStyle` in `config/rapidsutils.json` independently of `vitalsBarStyle`. Missing or unknown styles default to **A**.

- **A · 三层** places a continuous gold experience track between the vitals and the hotbar.
- **B · 嵌入** uses the bottom edge of the hotbar for experience.
- **C · 徽章** fills two mirrored tracks from the outside toward the central crest.

When server vitals are active, positive experience levels appear between health and mana. Without vitals, the vanilla level stays in place. The hotbar and offhand frames retain vanilla item positions. Locator and mount jump bars keep their normal rendering.

## HUD and configuration

The HUD starts at a configurable scaled-screen margin of 5 pixels by default, follows the normal F1 HUD visibility condition, and computes each topic panel independently from its visible content. The hidden topic `hidden_notification` is anchored to the bottom-right corner using that same screen margin while keeping its text left-aligned. Press `H` in game to toggle the HUD; the key can be rebound in Minecraft's Controls screen and the new state is saved immediately. When the server sends `duration: null`, a topic is shown for its configured `displaySeconds` (three seconds by default). A numeric server duration overrides that fallback and is measured in client ticks. Topics without a configured template use the generic recursive JSON display.

The whole panel, including its background and text, fades as one unit. Rounded backgrounds are drawn as non-overlapping horizontal spans, so translucent pixels are blended only once. Nested data, collection length, string length, wrapping, and screen height are bounded to keep the display readable.

All topic snapshots retain replacement semantics. Only ordinary strings queued through GuoScript's `sendClientNotification` are stacked, on the server before it builds `hidden_notification.display`: equal complete strings share their first position and append a gray ` (x<n>)` when repeated. Each occurrence keeps its own 60-tick lifetime; numeric and item notifications keep their existing aggregation behavior. The client does not count received snapshots.

On first launch the mod creates `config/rapidsutils.json`. The built-in `dungeon`, `mastery`, `update`, and `reload` topics keep their existing fallback durations and indexes, but are hidden from configuration and always render with the hard-coded `{display}{extraData}` template.

Server topics whose IDs start with `hidden_`, such as `hidden_test`, are also hidden from configuration and always render with the hard-coded `{display}` template. Their client fallback duration and index remain the generic 3 seconds and 10 when the server omits those values.

```json
{
  "enabled": true,
  "margin": 5,
  "backgroundOpacity": 0.6,
  "maxWidth": 300,
  "vitalsBarStyle": "A",
  "topics": {}
}
```

Template variables use `{variable}` syntax. `{rhombus}` is built in and renders `◆`. Every top-level `data` key is available directly, such as `{dungeonDisplay}`; nested object values can also be addressed as `{parent.child}`. Variables that are not present in the received `data` are replaced with an empty string.

No configuration library is required. If optional Mod Menu 17.0.0 is installed, open RapidsUtils from the Mods screen to edit global HUD options, cycle the player-vitals bar style, open a topic to edit its fallback display duration, fallback sort index, and multiline template together, or use **Add topic** to create another client-side topic definition. The JSON file remains directly editable without Mod Menu.

The client reuses sorted topics and laid-out rows while the relevant snapshots, text resources, available space and templates are unchanged. The server still controls coordinates and timing. Vitals cache the last formatted value per bar. Equipment comparisons cache only the current hovered pair and rebuild on item, filter, width or resource changes.

## Inline keycaps

Use `Keycaps.key('V', pressed)` in client text. It selects the normal or depressed pixel art without changing the surrounding font. Draw the text three pixels down in a 14 GUI-pixel row. The equipment comparison footer uses this for V and G. Holding V changes its appearance without shifting the label.

Minecraft text components can also use the bundled fonts `rapidsutils:keycaps` and `rapidsutils:keycaps_pressed`, e.g. `{"text":"V","font":"rapidsutils:keycaps","color":"white","shadow_color":0}`. Scope the font to the key only. It accepts uppercase A–Z, 0–9, ← ↑ ↓ → and these symbols:

| Character | ⎇ | ⌃ | ⇧ | ↕ | ␣ | ⎋ | ⇥ | ↵ |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Label | Alt | Ctrl | Shift | scroll | Space | Esc | Tab | Enter |

A literal space separates keys. Plain strings in server HUD templates retain the existing formatting rules. Regenerate both font providers and textures with `java -Dfile.encoding=UTF-8 tools/GenerateKeycaps.java`.

## Equipment comparison

Hover a DPItemManager equipment item in your own inventory slots to see a comparison panel alongside the original tooltip. This also works for your inventory slots while a container is open. Container contents, server menu icons, and creative catalog entries do not trigger comparisons. The feature is enabled by default and can be toggled independently of the HUD in Mod Menu, or with `equipmentComparison` in `config/rapidsutils.json`.

Armor compares against the matching head/chest/legs/feet slot; shields compare against the off hand. Swords, axes, spears, bows, crossbows, tridents, maces, and custom items with a nonblank DPIM `tags.weapon-type` compare against the main hand. Hovering the actual equipped item does not compare it to itself. An empty equipment slot contributes zero; non-DPIM equipment contributes zero DPIM attributes and is identified as such in the panel.

Changed rows show **equipped → hovered (difference)**. The panel groups gains, losses and mixed ranges. Hold **V** to include unchanged attributes or **G** to temporarily hide the comparison. These are momentary key checks and do not cancel other key bindings. The header shows quality changes and set transitions (equipped → hovered, with None for missing sets) using `tags.sets` with a `set_id` fallback, without guessing server-side thresholds or bonuses. Base attributes and every affix's attributes, including socketed runes, are added together from `minecraft:custom_data.PublicBukkitValues` (`dpitemmanager:attrs` / `dpitemmanager:affixes`). No Lore parsing is involved. Raw and percentage attribute channels remain separate, and percentage channels use `min`, matching DPIM's aggregation. Green indicates improvement and red indicates loss; mixed ranges use amber and unchanged values use gray. `MANA_USE`, for example, uses the lower-is-better direction from the display configuration. Both sides' set bonuses are excluded, including any attribute explicitly marked with source `SET`. This is an item attribute comparison, rather than a forecast of final damage, player attribute caps, or eligibility restrictions.

Comparison rows omit item level, grade, enhancement, durability and progression counts. Slot badges are unaffected. Added restrictions use + and removed restrictions use −. The factory flags `no-enhance`, `no-levelup`, `no-attrup`, `no-reforge`, `no-dissociate` and `no-element-convert` use key presence, matching DPEquipmentFactory. Without a comparison panel, the mod adds no extra data or restrictions to the original lore.

DPIM item titles are centered without the leading ▌ marker. Lore keeps its original formatting. Both panels share the native tooltip background and respect custom tooltip styles. Comparison content has a four-pixel left inset. Panels keep a 12-pixel gap side by side and stack vertically when the pair does not fit. Long comparison rows wrap. Only an individual primary tooltip wider than the usable screen is scaled to fit. Overheight panels are clipped inside native-style backgrounds instead of scaled down. While hovering the equipment, hold **Alt** and use the mouse wheel to scroll both panels; each stops at its own bottom. Add **Shift** to scroll just the primary tooltip, or **Ctrl** for just the comparison. Small shaded chevrons with tapered rules in the upper/lower background padding indicate hidden content in that direction. Scroll position resets when hovering a different slot, changing either item, or closing the screen. Wheel input is intercepted only for a displayed, overflowing comparison with Alt held, before malilib dispatches Item Scroller's inventory actions. This gesture remains consumed at the scroll limits to prevent accidental item movement. Vanilla discrete scrolling and wheel sensitivity are respected. Shift + wheel, ordinary tooltips, non-overflowing comparisons, other screens, and unmodified wheel gestures retain their existing behavior. Item Scroller and malilib are not required dependencies.

Attribute names, icons, units, colors (the first color for a gradient), percentage formatting, and better-value direction are bundled from DPItemManager's `attribute-display.yml` as `assets/rapidsutils/equipment_attributes.json`. This is a bundled configuration snapshot, not automatic synchronization with a server. Unknown keys fall back to the PDC display name/key. After changing server display definitions, rebuild this snapshot or add per-key overrides in `config/rapidsutils-equipment-attributes.json`, then restart the client:

```json
{
  "MANA_USE": {
    "name": "法力消耗",
    "icon": "⚶ ",
    "suffix": " P/t",
    "color": 13672544,
    "percent": false,
    "lowerIsBetter": true
  }
}
```

`tools/ExportEquipmentAttributes.java` regenerates the snapshot using Java 21 with Gson and SnakeYAML on the classpath; these are exporter dependencies only and are not added to the mod:

```powershell
& "$env:JAVA_HOME/bin/java.exe" --class-path "$gsonJar;$snakeYamlJar" `
  tools/ExportEquipmentAttributes.java ../DPItemManager/src/main/resources/attribute-display.yml `
  src/main/resources/assets/rapidsutils/equipment_attributes.json
```

The server must preserve the DPIM PDC in the item data it sends to the client. Malformed managed items are skipped rather than compared using partial attribute totals.

## Item slot tint

Inventory and container slots show a darkened, soft-edged circle behind equipment and materials. Only items with a valid JSON object in `minecraft:custom_data.PublicBukkitValues["dpitemmanager:tags"]` are eligible, including an empty `{}`. Items without tags, empty slots, and malformed tags are skipped, even if their names are colored. The in-world hotbar and dragged cursor stack are not tinted.

The color first resolves `tags.quality-name*`, then `tags.quality-name`, against the bundled snapshot of DPItemManager's `quality-display.yml` **quality-color** values. Unknown or missing qualities fall back to the first explicit color in the item name, supporting styled Minecraft text, `&#RRGGBB`, `§x§R§R§G§G§B§B`, and legacy `&` / `§` colors. For example, `&#EE77EE▌ &#CC80CC强化保护石` uses `#EE77EE`. Eligible items without a name color remain untinted.

卓越 and higher qualities have pixel corners. 史诗, 传奇 and 神话 also pulse. The server's `quality-highlight` color takes priority for the corners. A positive `enhance-level` adds a colored number at the upper left (99+ above 99). An active DPIM `bind` tag shows a gold padlock. Otherwise a blocked market tag (`antimarket`, `禁止交易`, `灵魂牵引`, `秘钥`) shows a red no-entry symbol. Valid `durability` and `max-durability` add a thin strip below native durability or above a stack count. Regenerate the digits with `java tools/GenerateSlotBadges.java`. A net gain of a managed item (ID and UID) highlights its inventory slot in gold for up to three seconds. Inventory totals include the cursor to ignore ordinary moves and splits. All effects follow the existing slot tint toggle and zero-opacity cutoff.

The darkened circle has a 16 GUI-pixel diameter, centered behind the 16-pixel item, with 0% transparency at the center and a smooth radial transition to 65% transparency at the edge by default. Mod Menu provides an independent **物品染色** toggle and a **染色外缘不透明度** slider (0–100%, default 35%; zero disables the tint). Save to apply changes without restarting the client. The center remains fully opaque while the outer edge is adjustable. In `config/rapidsutils.json`, `itemSlotTint` defaults to `true`, and `itemSlotTintOpacity` stores the **outer-edge opacity**, defaulting to `0.35` (range `0`–`1`). The previous default of `0.5` is migrated once to `0.35`; other existing values are preserved, and saved slider choices are retained. Missing fields in older configurations use these defaults. These settings do not depend on the HUD or equipment-comparison toggles.

Server palette changes are not automatically synchronized. Override specific qualities in `config/rapidsutils-quality-colors.json` and restart the client; omitted qualities retain their bundled colors:

```json
{
  "史诗": "#CC80CC",
  "传奇": "#FFAA00"
}
```

All slot tints are drawn before any slot items to keep icons above the tint. Each tint uses a circular base and radial center overlay (two textured quads per eligible slot), with bounded caches for tag parsing and name colors. `tools/GenerateSlotTintTexture.java` regenerates both grayscale masks using only Java 21:

```powershell
& "$env:JAVA_HOME/bin/java.exe" tools/GenerateSlotTintTexture.java src/main/resources/assets/rapidsutils/textures/gui/item_slot_tint.png
```

## Build

On Windows:

```powershell
$env:JAVA_HOME = 'D:\MC\jdk-21.0.10'
.\gradlew.bat build
```

The remapped client mod is written to `build/libs/rapidsutils-20261226-0038.jar`.

### GitHub Actions

The [Build workflow](.github/workflows/build.yml) runs on pushes to `master`, pull requests targeting `master`, and manual dispatches. It uses Java 21 and the committed Gradle Wrapper to run `build`, including unit tests and the remapped client JAR. Gradle dependencies are cached between runs; no custom secrets are required.

After pushing the workflow to GitHub, open **Actions → Build → a successful run → Artifacts** and download `rapidsutils-<commit SHA>`. Extract the ZIP and put the contained JAR in the client's `mods` directory. Source and development JARs are excluded. Build artifacts are retained for 30 days, and test reports for 14 days (also uploaded after test failures when available).

To build manually, open **Actions → Build → Run workflow**. The workflow must be present on the default branch for this button to appear. Artifacts belong to individual workflow runs; this workflow does not publish GitHub Releases.

### Menu scrolling
Hover a RapidsDeluxeMenus scroll-enabled item and scroll up for previous or down for next. Alt, Shift and Ctrl keep their normal behavior. Requires the server channel rapids:menu_scroll and a nonzero rapidsdeluxemenus:scroll LONG in the item PDC. Marked slots consume unmodified wheel input before Item Scroller and Mouse Tweaks. If the channel is unavailable, the client drops the gesture and logs a warning once per screen to prevent an unintended click. The 11-byte request carries version 1, a big-endian session long, an unsigned raw slot byte and a signed step byte (-1/+1).
