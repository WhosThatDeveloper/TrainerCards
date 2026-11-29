package io.github.whosthatdeveloper.trainercards.card;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One party slot as the card draws it: plain, already translated strings, so the painter needs no Minecraft classes.
 *
 * @param name      the nickname if there is one, else the species name
 * @param species   the species name, shown under a nickname; null when it would repeat the name
 * @param form      a form label such as "Alolan", or null for the base form
 * @param stats     null when stats are hidden
 */
public record CardMon(
        String name,
        @Nullable String species,
        @Nullable String form,
        int level,
        List<TypeChip> types,
        boolean shiny,
        Gender gender,
        boolean egg,
        @Nullable Stats stats,
        int dex
) {

    public CardMon(String name, @Nullable String species, @Nullable String form, int level, List<TypeChip> types,
                   boolean shiny, Gender gender, boolean egg, @Nullable Stats stats) {
        this(name, species, form, level, types, shiny, gender, egg, stats, 0);
    }

    public enum Gender { MALE, FEMALE, NONE }

    /** @param id lower-case type id, used for its colour; {@code label} is what is printed. */
    public record TypeChip(String id, String label) {
    }

    /** @param ivs HP, Atk, Def, SpA, SpD, Spe */
    public record Stats(@Nullable String nature, @Nullable String ability, int[] ivs, int maxIv) {

        public int ivTotal() {
            int t = 0;
            for (int iv : ivs) {
                t += iv;
            }
            return t;
        }

        public int ivMaxTotal() {
            return maxIv * ivs.length;
        }

        public boolean perfect() {
            return ivTotal() == ivMaxTotal();
        }
    }
}
