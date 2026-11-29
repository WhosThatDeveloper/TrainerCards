package io.github.whosthatdeveloper.trainercards.net;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Sending packets, which each loader does its own way. The loader entry point sets it with {@code Net.HOLDER.set}. */
public interface Net {

    /** True if this player's client has the mod and can take the packet. */
    boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type);

    void send(ServerPlayer player, CustomPacketPayload payload);

    /** True if the server we're connected to has the mod. Client side only. */
    boolean serverHas(CustomPacketPayload.Type<?> type);

    void sendToServer(CustomPacketPayload payload);

    Holder HOLDER = new Holder();

    final class Holder {
        private Net net;

        public Net get() {
            return net;
        }

        public void set(Net net) {
            this.net = net;
        }
    }

    static Net get() {
        return HOLDER.get();
    }
}
