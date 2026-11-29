package io.github.whosthatdeveloper.trainercards.client;

import org.jetbrains.annotations.Nullable;

/** The client platform, set by the loader's client entry point. */
public final class ClientPlatforms {

    @Nullable
    private static ClientPlatform active;

    private ClientPlatforms() {
    }

    public static void set(@Nullable ClientPlatform platform) {
        active = platform;
    }

    @Nullable
    public static ClientPlatform get() {
        return active;
    }
}
