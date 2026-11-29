package io.github.whosthatdeveloper.trainercards.fabric;

import fuzs.forgeconfigapiport.fabric.api.neoforge.v4.NeoForgeConfigRegistry;
import io.github.whosthatdeveloper.trainercards.TrainerCards;
import io.github.whosthatdeveloper.trainercards.cobblemon.CobblemonPlatform;
import io.github.whosthatdeveloper.trainercards.config.ServerConfig;
import io.github.whosthatdeveloper.trainercards.net.Net;
import io.github.whosthatdeveloper.trainercards.net.Payloads;
import io.github.whosthatdeveloper.trainercards.platform.Platforms;
import io.github.whosthatdeveloper.trainercards.server.CardServer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.config.ModConfig;

/** The Fabric side, client and server: Cobblemon only, as Pixelmon is a NeoForge mod. */
public class TrainerCardsFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        // The same config file and format as on NeoForge, through Forge Config API Port (bundled).
        NeoForgeConfigRegistry.INSTANCE.register(TrainerCards.MOD_ID, ModConfig.Type.SERVER, ServerConfig.SPEC);

        PayloadTypeRegistry.playS2C().register(Payloads.ServerHello.TYPE, Payloads.ServerHello.CODEC);
        PayloadTypeRegistry.playS2C().register(Payloads.CardResponse.TYPE, Payloads.CardResponse.CODEC);
        PayloadTypeRegistry.playC2S().register(Payloads.SetPrivacy.TYPE, Payloads.SetPrivacy.CODEC);
        PayloadTypeRegistry.playC2S().register(Payloads.RequestCard.TYPE, Payloads.RequestCard.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Payloads.SetPrivacy.TYPE, (p, ctx) -> CardServer.onPrivacy(ctx.player(), p));
        ServerPlayNetworking.registerGlobalReceiver(Payloads.RequestCard.TYPE, (p, ctx) -> CardServer.onRequest(ctx.player(), p));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> CardServer.onJoin(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> CardServer.onLeave(handler.player));
        if (Net.get() == null) {
            Net.HOLDER.set(new FabricNet());
        }
        // fabric.mod.json requires Cobblemon, but check anyway so a missing one is a log line rather than a crash.
        Platforms.set(FabricLoader.getInstance().isModLoaded("cobblemon") ? new CobblemonPlatform() : null);
    }

    /** Sending packets on Fabric. The client entry point fills in the client half. */
    static class FabricNet implements Net {

        @Override
        public boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
            return ServerPlayNetworking.canSend(player, type);
        }

        @Override
        public void send(ServerPlayer player, CustomPacketPayload payload) {
            ServerPlayNetworking.send(player, payload);
        }

        @Override
        public boolean serverHas(CustomPacketPayload.Type<?> type) {
            return false;
        }

        @Override
        public void sendToServer(CustomPacketPayload payload) {
            throw new IllegalStateException("Not a client");
        }
    }
}
