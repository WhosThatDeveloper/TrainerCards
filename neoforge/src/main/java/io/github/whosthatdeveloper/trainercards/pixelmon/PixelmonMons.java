package io.github.whosthatdeveloper.trainercards.pixelmon;

import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.api.pokemon.PokemonFactory;
import com.pixelmonmod.pixelmon.api.pokemon.species.Species;
import com.pixelmonmod.pixelmon.api.pokemon.species.Stats;
import com.pixelmonmod.pixelmon.api.pokemon.species.gender.Gender;
import com.pixelmonmod.pixelmon.api.pokemon.stats.BattleStatsType;
import com.pixelmonmod.pixelmon.api.pokemon.stats.IVStore;
import com.pixelmonmod.pixelmon.api.pokemon.type.Type;
import com.pixelmonmod.pixelmon.api.registries.PixelmonSpecies;
import io.github.whosthatdeveloper.trainercards.platform.MonInfo;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Turns a Pixelmon Pokémon into a card slot, and back into a Pokémon to draw. */
public final class PixelmonMons {

    private static final BattleStatsType[] STATS = {BattleStatsType.HP, BattleStatsType.ATTACK, BattleStatsType.DEFENSE,
            BattleStatsType.SPECIAL_ATTACK, BattleStatsType.SPECIAL_DEFENSE, BattleStatsType.SPEED};

    private PixelmonMons() {
    }

    public static MonInfo info(Pokemon p, boolean keepLocal) {
        Object local = keepLocal ? p : null;
        if (p.isEgg()) {
            return MonInfo.egg(local);
        }
        List<MonInfo.TypeInfo> types = new ArrayList<>();
        for (Holder<Type> holder : p.getTypes()) {
            String id = holder.unwrapKey().map(k -> k.location().getPath()).orElse("normal");
            types.add(new MonInfo.TypeInfo(id.toLowerCase(Locale.ROOT), holder.value().name()));
        }
        Stats form = p.getForm();
        boolean baseForm = form == null || form.isDefault() || form.getName().isEmpty();
        Component formName = baseForm ? null : form.getTranslatedName();
        Gender g = p.getGender();
        MonInfo.Gender gender = g == Gender.MALE ? MonInfo.Gender.MALE : g == Gender.FEMALE ? MonInfo.Gender.FEMALE : MonInfo.Gender.NONE;
        IVStore ivs = p.getIVs();
        int[] values = new int[STATS.length];
        for (int i = 0; i < STATS.length; i++) {
            values[i] = ivs.getStat(STATS[i]);
        }
        MonInfo.StatsInfo stats = new MonInfo.StatsInfo(
                p.getNature() == null ? null : p.getNature().getTranslatedName(),
                p.getAbility() == null ? null : p.getAbility().getTranslatedName(),
                values, IVStore.MAX_IVS);
        String ball = "";
        if (p.getBall() != null) {
            ItemStack stack = p.getBall().getBallItem();
            if (!stack.isEmpty()) {
                ball = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            }
        }
        return new MonInfo(
                p.getSpecies().getName(),
                p.getDex(),
                p.getSpecies().getNameTranslation(),
                p.hasNickname() ? p.getNickname() : null,
                baseForm ? "" : form.getName(),
                formName,
                p.getPaletteName() == null ? "" : p.getPaletteName(),
                List.of(),
                p.getPokemonLevel(),
                List.copyOf(types),
                p.isShiny(),
                gender,
                false,
                ball,
                stats,
                local);
    }

    /** Your own Pokémon as it is, or one rebuilt from what the server sent: enough to draw, nothing more. */
    @Nullable
    public static Pokemon pokemon(MonInfo mon) {
        if (mon.local() instanceof Pokemon p) {
            return p;
        }
        Species species = PixelmonSpecies.get(mon.species()).flatMap(v -> v.getValue()).orElse(null);
        if (species == null) {
            return null;
        }
        Pokemon p = PokemonFactory.create(species);
        if (!mon.form().isEmpty()) {
            p.setForm(mon.form());
        }
        p.setGender(switch (mon.gender()) {
            case MALE -> Gender.MALE;
            case FEMALE -> Gender.FEMALE;
            case NONE -> Gender.NONE;
        });
        if (!mon.palette().isEmpty()) {
            p.setPalette(mon.palette());
        } else {
            p.setShiny(mon.shiny());
        }
        return p;
    }
}
