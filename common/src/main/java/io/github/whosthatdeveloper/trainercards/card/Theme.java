package io.github.whosthatdeveloper.trainercards.card;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A card theme, read from {@code assets/<namespace>/trainercards/themes/<name>.json} in any resource pack. Every field
 * is optional: a theme can set {@code "parent": "trainercards:midnight"} and change only what it wants. See the README
 * for the full list.
 */
public final class Theme {

    public final String id;
    public final String name;

    // Background
    public final List<Color> background;
    public final float backgroundAngle;
    @Nullable
    public final String backgroundTexture;
    public final String textureMode;
    public final float textureOpacity;
    @Nullable
    public final String overlayTexture;
    public final List<Pattern> patterns;
    public final float vignette;
    public final float grain;

    // Slot panels
    public final Color panel;
    public final Color panelBorder;
    public final int panelRadius;
    public final float glow;
    public final Color shadow;
    /** How strong the light outline round each model is, 0 to 1. */
    public final float rim;
    public final Color rimColor;

    // Text and accents
    public final Color text;
    public final Color textMuted;
    public final Color accent;
    public final Color accentText;
    public final Color shiny;
    public final Color male;
    public final Color female;
    public final float textShadow;

    // Card frame
    /** Darkens (or lightens) the top of the card behind the header text, fading out by the party grid. */
    public final Color headerScrim;
    /** The fill of the fact chips under the trainer name; null for the default. */
    @org.jetbrains.annotations.Nullable
    public final Color chip;

    public final Color frame;
    public final float frameWidth;

    public final Map<String, Color> typeColors;

    // Fonts: resource ids of TrueType files, or null for the built-in font.
    @Nullable
    public final String fontRegular;
    @Nullable
    public final String fontSemiBold;
    @Nullable
    public final String fontBold;
    @Nullable
    public final String fontHeavy;

    /** One decorative layer drawn over the background. */
    public record Pattern(String type, List<Color> colors, float opacity, float scale, long seed, float density) {

        public Color color() {
            return colors.isEmpty() ? Color.WHITE : colors.get(0);
        }
    }

    private Theme(String id, JsonObject j) {
        this.id = id;
        this.name = str(j, "name", id);
        JsonObject bg = obj(j, "background");
        this.background = colors(bg, "colors", List.of(hex("#141a33"), hex("#271a4d")));
        this.backgroundAngle = num(bg, "angle", 135);
        this.backgroundTexture = strOrNull(bg, "texture");
        this.textureMode = str(bg, "texture_mode", "cover").toLowerCase(Locale.ROOT);
        this.textureOpacity = num(bg, "texture_opacity", 1);
        this.overlayTexture = strOrNull(bg, "overlay");
        this.vignette = num(bg, "vignette", 0.35f);
        this.grain = num(bg, "grain", 0.05f);
        List<Pattern> patterns = new ArrayList<>();
        if (j.has("patterns") && j.get("patterns").isJsonArray()) {
            int i = 0;
            for (JsonElement e : j.getAsJsonArray("patterns")) {
                if (e.isJsonObject()) {
                    JsonObject p = e.getAsJsonObject();
                    patterns.add(new Pattern(str(p, "type", "none").toLowerCase(Locale.ROOT),
                            colors(p, "colors", List.of(color(p, "color", Color.WHITE))),
                            num(p, "opacity", 0.1f), num(p, "scale", 1), (long) num(p, "seed", 7 + i), num(p, "density", 1)));
                }
                i++;
            }
        }
        this.patterns = List.copyOf(patterns);

        JsonObject panel = obj(j, "panel");
        this.panel = color(panel, "color", hex("#ffffff14"));
        this.panelBorder = color(panel, "border", hex("#ffffff26"));
        this.panelRadius = (int) num(panel, "radius", 30);
        this.glow = num(panel, "glow", 0.55f);
        this.shadow = color(panel, "shadow", hex("#00000040"));

        JsonObject text = obj(j, "text");
        this.text = color(text, "primary", Color.WHITE);
        this.textMuted = color(text, "secondary", hex("#b9c0e8"));
        this.accent = color(text, "accent", hex("#ffcf5a"));
        this.accentText = color(text, "on_accent", hex("#1a1530"));
        this.shiny = color(text, "shiny", hex("#ffd45c"));
        this.male = color(text, "male", hex("#5aa9ff"));
        this.female = color(text, "female", hex("#ff6fae"));
        this.textShadow = num(text, "shadow", 0.35f);
        // On by default where the text is light, which means the panels are dark.
        this.rim = num(panel, "rim", luminance(this.text) > 0.5 ? 0.9f : 0);
        this.rimColor = color(panel, "rim_color", Color.WHITE);

        JsonObject header = obj(j, "header");
        this.headerScrim = color(header, "scrim", new Color(0, 0, 0, 0));
        this.chip = header.has("chip") ? color(header, "chip", null) : null;

        JsonObject frame = obj(j, "frame");
        this.frame = color(frame, "color", hex("#ffffff30"));
        this.frameWidth = num(frame, "width", 0);

        Map<String, Color> types = new HashMap<>(TypeColors.DEFAULTS);
        JsonObject tc = obj(j, "type_colors");
        for (Map.Entry<String, JsonElement> e : tc.entrySet()) {
            Color c = parseColor(e.getValue().getAsString());
            if (c != null) {
                types.put(e.getKey().toLowerCase(Locale.ROOT), c);
            }
        }
        this.typeColors = Map.copyOf(types);

        JsonObject fonts = obj(j, "fonts");
        this.fontRegular = strOrNull(fonts, "regular");
        this.fontSemiBold = strOrNull(fonts, "semibold");
        this.fontBold = strOrNull(fonts, "bold");
        this.fontHeavy = strOrNull(fonts, "heavy");
    }

