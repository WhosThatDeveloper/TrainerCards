package io.github.whosthatdeveloper.trainercards.client;

import io.github.whosthatdeveloper.trainercards.TrainerCards;
import io.github.whosthatdeveloper.trainercards.card.CardContent;
import io.github.whosthatdeveloper.trainercards.card.CardFonts;
import io.github.whosthatdeveloper.trainercards.card.CardMon;
import io.github.whosthatdeveloper.trainercards.card.CardPainter;
import io.github.whosthatdeveloper.trainercards.card.Labels;
import io.github.whosthatdeveloper.trainercards.card.Layout;
import io.github.whosthatdeveloper.trainercards.card.Theme;
import io.github.whosthatdeveloper.trainercards.config.ClientConfig;
import io.github.whosthatdeveloper.trainercards.platform.CardInfo;
import io.github.whosthatdeveloper.trainercards.platform.MonInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns a {@link CardInfo} into a finished card picture, in two steps: {@link #capture} draws the models, face and
 * balls on the render thread, then {@link #paint} lays out the card, which can run on any thread.
 */
public final class CardRenderer {

    /** The models are drawn at this size and then halved, for smooth edges. */
    private static final int MODEL_SIZE = 1024;

    private CardRenderer() {
    }

    /** The pictures a card needs, one per party slot. */
    public record Pictures(@Nullable BufferedImage head, List<@Nullable BufferedImage> models, List<@Nullable BufferedImage> balls) {
    }

    /** Draws everything that needs the game's renderer. Render thread only. */
    public static Pictures capture(CardInfo info) {
        ClientPlatform platform = ClientPlatforms.get();
        List<BufferedImage> models = new ArrayList<>();
        List<BufferedImage> balls = new ArrayList<>();
        Map<String, BufferedImage> ballCache = new HashMap<>();
        for (MonInfo mon : info.party()) {
            models.add(mon.egg() ? null : model(platform, mon));
            BufferedImage ball = null;
            if (platform != null && !mon.egg() && !mon.ball().isEmpty()) {
                ball = ballCache.computeIfAbsent(mon.ball(), id -> {
                    ItemStack stack = safe(() -> platform.ball(mon), ItemStack.EMPTY);
                    return stack.isEmpty() ? null : safe(() -> Offscreen.capture(64, g -> {
                        g.pose().scale(4, 4, 1);
                        g.renderItem(stack, 0, 0);
                    }), null);
                });
            }
            balls.add(ball);
        }
        return new Pictures(safe(() -> head(info), null), models, balls);
    }

    @Nullable
    private static BufferedImage model(@Nullable ClientPlatform platform, MonInfo mon) {
        if (platform == null) {
            return null;
        }
        if (ClientConfig.MODELS.get()) {
            BufferedImage img = safe(() -> {
                ClientPlatform.Model model = platform.model(mon);
                return model == null ? null : Offscreen.model(model, MODEL_SIZE);
            }, null);
            if (img != null) {
                return img;
            }
        }
        ResourceLocation sprite = safe(() -> platform.sprite(mon), null);
        if (sprite != null) {
            BufferedImage img = Themes.image(sprite.toString());
            if (img != null) {
                int[] box = Offscreen.bounds(img);
                return box == null ? null : Offscreen.crop(img, box);
            }
        }
        return null;
    }

    /** The trainer's face with the hat layer, 64×64. */
    @Nullable
    private static BufferedImage head(CardInfo info) {
        Minecraft mc = Minecraft.getInstance();
        ResourceLocation skin;
        PlayerInfo player = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(info.uuid());
        if (player != null) {
            skin = player.getSkin().texture();
        } else if (mc.player != null && mc.player.getUUID().equals(info.uuid())) {
            skin = mc.player.getSkin().texture();
        } else {
            skin = DefaultPlayerSkin.get(info.uuid()).texture();
        }
        ResourceLocation tex = skin;
        return Offscreen.capture(64, g -> PlayerFaceRenderer.draw(g, tex, 0, 0, 64));
    }

    /** Lays out and paints the card. Any thread. */
    public static BufferedImage paint(CardInfo info, Pictures pictures, Theme theme, Layout layout, boolean showStats,
                                      @Nullable String watermark) {
        List<CardContent.Slot> slots = new ArrayList<>();
        int shinies = 0;
        for (int i = 0; i < info.party().size(); i++) {
            MonInfo mon = info.party().get(i);
            if (mon.shiny()) {
                shinies++;
            }
            slots.add(new CardContent.Slot(cardMon(mon, showStats), pictures.models().get(i),
                    ClientConfig.SHOW_BALLS.get() ? pictures.balls().get(i) : null));
        }
        List<CardContent.Fact> facts = new ArrayList<>();
        if (info.caught() >= 0 && ClientConfig.SHOW_DEX.get()) {
            facts.add(new CardContent.Fact(I18n.get("trainercards.card.pokedex"), Integer.toString(info.caught())));
        }
        // Under a minute it would read "0 min", which looks broken rather than new.
        if (info.playTicks() >= 20 * 60 && ClientConfig.SHOW_PLAYTIME.get()) {
            facts.add(new CardContent.Fact(I18n.get("trainercards.card.playtime"), playtime(info.playTicks())));
        }
        if (shinies > 0) {
            facts.add(new CardContent.Fact(I18n.get("trainercards.card.shinies"), Integer.toString(shinies)));
        }
        String date = LocalDate.now().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM));
        String subtitle = info.platform().isEmpty() ? date : info.platform() + "  ·  " + date;
        CardContent content = new CardContent(info.name(), pictures.head(), slots, facts, subtitle, watermark,
                ClientConfig.SHOW_CREDIT.get() ? I18n.get("trainercards.card.credit") : null);
        CardFonts fonts = CardFonts.load(theme, Themes::open, Themes.builtInFonts());
        Labels labels = (key, args) -> I18n.get("trainercards.card." + key, args);
        return CardPainter.paint(layout, theme, content, fonts, labels, Themes::image);
    }

    private static CardMon cardMon(MonInfo mon, boolean showStats) {
        if (mon.egg()) {
            return new CardMon(I18n.get("trainercards.card.egg"), null, null, 1, List.of(), false, CardMon.Gender.NONE, true, null);
        }
        String species = mon.speciesName().getString();
        String nick = mon.nickname() == null ? null : mon.nickname().getString().trim();
        boolean hasNick = nick != null && !nick.isEmpty() && !nick.equals(species);
        List<CardMon.TypeChip> types = mon.types().stream().map(t -> new CardMon.TypeChip(t.id(), t.name().getString())).toList();
        CardMon.Stats stats = null;
        if (showStats && mon.stats() != null) {
            MonInfo.StatsInfo s = mon.stats();
            stats = new CardMon.Stats(str(s.nature()), str(s.ability()), s.ivs(), s.maxIv());
        }
        CardMon.Gender gender = switch (mon.gender()) {
            case MALE -> CardMon.Gender.MALE;
            case FEMALE -> CardMon.Gender.FEMALE;
            case NONE -> CardMon.Gender.NONE;
        };
        return new CardMon(hasNick ? nick : species, hasNick ? species : null, str(mon.formName()), mon.level(), types,
                mon.shiny(), gender, false, stats, mon.dex());
    }

    @Nullable
    private static String str(@Nullable Component c) {
        if (c == null) {
            return null;
        }
        String s = c.getString().trim();
        return s.isEmpty() ? null : s;
    }

    static String playtime(long ticks) {
        long minutes = ticks / 20 / 60;
        long hours = minutes / 60;
        if (hours == 0) {
            return I18n.get("trainercards.card.minutes", minutes);
        }
        return I18n.get("trainercards.card.hours", hours, minutes % 60);
    }

    private interface Supplier<T> {
        T get() throws Exception;
    }

    private static <T> T safe(Supplier<T> s, T fallback) {
        try {
            return s.get();
        } catch (Exception | LinkageError e) {
            TrainerCards.LOGGER.warn("Trainer Cards: drawing part of a card failed", e);
            return fallback;
        }
    }
}
