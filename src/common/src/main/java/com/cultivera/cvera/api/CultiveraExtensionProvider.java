package com.cultivera.cvera.api;

/** ServiceLoader entry point. Called once per physical launch before content registration. */
public interface CultiveraExtensionProvider {
    /** Current API major version. */
    int API_MAJOR = 1;

    /** Stable, namespaced ID used for diagnostics and provider isolation. */
    String ownerId();

    /** Declares strategies and data only. Game objects use the provider's own loader events. */
    void register(RegistrationContext context);
}