    public static Theme parse(String id, JsonObject json) {
        return new Theme(id, json);
    }

    public Color typeColor(String typeId) {
        Color c = typeColors.get(typeId.toLowerCase(Locale.ROOT));
        return c != null ? c : TypeColors.fallback(typeId);
    }

    /** True if the background is light enough that dark text is wanted (used for small details). */
    private static double luminance(Color c) {
        return (0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue()) / 255;
    }

    public boolean isLight() {
        Color c = background.get(0);
        return (0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue()) > 160;
    }

    /** Copies {@code child} over {@code parent}, merging nested objects. Used for {@code "parent"}. */
    public static JsonObject merge(JsonObject parent, JsonObject child) {
        JsonObject out = parent.deepCopy();
        for (Map.Entry<String, JsonElement> e : child.entrySet()) {
            JsonElement mine = out.get(e.getKey());
            if (mine != null && mine.isJsonObject() && e.getValue().isJsonObject()) {
                out.add(e.getKey(), merge(mine.getAsJsonObject(), e.getValue().getAsJsonObject()));
            } else {
                out.add(e.getKey(), e.getValue().deepCopy());
            }
        }
        return out;
    }

    // JSON helpers

    private static JsonObject obj(JsonObject j, String key) {
        return j.has(key) && j.get(key).isJsonObject() ? j.getAsJsonObject(key) : new JsonObject();
    }

    private static String str(JsonObject j, String key, String fallback) {
        String s = strOrNull(j, key);
        return s != null ? s : fallback;
    }

    @Nullable
    private static String strOrNull(JsonObject j, String key) {
        return j.has(key) && j.get(key).isJsonPrimitive() && !j.get(key).getAsString().isBlank() ? j.get(key).getAsString() : null;
    }

    private static float num(JsonObject j, String key, float fallback) {
        try {
            return j.has(key) && j.get(key).isJsonPrimitive() ? j.get(key).getAsFloat() : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static Color color(JsonObject j, String key, Color fallback) {
        Color c = j.has(key) && j.get(key).isJsonPrimitive() ? parseColor(j.get(key).getAsString()) : null;
        return c != null ? c : fallback;
    }

    private static List<Color> colors(JsonObject j, String key, List<Color> fallback) {
        if (!j.has(key) || !j.get(key).isJsonArray()) {
            return fallback;
        }
        JsonArray arr = j.getAsJsonArray(key);
        List<Color> out = new ArrayList<>();
        for (JsonElement e : arr) {
            Color c = e.isJsonPrimitive() ? parseColor(e.getAsString()) : null;
            if (c != null) {
                out.add(c);
            }
        }
        return out.isEmpty() ? fallback : List.copyOf(out);
    }

    /** {@code #rgb}, {@code #rrggbb} or {@code #rrggbbaa}. */
    @Nullable
    public static Color parseColor(String s) {
        s = s.trim();
        if (s.startsWith("#")) {
            s = s.substring(1);
        }
        try {
            if (s.length() == 3) {
                s = "" + s.charAt(0) + s.charAt(0) + s.charAt(1) + s.charAt(1) + s.charAt(2) + s.charAt(2);
            }
            if (s.length() == 6) {
                return new Color(Integer.parseInt(s, 16));
            }
            if (s.length() == 8) {
                long v = Long.parseLong(s, 16);
                return new Color((int) (v >> 24) & 255, (int) (v >> 16) & 255, (int) (v >> 8) & 255, (int) v & 255);
            }
        } catch (NumberFormatException ignored) {
        }
        return null;
    }

    static Color hex(String s) {
        Color c = parseColor(s);
        return c != null ? c : Color.MAGENTA;
    }
}
