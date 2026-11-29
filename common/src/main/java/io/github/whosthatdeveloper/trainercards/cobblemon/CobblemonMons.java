package io.github.whosthatdeveloper.trainercards.cobblemon;

import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.Gender;
import com.cobblemon.mod.common.pokemon.IVs;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.whosthatdeveloper.trainercards.platform.MonInfo;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Turns a Cobblemon Pokémon into a card slot. Used on the server, and on the client for your own party. */
public final class CobblemonMons {

    private static final Stats[] STATS = {Stats.HP, Stats.ATTACK, Stats.DEFENCE, Stats.SPECIAL_ATTACK, Stats.SPECIAL_DEFENCE, Stats.SPEED};

    private CobblemonMons() {
    }

    public static MonInfo info(Pokemon p, boolean keepLocal) {
        Object local = keepLocal ? p : null;
        List<MonInfo.TypeInfo> types = new ArrayList<>();
        for (ElementalType type : p.getTypes()) {
            types.add(new MonInfo.TypeInfo(type.getName().toLowerCase(Locale.ROOT), type.getDisplayName()));
        }
        FormData form = p.getForm();
        boolean baseForm = form == p.getSpecies().getStandardForm();
        String formId = baseForm ? "" : form.getName().toLowerCase(Locale.ROOT);
        Component formName = baseForm ? null : formName(form.getName());
        MonInfo.Gender gender = p.getGender() == Gender.MALE ? MonInfo.Gender.MALE
                : p.getGender() == Gender.FEMALE ? MonInfo.Gender.FEMALE : MonInfo.Gender.NONE;
        IVs ivs = p.getIvs();
        int[] values = new int[STATS.length];
        for (int i = 0; i < STATS.length; i++) {
            values[i] = ivs.getOrDefault(STATS[i]);
        }
        MonInfo.StatsInfo stats = new MonInfo.StatsInfo(
                Component.translatable(p.getEffectiveNature().getDisplayName()),
                Component.translatable(p.getAbility().getTemplate().getDisplayName()),
                values, IVs.MAX_VALUE);
        return new MonInfo(
                p.getSpecies().getResourceIdentifier().getPath(),
                p.getSpecies().getNationalPokedexNumber(),
                p.getSpecies().getTranslatedName(),
                p.getNickname(),
                formId,
                formName,
                "",
                List.copyOf(p.getAspects()),
                p.getLevel(),
                List.copyOf(types),
                p.getShiny(),
                gender,
                false,
                p.getCaughtBall().getName().toString(),
                stats,
                local);
    }

    /** Cobblemon's form names are ids like "Alola"; the lang file can name them, else "Alola" becomes "Alolan". */
    private static Component formName(String name) {
        String key = name.toLowerCase(Locale.ROOT).replace(' ', '_');
        String fallback = switch (key) {
            case "alola" -> "Alolan";
            case "galar" -> "Galarian";
            case "hisui" -> "Hisuian";
            case "paldea" -> "Paldean";
            default -> name.isEmpty() ? name : Character.toUpperCase(name.charAt(0)) + name.substring(1);
        };
        return Component.translatableWithFallback("trainercards.form." + key, fallback);
    }
}
