package io.github.whosthatdeveloper.trainercards.cobblemon;

import com.cobblemon.mod.common.api.pokeball.PokeBalls;
import com.cobblemon.mod.common.api.pokedex.CaughtCount;
import com.cobblemon.mod.common.api.pokedex.SeenCount;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.client.gui.PokemonGuiUtilsKt;
import com.cobblemon.mod.common.client.gui.ProfileTransformType;
import com.cobblemon.mod.common.client.render.models.blockbench.FloatingState;
import com.cobblemon.mod.common.entity.PoseType;
import com.cobblemon.mod.common.pokeball.PokeBall;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.pokemon.RenderablePokemon;
import com.cobblemon.mod.common.pokemon.Species;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.whosthatdeveloper.trainercards.client.ClientPlatform;
import io.github.whosthatdeveloper.trainercards.platform.MonInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/** Cobblemon, client side. The same on NeoForge and Fabric. */
public final class CobblemonClientPlatform implements ClientPlatform {

    @Override
    public String name() {
        return "Cobblemon";
    }

    @Override
    public List<MonInfo> ownParty() {
        List<MonInfo> out = new ArrayList<>();
        for (Pokemon p : CobblemonClient.INSTANCE.getStorage().getParty().getSlots()) {
            if (p != null) {
                out.add(CobblemonMons.info(p, true));
            }
        }
        return out;
    }

    @Override
    public int[] ownDex() {
        try {
            var dex = CobblemonClient.INSTANCE.getClientPokedexData();
            Integer caught = dex.getGlobalCalculatedValue(CaughtCount.INSTANCE);
            Integer seen = dex.getGlobalCalculatedValue(SeenCount.INSTANCE);
            return new int[]{caught == null ? -1 : caught, seen == null ? -1 : seen};
        } catch (RuntimeException e) {
            return new int[]{-1, -1};
        }
    }

    @Override
    @Nullable
    public Model model(MonInfo mon) {
        RenderablePokemon renderable;
        if (mon.local() instanceof Pokemon p) {
            renderable = p.asRenderablePokemon();
        } else {
            ResourceLocation id = ResourceLocation.tryBuild("cobblemon", mon.species());
            Species species = id == null ? null : PokemonSpecies.getByIdentifier(id);
            if (species == null) {
                return null;
            }
            renderable = new RenderablePokemon(species, new LinkedHashSet<>(mon.aspects()), ItemStack.EMPTY);
        }
        FloatingState state = new FloatingState();
        // A three-quarter view, as in Cobblemon's own party screen.
        Quaternionf rotation = new Quaternionf().rotationXYZ((float) Math.toRadians(13), (float) Math.toRadians(35), 0);
        return (graphics, x, y, size) -> {
            PoseStack pose = graphics.pose();
            pose.pushPose();
            pose.translate(x, y, 0);
            Lighting.setupForEntityInInventory();
            PokemonGuiUtilsKt.drawProfilePokemon(renderable, pose, rotation, PoseType.PROFILE, state, 0F, size / 2F,
                    ProfileTransformType.PROFILE, false, 1F, 1F, 1F, 1F, 0F, 0F, 15);
            graphics.flush();
            Lighting.setupFor3DItems();
            pose.popPose();
        };
    }

    @Override
    @Nullable
    public ResourceLocation sprite(MonInfo mon) {
        // Cobblemon draws everything from models; there are no 2D sprites to fall back on.
        return null;
    }

    @Override
    public ItemStack ball(MonInfo mon) {
        ResourceLocation id = ResourceLocation.tryParse(mon.ball());
        PokeBall ball = id == null ? null : PokeBalls.getPokeBall(id);
        return ball == null ? ItemStack.EMPTY : ball.stack(1);
    }
}
