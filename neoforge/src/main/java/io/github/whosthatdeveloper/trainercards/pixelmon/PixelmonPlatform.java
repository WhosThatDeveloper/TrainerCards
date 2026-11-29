package io.github.whosthatdeveloper.trainercards.pixelmon;

import com.pixelmonmod.pixelmon.api.pokedex.PokeDexStorageProxy;
import com.pixelmonmod.pixelmon.api.pokedex.PokedexStorage;
import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.api.storage.PlayerPartyStorage;
import com.pixelmonmod.pixelmon.api.storage.StorageProxy;
import io.github.whosthatdeveloper.trainercards.platform.MonInfo;
import io.github.whosthatdeveloper.trainercards.platform.Platform;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** Pixelmon, server side. Loaded by name only when Pixelmon is installed. */
public final class PixelmonPlatform implements Platform {

    @Override
    public String name() {
        return "Pixelmon";
    }

    @Override
    public List<MonInfo> party(ServerPlayer player) {
        List<MonInfo> out = new ArrayList<>();
        PlayerPartyStorage party = StorageProxy.getPartyNow(player);
        if (party != null) {
            for (Pokemon p : party.getAll()) {
                if (p != null) {
                    out.add(PixelmonMons.info(p, false));
                }
            }
        }
        return out;
    }

    @Override
    public int[] dex(ServerPlayer player) {
        try {
            PokedexStorage dex = PokeDexStorageProxy.getStorageNow(player);
            return dex == null ? new int[]{-1, -1} : new int[]{dex.countCaught(), dex.countSeen()};
        } catch (RuntimeException e) {
            return new int[]{-1, -1};
        }
    }
}
