package io.github.whosthatdeveloper.trainercards.net;

import java.util.Locale;

/** Who may see a player's card, set in each player's client config and sent to the server. */
public enum Privacy {
    /** Anyone on the server can see the whole card. */
    PUBLIC,
    /** Others see the team but not IVs, nature or ability. */
    HIDE_STATS,
    /** Others can't see the card at all. */
    HIDDEN;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Privacy byId(String id) {
        for (Privacy p : values()) {
            if (p.id().equalsIgnoreCase(id)) {
                return p;
            }
        }
        return PUBLIC;
    }
}
