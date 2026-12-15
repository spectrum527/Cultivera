package com.cultivera.cvera.compat.wikiera;

import com.cultivera.cvera.catalog.CatalogSnapshot;
import com.cultivera.cvera.catalog.Catalogs;
import com.google.gson.JsonParser;
import com.wikiera.core.api.EraWikiProvider;
import com.wikiera.core.loader.WikiJsonLoader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;

/**
 * Adds localized pages for installed food products only. Wikiera filters book dependencies, but
 * entries in a shared book need the same eligibility check as their registered containers.
 */
public final class CultiveraWikiProvider implements EraWikiProvider {
    private static final String ROOT = "/assets/cvera/era_wiki/conditional/";

    private CatalogSnapshot observed;
    private long revision;

    /** Refresh conditional pages when a new client catalog arrives, including after a reload. */
    public synchronized long contentRevision() {
        var current = Catalogs.client();
        if (observed != current) {
            observed = current;
            revision++;
        }
        return revision;
    }

    @Override
    public void register(WikiBuilder builder) {
        var catalog = Catalogs.client();
        var products = new HashSet<>(catalog.cans().keySet());
        catalog.liquids().values().forEach(liquid -> products.add(liquid.filled()));
        catalog.wines().values().forEach(wine -> products.add(wine.bottle()));
        var pages = JsonParser.parseString(read("index")).getAsJsonObject();
        for (var entry : pages.entrySet()) {
            if (!products.contains(entry.getKey())) continue;
            String id = entry.getValue().getAsString();
            for (String language : List.of("zh_cn", "en_us")) {
                String json = read(language + "/" + id);
                builder.addEntry(WikiJsonLoader.parseEntry("cvera", language, id, json));
            }
        }
    }

    private static String read(String name) {
        String path = ROOT + name + ".json";
        try (var stream = CultiveraWikiProvider.class.getResourceAsStream(path)) {
            if (stream == null) throw new IllegalStateException("Missing Wikiera asset " + path);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read Wikiera asset " + path, e);
        }
    }
}
