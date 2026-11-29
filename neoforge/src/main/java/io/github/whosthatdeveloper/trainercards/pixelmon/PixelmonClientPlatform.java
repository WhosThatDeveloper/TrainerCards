package io.github.whosthatdeveloper.trainercards.pixelmon;

import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.api.pokemon.species.dimensions.Dimensions;
import com.pixelmonmod.pixelmon.api.storage.PlayerPartyStorage;
import com.pixelmonmod.pixelmon.client.gui.ScreenHelper;
import com.pixelmonmod.pixelmon.client.storage.ClientStorageManager;
import com.pixelmonmod.pixelmon.entities.pixelmon.PixelmonEntity;
import io.github.whosthatdeveloper.trainercards.TrainerCards;
import io.github.whosthatdeveloper.trainercards.client.ClientPlatform;
import io.github.whosthatdeveloper.trainercards.platform.MonInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Pixelmon, client side. Models are drawn as Pixelmon's own entities, the way its screens draw them. */
public final class PixelmonClientPlatform implements ClientPlatform {

    /** Pixelmon's drawEntity halves the yaw; 360 faces the viewer, so this turns the model a little to its left. */
    private static final float YAW = 300F;

    @Override
    public String name() {
        return "Pixelmon";
    }

    @Override
    public List<MonInfo> ownParty() {
        List<MonInfo> out = new ArrayList<>();
        PlayerPartyStorage party = ClientStorageManager.party();
        if (party != null) {
            for (Pokemon p : party.getAll()) {
                if (p != null) {
                    out.add(PixelmonMons.info(p, true));
                }
            }
        }
        return out;
    }

    @Override
    public int[] ownDex() {
        try {
            var dex = ClientStorageManager.pokedex();
            return dex == null ? new int[]{-1, -1} : new int[]{dex.countCaught(), dex.countSeen()};
        } catch (RuntimeException e) {
            return new int[]{-1, -1};
        }
    }

    @Override
    @Nullable
    public Model model(MonInfo mon) {
        Minecraft mc = Minecraft.getInstance();
        Pokemon pokemon = PixelmonMons.pokemon(mon);
        if (pokemon == null || mc.level == null) {
            return null;
        }
        PixelmonEntity entity = new PixelmonEntity(mc.level, pokemon);
        // As Pixelmon's Pokédex does: standing idle on the ground, or flyers are drawn flat in their flying pose.
        try {
            entity.setAnimation("idle");
            entity.setOnGround(true);
            entity.grounded = true;
            entity.tick();
        } catch (RuntimeException e) {
            TrainerCards.LOGGER.debug("Could not settle the model's pose", e);
        }
        double height = 1;
        Dimensions dims = pokemon.getForm() == null ? null : pokemon.getForm().getDimensions();
        if (dims != null && dims.getHeight() > 0) {
            height = Math.max(0.4, dims.getHeight());
        }
        double h = height;
        return (graphics, x, y, size) -> ScreenHelper.drawEntity(graphics, entity, Math.round(x), Math.round(y),
                (float) (size / h), YAW, 0F);
    }

    @Override
    @Nullable
    public ResourceLocation sprite(MonInfo mon) {
        Pokemon pokemon = PixelmonMons.pokemon(mon);
        return pokemon == null ? null : pokemon.getSprite();
    }

    @Override
    public ItemStack ball(MonInfo mon) {
        ResourceLocation id = ResourceLocation.tryParse(mon.ball());
        if (id == null) {
            return ItemStack.EMPTY;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }
}
