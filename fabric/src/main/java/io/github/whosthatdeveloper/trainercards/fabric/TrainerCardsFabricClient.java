package io.github.whosthatdeveloper.trainercards.fabric;

import fuzs.forgeconfigapiport.fabric.api.neoforge.v4.NeoForgeConfigRegistry;
import io.github.whosthatdeveloper.trainercards.TrainerCards;
import io.github.whosthatdeveloper.trainercards.client.CardCommand;
import io.github.whosthatdeveloper.trainercards.client.ClientPlatforms;
import io.github.whosthatdeveloper.trainercards.client.TrainerCardsClient;
import io.github.whosthatdeveloper.trainercards.cobblemon.CobblemonClientPlatform;
import io.github.whosthatdeveloper.trainercards.config.ClientConfig;
import io.github.whosthatdeveloper.trainercards.net.Net;
import io.github.whosthatdeveloper.trainercards.net.Payloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.fml.config.ModConfig;

/** The Fabric client: the card screen, {@code /card}, the keybind and the client config. */
public class TrainerCardsFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        NeoForgeConfigRegistry.INSTANCE.register(TrainerCards.MOD_ID, ModConfig.Type.CLIENT, ClientConfig.SPEC);
        KeyBindingHelper.registerKeyBinding(TrainerCardsClient.OPEN_KEY);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registries) -> CardCommand.register(dispatcher));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> TrainerCardsClient.tick());
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> TrainerCardsClient.onJoin());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> TrainerCardsClient.onLeave());
        ClientPlayNetworking.registerGlobalReceiver(Payloads.ServerHello.TYPE, (p, ctx) -> TrainerCardsClient.onHello(p));
        ClientPlayNetworking.registerGlobalReceiver(Payloads.CardResponse.TYPE, (p, ctx) -> TrainerCardsClient.onCard(p));
        Net.HOLDER.set(new TrainerCardsFabric.FabricNet() {
            @Override
            public boolean serverHas(CustomPacketPayload.Type<?> type) {
                return ClientPlayNetworking.canSend(type);
            }

            @Override
            public void sendToServer(CustomPacketPayload payload) {
                ClientPlayNetworking.send(payload);
            }
        });
        if (FabricLoader.getInstance().isModLoaded("cobblemon")) {
            ClientPlatforms.set(new CobblemonClientPlatform());
        }
    }
}
