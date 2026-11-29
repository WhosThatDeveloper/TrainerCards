package io.github.whosthatdeveloper.trainercards.card;

import java.awt.Color;
import java.util.Locale;
import java.util.Map;

/** The default chip colour for each type. Themes can override any of them with {@code "type_colors"}. */
public final class TypeColors {

    public static final Map<String, Color> DEFAULTS = Map.ofEntries(
            Map.entry("normal", new Color(0x9fa19f)),
            Map.entry("fire", new Color(0xf0702a)),
            Map.entry("water", new Color(0x3d8cf0)),
            Map.entry("electric", new Color(0xf2c41b)),
            Map.entry("grass", new Color(0x4fae3c)),
            Map.entry("ice", new Color(0x47c8e6)),
            Map.entry("fighting", new Color(0xe0802a)),
            Map.entry("poison", new Color(0x9548c9)),
            Map.entry("ground", new Color(0xa8733a)),
            Map.entry("flying", new Color(0x84b4ec)),
            Map.entry("psychic", new Color(0xec4f82)),
            Map.entry("bug", new Color(0x95a523)),
            Map.entry("rock", new Color(0xafa77f)),
            Map.entry("ghost", new Color(0x6f4a9c)),
            Map.entry("dragon", new Color(0x5465e0)),
            Map.entry("dark", new Color(0x56463f)),
            Map.entry("steel", new Color(0x5fa2be)),
            Map.entry("fairy", new Color(0xec78e8)),
            Map.entry("stellar", new Color(0x44a3c7))
    );

    private TypeColors() {
    }

    /** A stable colour for a type this table doesn't know, such as one added by a datapack. */
    public static Color fallback(String id) {
        float hue = (Math.abs(id.toLowerCase(Locale.ROOT).hashCode()) % 360) / 360f;
        return Color.getHSBColor(hue, 0.55f, 0.8f);
    }
}
