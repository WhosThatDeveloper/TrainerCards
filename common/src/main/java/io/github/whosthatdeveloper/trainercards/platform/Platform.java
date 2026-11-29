package io.github.whosthatdeveloper.trainercards.platform;

import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** A Pokémon mod, server side: reads a player's party for someone else's card. Called on the server thread. */
public interface Platform {

    /** "Pixelmon" or "Cobblemon", shown on the card. */
    String name();

    /** The filled party slots, in order, with stats. Eggs come back as {@link MonInfo#egg}. */
    List<MonInfo> party(ServerPlayer player);

    /** {caught, seen}; -1 for either if unknown. */
    int[] dex(ServerPlayer player);
}
