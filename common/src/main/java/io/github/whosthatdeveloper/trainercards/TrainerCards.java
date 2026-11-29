package io.github.whosthatdeveloper.trainercards;

import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shared constants. Each loader has its own entry point (neoforge/, fabric/), which calls into the rest. */
public final class TrainerCards {

    public static final String MOD_ID = "trainercards";
    public static final Logger LOGGER = LoggerFactory.getLogger("Trainer Cards");

    private TrainerCards() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
