package io.github.whosthatdeveloper.trainercards.client;

import io.github.whosthatdeveloper.trainercards.platform.MonInfo;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A Pokémon mod, client side: your own party, and drawing any Pokémon with that mod's own renderer. */
public interface ClientPlatform {

    String name();

    /** Your party's filled slots, in order, each with {@link MonInfo#local} set. Empty if it hasn't synced yet. */
    List<MonInfo> ownParty();

    /** {caught, seen}; -1 for either if unknown. */
    int[] ownDex();

    /**
     * Gets ready to draw this Pokémon's model (for Pixelmon, by making an entity), or returns null if it can't be
     * drawn, such as an unknown species.
     */
    @Nullable
    Model model(MonInfo mon);

    /** A 2D picture of the Pokémon from the mod's own resources, or null if there isn't one. */
    @Nullable
    ResourceLocation sprite(MonInfo mon);

    /** The item for the ball it was caught in, or empty. */
    ItemStack ball(MonInfo mon);

    /** A Pokémon ready to draw. */
    interface Model {

        /**
         * Draws the model with its anchor at (x, y), at about {@code size} GUI pixels tall. The caller finds the
         * real outline afterwards, so this needs to be roughly right, not exact.
         */
        void draw(GuiGraphics graphics, float x, float y, float size);
    }
}
