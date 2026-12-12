package com.cultivera.cvera.compat.probe;

import net.minecraft.resources.Identifier;

/** Shared process identifier for Jade and The One Probe, independent of their APIs. */
abstract class ProbeKey {
    private static final Identifier ID = Identifier.tryParse("cvera:process");

    /** The One Probe provider key. */
    public Identifier getID() {
        return ID;
    }

    /** Jade component key. */
    public Identifier getUid() {
        return ID;
    }
}
