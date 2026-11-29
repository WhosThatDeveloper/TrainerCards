package io.github.whosthatdeveloper.trainercards.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.whosthatdeveloper.trainercards.TrainerCards;
import io.github.whosthatdeveloper.trainercards.card.CardFonts;
import io.github.whosthatdeveloper.trainercards.card.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The themes in the loaded resource packs: every {@code assets/<namespace>/trainercards/themes/<name>.json}. Read
 * fresh each time the card screen opens, so a changed resource pack shows up without a restart.
 */
public final class Themes {

    public static final String DEFAULT = "trainercards:midnight";
    /** The built-in themes, in the order the screen cycles through them. Pack themes come after. */
    private static final List<String> BUILT_IN = List.of("midnight", "ember", "ocean", "meadow", "holo", "paper", "overworld");

    @Nullable
    private static CardFonts builtInFonts;

    private Themes() {
    }

    /** All themes, built-in ones first. */
    public static LinkedHashMap<String, Theme> load() {
        ResourceManager rm = Minecraft.getInstance().getResourceManager();
        Map<String, JsonObject> raw = new HashMap<>();
        for (Map.Entry<ResourceLocation, Resource> e : rm.listResources("trainercards/themes", rl -> rl.getPath().endsWith(".json")).entrySet()) {
            ResourceLocation rl = e.getKey();
            String path = rl.getPath().substring("trainercards/themes/".length(), rl.getPath().length() - ".json".length());
            try (Reader reader = e.getValue().openAsReader()) {
                raw.put(rl.getNamespace() + ":" + path, JsonParser.parseReader(reader).getAsJsonObject());
            } catch (IOException | RuntimeException ex) {
                TrainerCards.LOGGER.warn("Skipping theme {}: {}", rl, ex.toString());
            }
        }
        List<String> ids = new ArrayList<>();
        for (String b : BUILT_IN) {
            if (raw.containsKey("trainercards:" + b)) {
                ids.add("trainercards:" + b);
            }
        }
        raw.keySet().stream().filter(id -> !ids.contains(id)).sorted().forEach(ids::add);
        LinkedHashMap<String, Theme> out = new LinkedHashMap<>();
        for (String id : ids) {
            JsonObject json = resolve(id, raw, new HashSet<>());
            if (json == null) {
                continue;
            }
            String key = "trainercards.theme." + id.replace(':', '.');
            if (I18n.exists(key)) {
                json.addProperty("name", I18n.get(key));
            }
            out.put(id, Theme.parse(id, json));
        }
        return out;
    }

    /** The theme's JSON with its {@code parent} chain merged in. */
    @Nullable
    private static JsonObject resolve(String id, Map<String, JsonObject> raw, Set<String> seen) {
        JsonObject json = raw.get(id);
        if (json == null || !seen.add(id)) {
            return null;
        }
        if (json.has("parent") && json.get("parent").isJsonPrimitive()) {
            String parentId = json.get("parent").getAsString();
            if (!parentId.contains(":")) {
                parentId = "trainercards:" + parentId;
            }
            JsonObject parent = resolve(parentId, raw, seen);
            if (parent != null) {
                parent.remove("name");
                JsonObject child = json.deepCopy();
                child.remove("parent");
                return Theme.merge(parent, child);
            }
        }
        return json.deepCopy();
    }

    /** Opens a resource by id ({@code namespace:path}), or returns null if there is none. */
    @Nullable
    public static InputStream open(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) {
            return null;
        }
        Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(rl);
        try {
            return res.isPresent() ? res.get().open() : null;
        } catch (IOException e) {
            return null;
        }
    }

    @Nullable
    public static BufferedImage image(String id) {
        try (InputStream in = open(id)) {
            return in == null ? null : ImageIO.read(in);
        } catch (IOException e) {
            return null;
        }
    }

    /** Poppins, the card's own font, from this mod's assets (so a resource pack can replace it). */
    public static CardFonts builtInFonts() {
        if (builtInFonts == null) {
            try {
                builtInFonts = new CardFonts(font("regular"), font("semibold"), font("bold"), font("extrabold"));
            } catch (IOException e) {
                TrainerCards.LOGGER.error("Could not load the card font; using the system font", e);
                java.awt.Font sans = new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.PLAIN, 12);
                java.awt.Font bold = sans.deriveFont(java.awt.Font.BOLD);
                return new CardFonts(sans, bold, bold, bold);
            }
        }
        return builtInFonts;
    }

    private static java.awt.Font font(String weight) throws IOException {
        InputStream in = open("trainercards:fonts/poppins-" + weight + ".ttf");
        if (in == null) {
            throw new IOException("Missing font poppins-" + weight);
        }
        return CardFonts.read(in);
    }
}
