package io.github.whosthatdeveloper.trainercards.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.whosthatdeveloper.trainercards.card.Theme;
import io.github.whosthatdeveloper.trainercards.config.ClientConfig;
import io.github.whosthatdeveloper.trainercards.net.Net;
import io.github.whosthatdeveloper.trainercards.net.Payloads;
import io.github.whosthatdeveloper.trainercards.platform.CardInfo;
import io.github.whosthatdeveloper.trainercards.platform.MonInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.stats.Stats;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Map;

/** The client half's state and actions, called from each loader's client entry point. */
public final class TrainerCardsClient {

    public static final KeyMapping OPEN_KEY = new KeyMapping("key.trainercards.open", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J, "key.categories.trainercards");

    /** The server's settings, or null if it doesn't have the mod. */
    @Nullable
    private static Payloads.ServerHello hello;
    @Nullable
    private static Screen pendingScreen;

    private TrainerCardsClient() {
    }

    // Connection events

    public static void onJoin() {
        // The server's hello can come before this event, so it is not cleared here but on leaving.
        sendPrivacy();
    }

    public static void onLeave() {
        hello = null;
    }

    public static void onHello(Payloads.ServerHello payload) {
        hello = payload;
        sendPrivacy();
    }

    public static void onCard(Payloads.CardResponse response) {
        if (response.card() == null) {
            chat(Component.translatable("trainercards.error." + response.error(), response.target()).withStyle(ChatFormatting.RED));
            return;
        }
        open(new CardScreen(response.card(), false, false));
    }

    public static void sendPrivacy() {
        Net net = Net.get();
        if (net != null && Minecraft.getInstance().getConnection() != null && net.serverHas(Payloads.SetPrivacy.TYPE)) {
            net.sendToServer(new Payloads.SetPrivacy(ClientConfig.PRIVACY.get()));
        }
    }

    /** Once per client tick: the keybind, and screens opened from commands (after the chat screen has closed). */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (pendingScreen != null && mc.screen == null) {
            Screen s = pendingScreen;
            pendingScreen = null;
            mc.setScreen(s);
        }
        while (OPEN_KEY.consumeClick()) {
            if (mc.screen == null && mc.player != null) {
                openOwn(false);
            }
        }
    }

    // Actions

    private static void open(Screen screen) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null) {
            mc.setScreen(screen);
        } else {
            pendingScreen = screen;
        }
    }

    /** Opens your own card. With {@code autoSave}, saves it as soon as it is drawn, then closes. */
    public static boolean openOwn(boolean autoSave) {
        CardInfo card = ownCard();
        if (card == null) {
            chat(Component.translatable("trainercards.error.no_platform").withStyle(ChatFormatting.RED));
            return false;
        }
        open(new CardScreen(card, true, autoSave));
        return true;
    }

    /** Opens another player's card, asking the server for it. */
    public static void openFor(String name) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getGameProfile().getName().equalsIgnoreCase(name)) {
            openOwn(false);
            return;
        }
        Net net = Net.get();
        if (net == null || !net.serverHas(Payloads.RequestCard.TYPE)) {
            chat(Component.translatable("trainercards.error.server_missing").withStyle(ChatFormatting.RED));
            return;
        }
        if (hello != null && !hello.viewing()) {
            chat(Component.translatable("trainercards.error.viewing_off", name).withStyle(ChatFormatting.RED));
            return;
        }
        net.sendToServer(new Payloads.RequestCard(name, false));
    }

    /** Asks the server for your own card as other players see it, with your privacy setting applied. */
    public static void openPreview() {
        Minecraft mc = Minecraft.getInstance();
        Net net = Net.get();
        if (mc.player == null || net == null || !net.serverHas(Payloads.RequestCard.TYPE)) {
            chat(Component.translatable("trainercards.error.server_missing").withStyle(ChatFormatting.RED));
            return;
        }
        net.sendToServer(new Payloads.RequestCard(mc.player.getGameProfile().getName(), true));
    }

    /** Your own card, read from your client's copy of your party. Null if no Pokémon mod is loaded. */
    @Nullable
    public static CardInfo ownCard() {
        Minecraft mc = Minecraft.getInstance();
        ClientPlatform platform = ClientPlatforms.get();
        if (platform == null || mc.player == null) {
            return null;
        }
        List<MonInfo> party = platform.ownParty();
        int[] dex = platform.ownDex();
        long play = mc.player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME));
        return new CardInfo(mc.player.getGameProfile().getName(), mc.player.getUUID(), party, dex[0], dex[1],
                play > 0 ? play : -1, false, platform.name());
    }

    // Settings

    @Nullable
    public static String watermark() {
        return hello == null || hello.watermark().isBlank() ? null : hello.watermark();
    }

    public static boolean themeLocked(Map<String, Theme> themes) {
        return hello != null && hello.lockTheme() && themes.containsKey(hello.theme());
    }

    /** The theme to use: the server's if it locks one, else the player's choice, else the server's, else Midnight. */
    public static String theme(Map<String, Theme> themes) {
        if (themeLocked(themes)) {
            return hello.theme();
        }
        String mine = ClientConfig.THEME.get();
        if (!mine.isBlank() && themes.containsKey(mine)) {
            return mine;
        }
        if (hello != null && themes.containsKey(hello.theme())) {
            return hello.theme();
        }
        return themes.containsKey(Themes.DEFAULT) || themes.isEmpty() ? Themes.DEFAULT : themes.keySet().iterator().next();
    }

    static void chat(Component message) {
        Minecraft.getInstance().gui.getChat().addMessage(message);
    }
}
