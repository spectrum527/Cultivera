package com.cultivera.cvera.catalog;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Animated still/flowing sprite paths and ARGB tints for all registered Cultivera fluids. */
public final class FluidVisuals {
    private static final Map<String, Appearance> ALL = read();

    private FluidVisuals() {}

    /** Client sprite paths (relative to {@code cvera:}) and ARGB tint for one fluid family. */
    public record Appearance(String style, String still, String flow, int tint) {}

    /** All generated fluid visual records keyed by local fluid registry path. */
    public static Map<String, Appearance> all() {
        return ALL;
    }

    /**
     * Looks up visual appearance by local fluid path, falling back to the path prefix archetype.
     */
    public static Appearance of(String path) {
        var found = ALL.get(path);
        if (found != null) return found;
        String style =
                path.equals("ethanol")
                        ? "ethanol"
                        : path.startsWith("sauce/")
                                ? "sauce"
                                : path.startsWith("porridge/")
                                        ? "porridge"
                                        : path.startsWith("wine/")
                                                ? "wine"
                                                : path.startsWith("mash/") ? "mash" : "juice";
        return appearance(style, 0xFFFFFFFF);
    }

    private static Appearance appearance(String style, int tint) {
        return new Appearance(
                style, "block/liquid/" + style + "_still", "block/liquid/" + style + "_flow", tint);
    }

    private static Map<String, Appearance> read() {
        var in = FluidVisuals.class.getResourceAsStream("/cvera/fluid_visuals.json");
        if (in == null) throw new IllegalStateException("Missing fluid visuals table");
        var result = new LinkedHashMap<String, Appearance>();
        try (var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            for (var entry : JsonParser.parseReader(reader).getAsJsonObject().entrySet()) {
                var tuple = entry.getValue().getAsJsonArray();
                String style = tuple.get(0).getAsString();
                int tint = Integer.parseUnsignedInt(tuple.get(1).getAsString(), 16);
                result.put(entry.getKey(), appearance(style, tint));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read fluid visuals table", e);
        }
        return Collections.unmodifiableMap(result);
    }
}
