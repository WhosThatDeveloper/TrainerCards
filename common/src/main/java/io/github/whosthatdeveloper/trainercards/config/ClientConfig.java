package io.github.whosthatdeveloper.trainercards.config;

import io.github.whosthatdeveloper.trainercards.card.Layout;
import io.github.whosthatdeveloper.trainercards.net.Privacy;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The client config, {@code config/trainercards-client.toml}. The card screen and {@code /card} change it too. */
public final class ClientConfig {

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.ConfigValue<String> THEME;
    public static final ModConfigSpec.EnumValue<Layout> LAYOUT;
    public static final ModConfigSpec.BooleanValue SHOW_STATS;
    public static final ModConfigSpec.BooleanValue SHOW_DEX;
    public static final ModConfigSpec.BooleanValue SHOW_PLAYTIME;
    public static final ModConfigSpec.BooleanValue SHOW_BALLS;
    public static final ModConfigSpec.BooleanValue SHOW_CREDIT;
    public static final ModConfigSpec.BooleanValue COPY_TO_CLIPBOARD;
    public static final ModConfigSpec.BooleanValue MODELS;
    public static final ModConfigSpec.EnumValue<Privacy> PRIVACY;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("card");
        THEME = b.comment("The theme, by id, such as \"trainercards:midnight\". Empty uses the server's theme, or Midnight.",
                        "Built in: midnight, ember, meadow, ocean, holo, paper, overworld. Resource packs can add more.")
                .define("theme", "");
        LAYOUT = b.comment("LANDSCAPE (1600x900, for Discord and Reddit) or PORTRAIT (1080x1920, for phones and Stories).")
                .defineEnum("layout", Layout.LANDSCAPE);
        SHOW_STATS = b.comment("Show IVs, nature and ability on your card.")
                .define("show_stats", true);
        SHOW_DEX = b.comment("Show your Pokédex count.")
                .define("show_pokedex", true);
        SHOW_PLAYTIME = b.comment("Show your playtime.")
                .define("show_playtime", true);
        SHOW_BALLS = b.comment("Show the Poké Ball each Pokémon was caught in.")
                .define("show_balls", true);
        SHOW_CREDIT = b.comment("Print a small \"Made with Trainer Cards\" line in the corner.")
                .define("show_credit", true);
        MODELS = b.comment("Draw each Pokémon's 3D model. If false (or a model fails), its 2D sprite is used where there is one.")
                .define("models", true);
        b.pop();
        b.push("saving");
        COPY_TO_CLIPBOARD = b.comment("Also copy saved cards to the clipboard, where the system allows it.")
                .define("copy_to_clipboard", true);
        b.pop();
        b.push("privacy");
        PRIVACY = b.comment("Who can see your card with /card <name> on servers with the mod.",
                        "PUBLIC: everyone sees it all. HIDE_STATS: others don't see IVs, nature or ability. HIDDEN: nobody sees it.")
                .defineEnum("privacy", Privacy.PUBLIC);
        b.pop();
        SPEC = b.build();
    }

    private ClientConfig() {
    }
}
