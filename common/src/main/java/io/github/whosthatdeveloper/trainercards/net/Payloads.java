package io.github.whosthatdeveloper.trainercards.net;

import io.github.whosthatdeveloper.trainercards.TrainerCards;
import io.github.whosthatdeveloper.trainercards.platform.CardInfo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.Nullable;

/**
 * The mod's four packets. All are optional: a client without the mod can join a server with it, and the other way
 * round. Without the server half, {@code /card} still works for your own party.
 */
public final class Payloads {

    private Payloads() {
    }

    /** Server to client, on join: the server's settings. */
    public record ServerHello(String watermark, String theme, boolean lockTheme, boolean viewing) implements CustomPacketPayload {
        public static final Type<ServerHello> TYPE = new Type<>(TrainerCards.id("hello"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ServerHello> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUtf(p.watermark, 128);
                    buf.writeUtf(p.theme, 256);
                    buf.writeBoolean(p.lockTheme);
                    buf.writeBoolean(p.viewing);
                },
                buf -> new ServerHello(buf.readUtf(128), buf.readUtf(256), buf.readBoolean(), buf.readBoolean()));

        @Override
        public Type<ServerHello> type() {
            return TYPE;
        }
    }

    /** Client to server: this player's privacy setting. Sent on join and whenever it changes. */
    public record SetPrivacy(Privacy privacy) implements CustomPacketPayload {
        public static final Type<SetPrivacy> TYPE = new Type<>(TrainerCards.id("privacy"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SetPrivacy> CODEC = StreamCodec.of(
                (buf, p) -> buf.writeEnum(p.privacy),
                buf -> new SetPrivacy(buf.readEnum(Privacy.class)));

        @Override
        public Type<SetPrivacy> type() {
            return TYPE;
        }
    }

    /** Client to server: show me this player's card. */
    /** @param asOthers for your own card: show it as other players would see it, with your privacy setting applied */
    public record RequestCard(String name, boolean asOthers) implements CustomPacketPayload {
        public static final Type<RequestCard> TYPE = new Type<>(TrainerCards.id("request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RequestCard> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUtf(p.name, 64);
                    buf.writeBoolean(p.asOthers);
                },
                buf -> new RequestCard(buf.readUtf(64), buf.readBoolean()));

        @Override
        public Type<RequestCard> type() {
            return TYPE;
        }
    }

    /**
     * Server to client: the card asked for, or why not.
     *
     * @param error a key under {@code trainercards.error.}, or empty when {@code card} is set
     */
    public record CardResponse(String target, @Nullable CardInfo card, String error) implements CustomPacketPayload {
        public static final Type<CardResponse> TYPE = new Type<>(TrainerCards.id("card"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CardResponse> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUtf(p.target, 64);
                    buf.writeBoolean(p.card != null);
                    if (p.card != null) {
                        p.card.write(buf);
                    }
                    buf.writeUtf(p.error, 64);
                },
                buf -> new CardResponse(buf.readUtf(64), buf.readBoolean() ? CardInfo.read(buf) : null, buf.readUtf(64)));

        @Override
        public Type<CardResponse> type() {
            return TYPE;
        }
    }
}
