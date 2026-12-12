package com.cultivera.cvera.compat.probe;

import net.minecraft.resources.ResourceLocation;

/** Shared process identifier for Jade and The One Probe, independent of their APIs. */
abstract class ProbeKey {
    private static final ResourceLocation ID = ResourceLocation.tryParse("cvera:process");

    /** The One Probe provider key. */
    public ResourceLocation getID() {
        return ID;
    }

    /** Jade component key. */
    public ResourceLocation getUid() {
        return ID;
    }
}
