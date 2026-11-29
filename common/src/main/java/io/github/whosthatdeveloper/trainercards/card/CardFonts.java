package io.github.whosthatdeveloper.trainercards.card;

import org.jetbrains.annotations.Nullable;

import java.awt.Font;
import java.awt.font.TextAttribute;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.function.Function;

/** The four weights a card uses. Text a font can't show (CJK nicknames, say) falls back to the system's sans-serif. */
public final class CardFonts {

    public enum Weight { REGULAR, SEMIBOLD, BOLD, HEAVY }

    private final Font regular;
    private final Font semiBold;
    private final Font bold;
    private final Font heavy;

    public CardFonts(Font regular, Font semiBold, Font bold, Font heavy) {
        this.regular = regular;
        this.semiBold = semiBold;
        this.bold = bold;
        this.heavy = heavy;
    }

    /**
     * Loads the theme's fonts, falling back to the built-in ones for any it doesn't set or that won't load.
     *
     * @param open opens a resource by id ({@code namespace:path}), or returns null if there is none
     */
    public static CardFonts load(Theme theme, Function<String, @Nullable InputStream> open, CardFonts builtIn) {
        return new CardFonts(
                load(theme.fontRegular, open, builtIn.regular),
                load(theme.fontSemiBold, open, builtIn.semiBold),
                load(theme.fontBold, open, builtIn.bold),
                load(theme.fontHeavy, open, builtIn.heavy));
    }

    private static Font load(@Nullable String id, Function<String, @Nullable InputStream> open, Font fallback) {
        if (id == null) {
            return fallback;
        }
        try (InputStream in = open.apply(id)) {
            return in != null ? Font.createFont(Font.TRUETYPE_FONT, in) : fallback;
        } catch (IOException | java.awt.FontFormatException e) {
            return fallback;
        }
    }

    public static Font read(InputStream in) throws IOException {
        try (in) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (java.awt.FontFormatException e) {
            throw new IOException(e);
        }
    }

    public Font get(Weight weight, float size) {
        Font base = switch (weight) {
            case REGULAR -> regular;
            case SEMIBOLD -> semiBold;
            case BOLD -> bold;
            case HEAVY -> heavy;
        };
        return base.deriveFont(size);
    }

    public Font get(Weight weight, float size, float tracking) {
        return get(weight, size).deriveFont(Map.of(TextAttribute.TRACKING, tracking));
    }

    /** {@code font} if it can show all of {@code text}, else a system font of the same size and weight. */
    public static Font forText(Font font, String text) {
        if (font.canDisplayUpTo(text) == -1) {
            return font;
        }
        boolean heavy = font.getFontName().toLowerCase().contains("bold");
        return new Font(Font.SANS_SERIF, heavy ? Font.BOLD : Font.PLAIN, Math.round(font.getSize2D()))
                .deriveFont(font.getSize2D());
    }
}
