package com.cultivera.cvera;

import java.util.Set;
import net.minecraft.nbt.CompoundTag;

/** Version-specific NBT reads with the same defaults as untyped legacy save files. */
public final class SaveTags {
    private SaveTags() {}

    /** Read the saved int value or its empty default. */
    public static int getInt(CompoundTag tag, String key) {
        return tag.getInt(key);
    }

    /** Read the saved double value or its empty default. */
    public static double getDouble(CompoundTag tag, String key) {
        return tag.getDouble(key);
    }

    /** Read the saved string value or its empty default. */
    public static String getString(CompoundTag tag, String key) {
        return tag.getString(key);
    }

    /** Read the saved boolean value or its empty default. */
    public static boolean getBoolean(CompoundTag tag, String key) {
        return tag.getBoolean(key);
    }

    /** Read the saved intarray value or its empty default. */
    public static int[] getIntArray(CompoundTag tag, String key) {
        return tag.getIntArray(key);
    }

    /** Read the saved compound value or its empty default. */
    public static CompoundTag getCompound(CompoundTag tag, String key) {
        return tag.getCompound(key);
    }

    /** Top-level keys only. */
    public static Set<String> keys(CompoundTag tag) {
        return tag.getAllKeys();
    }
}
