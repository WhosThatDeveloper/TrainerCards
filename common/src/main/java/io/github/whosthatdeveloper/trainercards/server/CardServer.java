package io.github.whosthatdeveloper.trainercards.server;

import io.github.whosthatdeveloper.trainercards.TrainerCards;
import io.github.whosthatdeveloper.trainercards.config.ServerConfig;
import io.github.whosthatdeveloper.trainercards.net.Net;
import io.github.whosthatdeveloper.trainercards.net.Payloads;
import io.github.whosthatdeveloper.trainercards.net.Privacy;
import io.github.whosthatdeveloper.trainercards.platform.CardInfo;
import io.github.whosthatdeveloper.trainercards.platform.MonInfo;
import io.github.whosthatdeveloper.trainercards.platform.Platform;
import io.github.whosthatdeveloper.trainercards.platform.Platforms;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The server half: tells clients the server's settings, remembers each player's privacy choice, and answers
 * {@code /card <player>} with only what the card shows. Everything here runs on the server thread.
 */
public final class CardServer {

    private static final Map<UUID, Privacy> PRIVACY = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_REQUEST = new ConcurrentHashMap<>();

    private CardServer() {
    }

    public static void onJoin(ServerPlayer player) {
        sendHello(player);
    }

    public static void sendHello(ServerPlayer player) {
        Net net = Net.get();
        if (net != null && net.canSend(player, Payloads.ServerHello.TYPE)) {
            net.send(player, new Payloads.ServerHello(ServerConfig.WATERMARK.get().trim(), ServerConfig.THEME.get().trim(),
                    ServerConfig.LOCK_THEME.get(), ServerConfig.ALLOW_VIEWING.get()));
        }
    }

    public static void onLeave(ServerPlayer player) {
        PRIVACY.remove(player.getUUID());
        LAST_REQUEST.remove(player.getUUID());
    }

    public static void onPrivacy(ServerPlayer player, Payloads.SetPrivacy payload) {
        PRIVACY.put(player.getUUID(), payload.privacy());
    }

    public static Privacy privacy(ServerPlayer player) {
        return PRIVACY.getOrDefault(player.getUUID(), ServerConfig.DEFAULT_PRIVACY.get());
    }

    public static void onRequest(ServerPlayer requester, Payloads.RequestCard payload) {
        Net net = Net.get();
        if (net == null) {
            return;
        }
        String name = payload.name();
        String error = check(requester, name, payload.asOthers());
        if (!error.isEmpty()) {
            net.send(requester, new Payloads.CardResponse(name, null, error));
            return;
        }
        ServerPlayer target = requester.server.getPlayerList().getPlayerByName(name);
        boolean self = target == requester && !payload.asOthers();
        Privacy privacy = self ? Privacy.PUBLIC : privacy(target);
        Platform platform = Platforms.get();
        try {
            List<MonInfo> party = platform.party(target);
            if (privacy == Privacy.HIDE_STATS) {
                party = party.stream().map(MonInfo::withoutStats).toList();
            }
            int[] dex = platform.dex(target);
            long play = target.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME));
            CardInfo card = new CardInfo(target.getGameProfile().getName(), target.getUUID(), party, dex[0], dex[1], play,
                    privacy == Privacy.HIDE_STATS, platform.name());
            net.send(requester, new Payloads.CardResponse(target.getGameProfile().getName(), card, ""));
        } catch (RuntimeException | LinkageError e) {
            TrainerCards.LOGGER.error("Could not read {}'s party for a card", name, e);
            net.send(requester, new Payloads.CardResponse(name, null, "failed"));
        }
    }

    /** Why the request can't be answered, as a lang key under {@code trainercards.error.}, or empty if it can. */
    private static String check(ServerPlayer requester, String name, boolean asOthers) {
        if (Platforms.get() == null) {
            return "no_platform_server";
        }
        long now = System.currentTimeMillis();
        long cooldown = ServerConfig.COOLDOWN.get() * 1000L;
        Long last = LAST_REQUEST.get(requester.getUUID());
        if (last != null && now - last < cooldown) {
            return "cooldown";
        }
        LAST_REQUEST.put(requester.getUUID(), now);
        ServerPlayer target = requester.server.getPlayerList().getPlayerByName(name);
        if (target == null) {
            return "offline";
        }
        if (target != requester || asOthers) {
            if (!ServerConfig.ALLOW_VIEWING.get()) {
                return "viewing_off";
            }
            if (privacy(target) == Privacy.HIDDEN) {
                return target == requester ? "private_self" : "private";
            }
        }
        return "";
    }
}
