package io.github.whosthatdeveloper.trainercards.card;

/** The card's fixed words, translated by the game (or in English by the preview tool). */
@FunctionalInterface
public interface Labels {

    /** @param key a key under {@code trainercards.card.}, such as {@code level} */
    String get(String key, Object... args);
}
