package io.github.whosthatdeveloper.trainercards.neoforge;

import io.github.whosthatdeveloper.trainercards.TrainerCards;
import io.github.whosthatdeveloper.trainercards.client.CardCommand;
import io.github.whosthatdeveloper.trainercards.client.ClientPlatform;
import io.github.whosthatdeveloper.trainercards.client.ClientPlatforms;
import io.github.whosthatdeveloper.trainercards.client.TrainerCardsClient;
import io.github.whosthatdeveloper.trainercards.config.ClientConfig;
import io.github.whosthatdeveloper.trainercards.net.ClientHandlers;
import io.github.whosthatdeveloper.trainercards.net.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** The NeoForge client: the card screen, {@code /card}, the keybind and the client config. */
@Mod(value = TrainerCards.MOD_ID, dist = Dist.CLIENT)
public class TrainerCardsNeoForgeClient {

    public TrainerCardsNeoForgeClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> event.register(TrainerCardsClient.OPEN_KEY));
        modBus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork(TrainerCardsNeoForgeClient::detect));
        NeoForge.EVENT_BUS.addListener(RegisterClientCommandsEvent.class, event -> CardCommand.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> TrainerCardsClient.tick());
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingIn.class, event -> TrainerCardsClient.onJoin());
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> TrainerCardsClient.onLeave());
        ClientHandlers.hello = TrainerCardsClient::onHello;
        ClientHandlers.card = TrainerCardsClient::onCard;
        Net.HOLDER.set(new TrainerCardsNeoForge.NeoNet() {
            @Override
            public boolean serverHas(CustomPacketPayload.Type<?> type) {
                var connection = Minecraft.getInstance().getConnection();
                return connection != null && connection.hasChannel(type);
            }
        });
    }

    private static void detect() {
        ClientPlatform platform = null;
        try {
            if (ModList.get().isLoaded("pixelmon")) {
                platform = (ClientPlatform) TrainerCardsNeoForge.create("io.github.whosthatdeveloper.trainercards.pixelmon.PixelmonClientPlatform");
            } else if (ModList.get().isLoaded("cobblemon")) {
                platform = (ClientPlatform) TrainerCardsNeoForge.create("io.github.whosthatdeveloper.trainercards.cobblemon.CobblemonClientPlatform");
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            TrainerCards.LOGGER.error("Could not start the Pokémon platform; cards will be empty", e);
        }
        ClientPlatforms.set(platform);
    }
}
