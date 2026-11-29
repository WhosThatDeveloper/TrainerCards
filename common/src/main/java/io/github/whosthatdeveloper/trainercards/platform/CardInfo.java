package io.github.whosthatdeveloper.trainercards.platform;

import net.minecraft.network.RegistryFriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A whole card's data: the trainer and their party. Built on the client for your own card, or by the server for
 * someone else's.
 *
 * @param caught      Pokédex caught count, or -1 if unknown
 * @param seen        Pokédex seen count, or -1 if unknown
 * @param playTicks   time played in ticks, or -1 if unknown
 * @param statsHidden true if the owner hides their stats
 * @param platform    "Pixelmon" or "Cobblemon"
 */
public record CardInfo(
        String name,
        UUID uuid,
        List<MonInfo> party,
        int caught,
        int seen,
        long playTicks,
        boolean statsHidden,
        String platform
) {

    public void write(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(name, 64);
        buf.writeUUID(uuid);
        buf.writeVarInt(party.size());
        party.forEach(m -> m.write(buf));
        buf.writeVarInt(caught + 1);
        buf.writeVarInt(seen + 1);
        buf.writeVarLong(playTicks + 1);
        buf.writeBoolean(statsHidden);
        buf.writeUtf(platform, 64);
    }

    public static CardInfo read(RegistryFriendlyByteBuf buf) {
        String name = buf.readUtf(64);
        UUID uuid = buf.readUUID();
        int n = buf.readVarInt();
        if (n > 6) {
            throw new IllegalArgumentException("Too many party slots: " + n);
        }
        List<MonInfo> party = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            party.add(MonInfo.read(buf));
        }
        int caught = buf.readVarInt() - 1;
        int seen = buf.readVarInt() - 1;
        long play = buf.readVarLong() - 1;
        boolean hidden = buf.readBoolean();
        String platform = buf.readUtf(64);
        return new CardInfo(name, uuid, List.copyOf(party), caught, seen, play, hidden, platform);
    }
}
