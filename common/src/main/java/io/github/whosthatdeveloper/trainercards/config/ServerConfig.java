package io.github.whosthatdeveloper.trainercards.config;

import io.github.whosthatdeveloper.trainercards.net.Privacy;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The server config, {@code trainercards-server.toml}. It only matters when the server has the mod: it controls
 * viewing other players' cards and the branding pushed to players' cards. Reloads when the file changes.
 */
public final class ServerConfig {

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.ConfigValue<String> WATERMARK;
    public static final ModConfigSpec.ConfigValue<String> THEME;
    public static final ModConfigSpec.BooleanValue LOCK_THEME;
    public static final ModConfigSpec.BooleanValue ALLOW_VIEWING;
    public static final ModConfigSpec.EnumValue<Privacy> DEFAULT_PRIVACY;
    public static final ModConfigSpec.IntValue COOLDOWN;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("branding");
        WATERMARK = b.comment("A line printed in the corner of every card made on this server, such as your server's address.",
                        "Leave empty for none.")
                .define("watermark", "");
        THEME = b.comment("A theme id to use for cards made on this server, such as \"trainercards:ocean\" or one from your",
                        "server resource pack (\"myserver:summer\"). Players who picked their own theme keep it unless",
                        "lock_theme is true. Leave empty to let players choose.")
                .define("theme", "");
        LOCK_THEME = b.comment("If true, every card made on this server uses the theme above.")
                .define("lock_theme", false);
        b.pop();
        b.push("viewing");
        ALLOW_VIEWING = b.comment("Whether players can see each other's cards with /card <player>.")
                .define("allow_viewing", true);
        DEFAULT_PRIVACY = b.comment("The privacy setting for players whose client doesn't have the mod (they can't set one).",
                        "PUBLIC shows everything; HIDE_STATS hides IVs, nature and ability; HIDDEN hides the whole card.")
                .defineEnum("default_privacy", Privacy.HIDE_STATS);
        COOLDOWN = b.comment("Seconds a player must wait between card requests.")
                .defineInRange("cooldown_seconds", 3, 0, 600);
        b.pop();
        SPEC = b.build();
    }

    private ServerConfig() {
    }
}
