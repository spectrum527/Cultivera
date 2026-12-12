package com.cultivera.cvera.api;

/** Scoped to a single extension's synchronous registration callback. Later writes are rejected. */
public interface RegistrationContext {
    /** Physical launch environment. */
    Environment environment();

    /** Declares a default schema-1 profile. A server data pack can override its ID. */
    void profile(String json);

    /** Adds a crop adapter under one stable key. */
    void crop(String id, CropAdapter adapter);

    /** Adds a kitchen strategy under one stable key. */
    void kitchen(String id, KitchenRecipeAdapter<?> adapter);

    /** Adds a trusted handler for food effects or drink buffs. */
    void effect(String id, FoodEffectHandler handler);

    /** Adds a container policy for custom stack state. */
    void container(String id, ContainerAdapter<?> adapter);

    /** Adds a machine implementation and process limits. */
    void machine(String id, MachineProcess process);
}
