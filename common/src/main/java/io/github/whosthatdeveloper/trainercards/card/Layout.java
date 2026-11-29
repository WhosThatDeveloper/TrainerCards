package io.github.whosthatdeveloper.trainercards.card;

import java.util.Locale;

/** The card's shape. Landscape suits Discord and Reddit; portrait suits phones and Stories. */
public enum Layout {
    LANDSCAPE(1600, 900),
    PORTRAIT(1080, 1920);

    public final int width;
    public final int height;

    Layout(int width, int height) {
        this.width = width;
        this.height = height;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Layout byId(String id) {
        for (Layout layout : values()) {
            if (layout.id().equalsIgnoreCase(id)) {
                return layout;
            }
        }
        return LANDSCAPE;
    }

    public Layout next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
