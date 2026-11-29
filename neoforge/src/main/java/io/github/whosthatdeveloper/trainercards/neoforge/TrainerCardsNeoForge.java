package io.github.whosthatdeveloper.trainercards.neoforge;

import io.github.whosthatdeveloper.trainercards.TrainerCards;
import io.github.whosthatdeveloper.trainercards.config.ServerConfig;
import io.github.whosthatdeveloper.trainercards.net.ClientHandlers;
import io.github.whosthatdeveloper.trainercards.net.Net;
import io.github.whosthatdeveloper.trainercards.net.Payloads;
import io.github.whosthatdeveloper.trainercards.platform.Platform;
import io.github.whosthatdeveloper.trainercards.platform.Platforms;
import io.github.whosthatdeveloper.trainercards.server.CardServer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The NeoForge side, both client and server: works with Pixelmon or Cobblemon, and prefers Pixelmon if both are
 * installed. The client half is in {@link TrainerCardsNeoForgeClient}.
 */
@Mod(TrainerCards.MOD_ID)
public class TrainerCardsNeoForge {

    public TrainerCardsNeoForge(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        modBus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(TrainerCardsNeoForge::detect));
        modBus.addListener(RegisterPayloadHandlersEvent.class, TrainerCardsNeoForge::registerPayloads);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                CardServer.onJoin(player);
            }
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                CardServer.onLeave(player);
            }
        });
        if (Net.get() == null) {
            Net.HOLDER.set(new NeoNet());
        }
    }

    /** Optional, so players without the mod can join a server with it, and the other way round. */
    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar("1").optional();
        r.playToClient(Payloads.ServerHello.TYPE, Payloads.ServerHello.CODEC, (p, ctx) -> ClientHandlers.hello.accept(p));
        r.playToClient(Payloads.CardResponse.TYPE, Payloads.CardResponse.CODEC, (p, ctx) -> ClientHandlers.card.accept(p));
        r.playToServer(Payloads.SetPrivacy.TYPE, Payloads.SetPrivacy.CODEC, (p, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) {
                CardServer.onPrivacy(player, p);
            }
        });
        r.playToServer(Payloads.RequestCard.TYPE, Payloads.RequestCard.CODEC, (p, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) {
                CardServer.onRequest(player, p);
            }
        });
    }

    /** The platform classes are loaded by name, only once their mod is known to be there. */
    private static void detect() {
        Platform platform = null;
        try {
            if (ModList.get().isLoaded("pixelmon")) {
                platform = (Platform) create("io.github.whosthatdeveloper.trainercards.pixelmon.PixelmonPlatform");
            } else if (ModList.get().isLoaded("cobblemon")) {
                platform = (Platform) create("io.github.whosthatdeveloper.trainercards.cobblemon.CobblemonPlatform");
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            TrainerCards.LOGGER.error("Could not start the Pokémon platform; /card <player> will not work", e);
        }
        Platforms.set(platform);
    }

    static Object create(String className) throws ReflectiveOperationException {
        return Class.forName(className).getDeclaredConstructor().newInstance();
    }

    /** Sending packets on NeoForge. The client-only half is filled in by the client entry point. */
    static class NeoNet implements Net {

        @Override
        public boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
            return player.connection.hasChannel(type);
        }

        @Override
        public void send(ServerPlayer player, CustomPacketPayload payload) {
            PacketDistributor.sendToPlayer(player, payload);
        }

        @Override
        public boolean serverHas(CustomPacketPayload.Type<?> type) {
            return false;
        }

        @Override
        public void sendToServer(CustomPacketPayload payload) {
            PacketDistributor.sendToServer(payload);
        }
    }
}
