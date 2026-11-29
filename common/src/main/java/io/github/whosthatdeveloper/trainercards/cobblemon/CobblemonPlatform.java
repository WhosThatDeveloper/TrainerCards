package io.github.whosthatdeveloper.trainercards.cobblemon;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokedex.CaughtCount;
import com.cobblemon.mod.common.api.pokedex.PokedexManager;
import com.cobblemon.mod.common.api.pokedex.SeenCount;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.whosthatdeveloper.trainercards.platform.MonInfo;
import io.github.whosthatdeveloper.trainercards.platform.Platform;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** Cobblemon, server side. Loaded by name only when Cobblemon is installed. */
public class CobblemonPlatform implements Platform {

    @Override
    public String name() {
        return "Cobblemon";
    }

    @Override
    public List<MonInfo> party(ServerPlayer player) {
        List<MonInfo> out = new ArrayList<>();
        for (Pokemon p : Cobblemon.INSTANCE.getStorage().getParty(player)) {
            if (p != null) {
                out.add(CobblemonMons.info(p, false));
            }
        }
        return out;
    }

    @Override
    public int[] dex(ServerPlayer player) {
        try {
            PokedexManager dex = Cobblemon.INSTANCE.getPlayerDataManager().getPokedexData(player);
            Integer caught = dex.getGlobalCalculatedValue(CaughtCount.INSTANCE);
            Integer seen = dex.getGlobalCalculatedValue(SeenCount.INSTANCE);
            return new int[]{caught == null ? -1 : caught, seen == null ? -1 : seen};
        } catch (RuntimeException e) {
            return new int[]{-1, -1};
        }
    }
}
