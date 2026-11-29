package io.github.whosthatdeveloper.trainercards.platform;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * One party slot: what the card shows, plus what the client needs to draw the Pokémon's model. The server sends only
 * this, never the whole Pokémon. Names are components, so they are translated on the viewer's client.
 *
 * @param species  the species id without a namespace, e.g. {@code vulpix}
 * @param form     the form id, empty for the base form
 * @param formName the form's display name, or null for the base form
 * @param palette  Pixelmon's palette name; empty on Cobblemon
 * @param aspects  Cobblemon's aspects, which pick the model and texture; empty on Pixelmon
 * @param ball     the Poké Ball's item id, or empty if unknown
 * @param stats    null when the owner hides their stats
 * @param local    the platform's own Pokémon object, for a card of your own party; never sent
 */
public record MonInfo(
        String species,
        int dex,
        Component speciesName,
        @Nullable Component nickname,
        String form,
        @Nullable Component formName,
        String palette,
        List<String> aspects,
        int level,
        List<TypeInfo> types,
        boolean shiny,
        Gender gender,
        boolean egg,
        String ball,
        @Nullable StatsInfo stats,
        @Nullable Object local
) {

    public enum Gender { MALE, FEMALE, NONE }

    public record TypeInfo(String id, Component name) {
    }

    /** @param ivs HP, Attack, Defence, Sp. Atk, Sp. Def, Speed */
    public record StatsInfo(@Nullable Component nature, @Nullable Component ability, int[] ivs, int maxIv) {
    }

    public MonInfo withoutStats() {
        return new MonInfo(species, dex, speciesName, nickname, form, formName, palette, aspects, level, types, shiny,
                gender, egg, ball, null, local);
    }

    /** An egg shows nothing of what is inside. */
    public static MonInfo egg(@Nullable Object local) {
        return new MonInfo("egg", 0, Component.translatable("trainercards.card.egg"), null, "", null, "", List.of(), 1,
                List.of(), false, Gender.NONE, true, "", null, local);
    }

    public void write(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(species, 128);
        buf.writeVarInt(dex);
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, speciesName);
        writeOptional(buf, nickname);
        buf.writeUtf(form, 128);
        writeOptional(buf, formName);
        buf.writeUtf(palette, 128);
        buf.writeVarInt(aspects.size());
        aspects.forEach(a -> buf.writeUtf(a, 128));
        buf.writeVarInt(level);
        buf.writeVarInt(types.size());
        for (TypeInfo t : types) {
            buf.writeUtf(t.id(), 64);
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, t.name());
        }
        buf.writeBoolean(shiny);
        buf.writeEnum(gender);
        buf.writeBoolean(egg);
        buf.writeUtf(ball, 128);
        buf.writeBoolean(stats != null);
        if (stats != null) {
            writeOptional(buf, stats.nature());
            writeOptional(buf, stats.ability());
            buf.writeVarIntArray(stats.ivs());
            buf.writeVarInt(stats.maxIv());
        }
    }

    public static MonInfo read(RegistryFriendlyByteBuf buf) {
        String species = buf.readUtf(128);
        int dex = buf.readVarInt();
        Component speciesName = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
        Component nickname = readOptional(buf);
        String form = buf.readUtf(128);
        Component formName = readOptional(buf);
        String palette = buf.readUtf(128);
        int na = buf.readVarInt();
        if (na > 64) {
            throw new IllegalArgumentException("Too many aspects: " + na);
        }
        List<String> aspects = new ArrayList<>();
        for (int i = 0; i < na; i++) {
            aspects.add(buf.readUtf(128));
        }
        int level = buf.readVarInt();
        int nt = buf.readVarInt();
        if (nt > 4) {
            throw new IllegalArgumentException("Too many types: " + nt);
        }
        List<TypeInfo> types = new ArrayList<>();
        for (int i = 0; i < nt; i++) {
            types.add(new TypeInfo(buf.readUtf(64), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf)));
        }
        boolean shiny = buf.readBoolean();
        Gender gender = buf.readEnum(Gender.class);
        boolean egg = buf.readBoolean();
        String ball = buf.readUtf(128);
        StatsInfo stats = null;
        if (buf.readBoolean()) {
            Component nature = readOptional(buf);
            Component ability = readOptional(buf);
            int[] ivs = buf.readVarIntArray(6);
            int max = buf.readVarInt();
            stats = new StatsInfo(nature, ability, ivs, max);
        }
        return new MonInfo(species, dex, speciesName, nickname, form, formName, palette, List.copyOf(aspects), level,
                List.copyOf(types), shiny, gender, egg, ball, stats, null);
    }

    private static void writeOptional(RegistryFriendlyByteBuf buf, @Nullable Component c) {
        buf.writeBoolean(c != null);
        if (c != null) {
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, c);
        }
    }

    @Nullable
    private static Component readOptional(RegistryFriendlyByteBuf buf) {
        return buf.readBoolean() ? ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf) : null;
    }
}
