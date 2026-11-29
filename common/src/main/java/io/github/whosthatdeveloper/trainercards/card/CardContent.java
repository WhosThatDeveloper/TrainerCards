package io.github.whosthatdeveloper.trainercards.card;

import org.jetbrains.annotations.Nullable;

import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Everything one card shows.
 *
 * @param head      the trainer's face (any square size, drawn without smoothing), or null
 * @param slots     the party, in order; only filled slots
 * @param facts     short label/value pairs for the header, such as the Pokédex count and playtime
 * @param watermark the server's branding line, or null
 * @param credit    the mod's own credit line, or null to leave it off
 */
public record CardContent(
        String trainerName,
        @Nullable BufferedImage head,
        List<Slot> slots,
        List<Fact> facts,
        String subtitle,
        @Nullable String watermark,
        @Nullable String credit
) {

    /** @param model the Pokémon's picture, cropped to its outline; null draws a placeholder */
    public record Slot(CardMon mon, @Nullable BufferedImage model, @Nullable BufferedImage ball) {
    }

    public record Fact(String label, String value) {
    }
}
