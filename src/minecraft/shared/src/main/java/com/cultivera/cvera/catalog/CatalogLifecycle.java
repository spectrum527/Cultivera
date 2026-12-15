package com.cultivera.cvera.catalog;

import com.cultivera.cvera.api.RegistryView;
import com.cultivera.cvera.integration.machinera.CanningBridge;
import com.machinera.mhera.content.ChemicalReactionRecipes;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Two-phase reload: read winner resources first, resolve tags only after the server binds them. */
final class CatalogLifecycle {
    private static final Logger LOG = LoggerFactory.getLogger(CatalogLifecycle.class);
    private final RegistryView registry;
    private volatile Map<String, String> pending;
    private long lastBroadcast;

    CatalogLifecycle(RegistryView registry) {
        this.registry = registry;
    }

    void ready() {
        Catalogs.bind(
                registry,
                snapshot -> {
                    if (snapshot == null) CanningBridge.clear();
                    else CanningBridge.install(snapshot);
                });
        if (Catalogs.modules().enabled("kaleidoscope_cookery")
                && registry.item("kaleidoscope_cookery:flour")
                && registry.item("kaleidoscope_cookery:raw_dough")) {
            try (var stream =
                    CatalogLifecycle.class.getResourceAsStream("/cvera/knead_cookery.json")) {
                if (stream == null) throw new IOException("Missing kneading recipe");
                var recipe =
                        ChemicalReactionRecipes.parseJson(
                                "cvera:chemical_reaction/knead_cookery",
                                new String(stream.readAllBytes(), StandardCharsets.UTF_8));
                ChemicalReactionRecipes.registerAddon(recipe);
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read bundled kneading recipe", e);
            }
        }
    }

    void read(ResourceManager resources) {
        var files = new TreeMap<String, String>();
        try {
            var found =
                    resources.listResources(
                            "cvera_profiles", key -> key.getPath().endsWith(".json"));
            if (found.size() > 2048) throw new IOException("More than 2048 profiles");
            int bytes = 0;
            for (var entry : found.entrySet()) {
                try (var in = entry.getValue().open()) {
                    byte[] body = in.readNBytes(16385);
                    bytes += body.length;
                    if (body.length > 16384 || bytes > 4194304)
                        throw new IOException("Profile input too large: " + entry.getKey());
                    files.put(entry.getKey().toString(), new String(body, StandardCharsets.UTF_8));
                }
            }
            pending = Map.copyOf(files);
        } catch (IOException | RuntimeException failure) {
            pending = null;
            LOG.error("Retained Cultivera catalog after data read failure", failure);
        }
    }

    void apply() {
        var files = pending;
        pending = null;
        if (files == null && Catalogs.server().generation() > 0) return;
        try {
            Catalogs.reload(files == null ? Map.of() : files, registry);
        } catch (RuntimeException failure) {
            LOG.error("Rejected Cultivera data pack, retaining previous catalog", failure);
            if (Catalogs.server().generation() == 0) Catalogs.reload(Map.of(), registry);
        }
        var view = Catalogs.server();
        LOG.info(
                "Cultivera active catalog {} has {} samples, {} cans, {} meal fluids and {} wine grades",
                view.generation(),
                view.samples().size(),
                view.cans().size(),
                view.liquids().size(),
                view.wines().size());
    }

    byte[] sync(boolean joining) {
        apply();
        long generation = Catalogs.server().generation();
        if (!joining && lastBroadcast == generation) return new byte[0];
        lastBroadcast = generation;
        return Catalogs.packet(joining);
    }

    void receive(Connection connection, byte[] bytes) {
        if (!connection.isConnected()) return;
        try {
            Catalogs.receive(bytes, registry);
        } catch (RuntimeException failure) {
            LOG.warn("Rejected Cultivera catalog from server", failure);
            connection.disconnect(
                    Component.literal(
                            "Cultivera catalog mismatch. Check farmersdelight, kaleidoscope_cookery and kaleidoscope_tavern."));
        }
    }

    void stopped() {
        pending = null;
        lastBroadcast = 0;
        Catalogs.clear(Catalogs.Side.SERVER);
    }
}
