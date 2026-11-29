package io.github.whosthatdeveloper.trainercards.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.github.whosthatdeveloper.trainercards.card.Layout;
import io.github.whosthatdeveloper.trainercards.card.Theme;
import io.github.whosthatdeveloper.trainercards.config.ClientConfig;
import io.github.whosthatdeveloper.trainercards.net.Privacy;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * The client-side {@code /card} command. Generic over the command source, since NeoForge and Fabric each have their
 * own; nothing here reads the source.
 */
public final class CardCommand {

    private CardCommand() {
    }

    public static <S> void register(CommandDispatcher<S> dispatcher) {
        LiteralArgumentBuilder<S> root = LiteralArgumentBuilder.<S>literal("card")
                .executes(c -> TrainerCardsClient.openOwn(false) ? 1 : 0)
                .then(LiteralArgumentBuilder.<S>literal("save")
                        .executes(c -> TrainerCardsClient.openOwn(true) ? 1 : 0))
                .then(LiteralArgumentBuilder.<S>literal("preview")
                        .executes(c -> {
                            TrainerCardsClient.openPreview();
                            return 1;
                        }))
                .then(LiteralArgumentBuilder.<S>literal("themes")
                        .executes(c -> listThemes()))
                .then(LiteralArgumentBuilder.<S>literal("theme")
                        .executes(c -> listThemes())
                        .then(RequiredArgumentBuilder.<S, String>argument("theme", StringArgumentType.greedyString())
                                .suggests(themeSuggestions())
                                .executes(c -> setTheme(StringArgumentType.getString(c, "theme")))))
                .then(LiteralArgumentBuilder.<S>literal("layout")
                        .executes(c -> {
                            TrainerCardsClient.chat(Component.translatable("trainercards.command.layout",
                                    Component.translatable("trainercards.screen.layout." + ClientConfig.LAYOUT.get().id())));
                            return 1;
                        })
                        .then(layoutLiteral(Layout.LANDSCAPE))
                        .then(layoutLiteral(Layout.PORTRAIT)))
                .then(LiteralArgumentBuilder.<S>literal("privacy")
                        .executes(c -> {
                            TrainerCardsClient.chat(Component.translatable("trainercards.command.privacy",
                                    Component.translatable("trainercards.privacy." + ClientConfig.PRIVACY.get().id())));
                            return 1;
                        })
                        .then(privacyLiteral(Privacy.PUBLIC))
                        .then(privacyLiteral(Privacy.HIDE_STATS))
                        .then(privacyLiteral(Privacy.HIDDEN)))
                .then(RequiredArgumentBuilder.<S, String>argument("player", StringArgumentType.word())
                        .suggests(playerSuggestions())
                        .executes(c -> {
                            TrainerCardsClient.openFor(StringArgumentType.getString(c, "player"));
                            return 1;
                        }));
        dispatcher.register(root);
    }

    private static <S> LiteralArgumentBuilder<S> layoutLiteral(Layout layout) {
        return LiteralArgumentBuilder.<S>literal(layout.id()).executes(c -> {
            ClientConfig.LAYOUT.set(layout);
            ClientConfig.SPEC.save();
            TrainerCardsClient.chat(Component.translatable("trainercards.command.layout",
                    Component.translatable("trainercards.screen.layout." + layout.id())));
            return 1;
        });
    }

    private static <S> LiteralArgumentBuilder<S> privacyLiteral(Privacy privacy) {
        return LiteralArgumentBuilder.<S>literal(privacy.id()).executes(c -> {
            ClientConfig.PRIVACY.set(privacy);
            ClientConfig.SPEC.save();
            TrainerCardsClient.sendPrivacy();
            TrainerCardsClient.chat(Component.translatable("trainercards.command.privacy",
                    Component.translatable("trainercards.privacy." + privacy.id())));
            return 1;
        });
    }

    private static int listThemes() {
        Map<String, Theme> themes = Themes.load();
        String current = TrainerCardsClient.theme(themes);
        MutableComponent msg = Component.translatable("trainercards.command.themes");
        for (Map.Entry<String, Theme> e : themes.entrySet()) {
            boolean on = e.getKey().equals(current);
            msg.append(Component.literal("\n "));
            msg.append(Component.literal((on ? "▶ " : "• ") + e.getValue().name)
                    .withStyle(on ? ChatFormatting.GOLD : ChatFormatting.WHITE)
                    .withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/card theme " + e.getKey()))));
            msg.append(Component.literal("  " + e.getKey()).withStyle(ChatFormatting.DARK_GRAY));
        }
        TrainerCardsClient.chat(msg);
        return themes.size();
    }

    private static int setTheme(String input) {
        Map<String, Theme> themes = Themes.load();
        String id = find(themes, input.trim());
        if (id == null) {
            TrainerCardsClient.chat(Component.translatable("trainercards.command.no_theme", input).withStyle(ChatFormatting.RED));
            return 0;
        }
        if (TrainerCardsClient.themeLocked(themes)) {
            TrainerCardsClient.chat(Component.translatable("trainercards.screen.theme_locked").withStyle(ChatFormatting.RED));
            return 0;
        }
        ClientConfig.THEME.set(id);
        ClientConfig.SPEC.save();
        TrainerCardsClient.chat(Component.translatable("trainercards.command.theme", themes.get(id).name));
        return 1;
    }

    /** Matches a full id, an id without its namespace, or a display name, ignoring case. */
    private static String find(Map<String, Theme> themes, String input) {
        String lower = input.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, Theme> e : themes.entrySet()) {
            String id = e.getKey();
            if (id.equals(lower) || id.substring(id.indexOf(':') + 1).equals(lower) || e.getValue().name.equalsIgnoreCase(input)) {
                return id;
            }
        }
        return null;
    }

    private static <S> SuggestionProvider<S> themeSuggestions() {
        return (c, b) -> suggest(b, Themes.load().keySet());
    }

    private static <S> SuggestionProvider<S> playerSuggestions() {
        return (c, b) -> {
            var conn = Minecraft.getInstance().getConnection();
            if (conn == null) {
                return Suggestions.empty();
            }
            return suggest(b, conn.getOnlinePlayers().stream().map(PlayerInfo::getProfile).map(p -> p.getName()).toList());
        };
    }

    private static CompletableFuture<Suggestions> suggest(SuggestionsBuilder b, Iterable<String> options) {
        String rem = b.getRemaining().toLowerCase(Locale.ROOT);
        for (String o : options) {
            if (o.toLowerCase(Locale.ROOT).startsWith(rem)) {
                b.suggest(o);
            }
        }
        return b.buildFuture();
    }
}
