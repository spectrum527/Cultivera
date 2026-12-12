package com.cultivera.cvera.api;

import java.util.Map;

/** Read-only loader inventory. Safe to use before registry objects have been bound. */
public interface Environment {
    /** Exact Minecraft version, without the loader suffix. */
    String minecraftVersion();

    /** Immutable map of installed mod IDs to versions. */
    Map<String, String> versions();

    /** True only if a supported bridge exists on the current platform. */
    boolean enabled(String modId);
}
