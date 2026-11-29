package io.github.whosthatdeveloper.trainercards.net;

import java.util.function.Consumer;

/**
 * Where packets for the client go. The packets are registered on both sides, but the client code must not load on a
 * dedicated server, so the client entry point fills these in.
 */
public final class ClientHandlers {

    public static volatile Consumer<Payloads.ServerHello> hello = p -> {
    };
    public static volatile Consumer<Payloads.CardResponse> card = p -> {
    };

    private ClientHandlers() {
    }
}
