package com.cultivera.cvera.compat.optional;

import com.cultivera.cvera.api.Environment;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Evaluates audited module versions without linking any optional implementation class. */
public record Modules(String minecraftVersion, Map<String, String> versions)
        implements Environment {
    private static final Map<String, String> CURIOS =
            Map.of(
                    "1.19.2", "5.1.6.4", "1.20.1", "5.14.1", "1.21.1", "9.6.0", "26.1.2", "15.0.0",
                    "26.2", "16.0.0");
    private static final Set<String> CORE = Set.of("minecraft", "cvera", "mhera");

    /** Constructs a snapshot of this launch's versions. */
    public Modules {
        if (!Set.of("1.19.2", "1.20.1", "1.21.1", "26.1.2", "26.2").contains(minecraftVersion))
            throw new IllegalArgumentException("Unsupported Minecraft version " + minecraftVersion);
        versions = Map.copyOf(versions);
    }

    @Override
    public boolean enabled(String modId) {
        if (CORE.contains(modId))
            return true; // Enforced on both physical sides by loader metadata.
        String raw = versions.get(modId);
        if (raw == null || raw.isBlank() || raw.equalsIgnoreCase("unknown")) return false;
        String suffix =
                ("-"
                        + (minecraftVersion.equals("1.19.2") || minecraftVersion.equals("1.20.1")
                                ? "forge"
                                : "neoforge")
                        + "+mc"
                        + minecraftVersion);
        String version =
                raw.endsWith(suffix) ? raw.substring(0, raw.length() - suffix.length()) : raw;
        if (modId.equals("curios")) {
            if (raw.startsWith(minecraftVersion + "-"))
                version = raw.substring(minecraftVersion.length() + 1);
            else if (raw.endsWith("+" + minecraftVersion))
                version = raw.substring(0, raw.length() - minecraftVersion.length() - 1);
        }
        return switch (modId) {
            case "farmersdelight" -> !minecraftVersion.startsWith("26.");
            case "kaleidoscope_cookery" ->
                    Set.of("1.20.1", "1.21.1").contains(minecraftVersion)
                            && version.equals("1.7.0");
            case "kaleidoscope_tavern" ->
                    Set.of("1.20.1", "1.21.1").contains(minecraftVersion)
                            && version.equals("1.2.0");
            case "ecera", "wikiera" -> Set.of("3.1.0", "3.2.5", "3.9.9").contains(version);
            case "curios" -> version.equals(CURIOS.get(minecraftVersion));
            default -> true;
        };
    }

    /** Only modules introducing new registry keys belong in the content handshake. */
    public Map<String, String> contentBranches() {
        var result = new TreeMap<String, String>();
        for (String id : Set.of("farmersdelight", "kaleidoscope_cookery", "kaleidoscope_tavern"))
            if (enabled(id)) result.put(id, versions.get(id));
        return Map.copyOf(result);
    }
}
