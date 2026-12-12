package com.cultivera.cvera.catalog;

import com.cultivera.cvera.api.*;
import com.google.gson.JsonObject;
import java.util.*;
import org.slf4j.LoggerFactory;

/**
 * Frozen bindings. Each extension stages declarations independently before merging into the launch.
 */
public final class Extensions {
    private final Map<String, CropAdapter> crops = new TreeMap<>();
    private final Map<String, KitchenRecipeAdapter<?>> kitchens = new TreeMap<>();
    private final Map<String, FoodEffectHandler> effects = new TreeMap<>();
    private final Map<String, ContainerAdapter<?>> containers = new TreeMap<>();
    private final Map<String, MachineProcess> machines = new TreeMap<>();
    final Map<String, List<JsonObject>> profiles = new TreeMap<>();

    Extensions() {}

    /** Crop harvesting and replanting policies. */
    public Map<String, CropAdapter> crops() {
        return Collections.unmodifiableMap(crops);
    }

    /** Additional recipe adapters keyed by recipe type. */
    public Map<String, KitchenRecipeAdapter<?>> kitchens() {
        return Collections.unmodifiableMap(kitchens);
    }

    /** Trusted, server-only food actions. */
    public Map<String, FoodEffectHandler> effects() {
        return Collections.unmodifiableMap(effects);
    }

    /** Stack-aware container adapters. */
    public Map<String, ContainerAdapter<?>> containers() {
        return Collections.unmodifiableMap(containers);
    }

    /** Machine constraints and transaction callbacks. */
    public Map<String, MachineProcess> machines() {
        return Collections.unmodifiableMap(machines);
    }

    static Extensions load(
            Environment env, Schema schema, Iterable<CultiveraExtensionProvider> providers) {
        var log = LoggerFactory.getLogger(Extensions.class);
        Extensions target = new Extensions();
        var iterator = providers.iterator();
        for (int i = 0; i < 1024; i++) {
            try {
                if (!iterator.hasNext()) break;
                var provider = iterator.next();
                String owner = Schema.key(provider.ownerId());
                if (target.profiles.containsKey(owner))
                    throw new IllegalArgumentException("Duplicate owner " + owner);
                var stage = new Stage(env, schema);
                try {
                    provider.register(stage);
                } finally {
                    stage.closed = true;
                }
                stage.merge(owner, target);
            } catch (RuntimeException | LinkageError | ServiceConfigurationError e) {
                log.warn("Skipped Cultivera extension during registration", e);
            }
        }
        return target;
    }

    private static final class Stage implements RegistrationContext {
        private final Environment environment;
        private final Schema schema;
        private final Thread owner = Thread.currentThread();
        private boolean closed;
        private final Extensions bindings = new Extensions();
        private final Map<String, JsonObject> entries = new TreeMap<>();

        Stage(Environment environment, Schema schema) {
            this.environment = environment;
            this.schema = schema;
        }

        private void writable() {
            if (Thread.currentThread() != owner || closed)
                throw new IllegalStateException("Outside registration callback");
        }

        private <T> void put(Map<String, T> table, String id, T value) {
            writable();
            if (table.putIfAbsent(Schema.key(id), Objects.requireNonNull(value)) != null)
                throw new IllegalArgumentException("Duplicate binding " + id);
        }

        @Override
        public Environment environment() {
            return environment;
        }

        @Override
        public void profile(String json) {
            writable();
            JsonObject doc = Schema.parse(json);
            schema.validate(doc);
            put(entries, Schema.string(doc, "id"), doc);
        }

        @Override
        public void crop(String id, CropAdapter adapter) {
            put(bindings.crops, id, adapter);
        }

        @Override
        public void kitchen(String id, KitchenRecipeAdapter<?> adapter) {
            put(bindings.kitchens, id, adapter);
        }

        @Override
        public void effect(String id, FoodEffectHandler handler) {
            put(bindings.effects, id, handler);
        }

        @Override
        public void container(String id, ContainerAdapter<?> adapter) {
            put(bindings.containers, id, adapter);
        }

        @Override
        public void machine(String id, MachineProcess process) {
            put(bindings.machines, id, process);
        }

        private void check(Map<String, ?> target, Map<String, ?> local) {
            if (!Collections.disjoint(target.keySet(), local.keySet()))
                throw new IllegalArgumentException("Duplicate provider key");
        }

        void merge(String owner, Extensions target) {
            check(target.crops, bindings.crops);
            check(target.kitchens, bindings.kitchens);
            check(target.containers, bindings.containers);
            check(target.effects, bindings.effects);
            check(target.machines, bindings.machines);
            target.crops.putAll(bindings.crops);
            target.kitchens.putAll(bindings.kitchens);
            target.containers.putAll(bindings.containers);
            target.effects.putAll(bindings.effects);
            target.machines.putAll(bindings.machines);
            target.profiles.put(owner, List.copyOf(entries.values()));
        }
    }
}
