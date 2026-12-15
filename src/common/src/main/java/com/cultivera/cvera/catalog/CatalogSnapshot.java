package com.cultivera.cvera.catalog;

import com.cultivera.cvera.catalog.Profiles.*;
import com.cultivera.cvera.catalog.Profiles.Process;
import java.util.*;

/** One immutable catalog generation. Capture this once for each batch or menu refresh. */
public final class CatalogSnapshot {
    private final long generation;
    private final Map<String, Sample> samples;
    private final Map<String, Food> foods, cans;
    private final Map<String, Liquid> liquids, servings;
    private final Map<String, Map<String, Liquid>> bySource;
    private final Map<String, Machine> machines;
    private final Map<String, Wine> wines;
    private final Map<String, Still> stills;
    private final Map<String, Brew> brews;
    private final Map<String, Crop> crops;
    private final Map<String, Container> containers;
    private final Map<String, List<Effect>> effects;
    private final Map<String, Map<String, Integer>> boosters;
    private final Map<String, List<Process>> processes;
    private final Map<String, Set<String>> tags;

    record Source(String recipe, Ingredient ingredient) {}

    private final Map<Source, Set<String>> substitutes;
    private final Map<String, String> profiles;
    private final Set<String> products;
    private final Map<String, Map<String, List<Process>>> byInput;

    private static <T> Map<String, T> freeze(Map<String, T> values) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    private static <T> Map<String, List<T>> lists(Map<String, List<T>> values) {
        var result = new TreeMap<String, List<T>>();
        values.forEach((key, list) -> result.put(key, List.copyOf(list)));
        return freeze(result);
    }

    private static <T> Map<String, Map<String, T>> nested(Map<String, Map<String, T>> values) {
        var result = new TreeMap<String, Map<String, T>>();
        values.forEach((key, map) -> result.put(key, freeze(map)));
        return freeze(result);
    }

    CatalogSnapshot(CatalogCompiler.Build b, long generation) {
        this.generation = generation;
        var packaged = new HashSet<>(b.cans.keySet());
        var byPackage = new LinkedHashMap<String, Liquid>();
        b.liquids.values().forEach(l -> byPackage.put(l.filled(), l));
        servings = freeze(byPackage);
        packaged.addAll(servings.keySet());
        b.wines.values().forEach(w -> packaged.add(w.bottle()));
        products = Set.copyOf(packaged);
        samples = freeze(b.samples);
        foods = freeze(b.foods);
        cans = freeze(b.cans);
        liquids = freeze(b.liquids);
        bySource = nested(b.bySource);
        machines = freeze(b.machines);
        wines = freeze(b.wines);
        brews = freeze(b.brews);
        stills = freeze(b.stills);
        crops = freeze(b.crops);
        containers = freeze(b.containers);
        effects = lists(b.effects);
        boosters = nested(b.boosters);
        processes = lists(b.processes);
        tags = freeze(b.tags);
        substitutes = Map.copyOf(b.substitutes);
        profiles = freeze(b.profiles);
        var index = new TreeMap<String, Map<String, List<Process>>>();
        processes.forEach(
                (machine, recipes) -> {
                    var positions = new TreeMap<String, List<Process>>();
                    for (var recipe : recipes) {
                        var keys = new LinkedHashSet<String>();
                        for (var input : recipe.inputs())
                            keys.addAll(
                                    input.tag()
                                            ? tags.getOrDefault(input.key(), Set.of())
                                            : Set.of(input.key()));
                        for (var input : recipe.fluids()) keys.add(input.fluid());
                        for (var key : keys)
                            positions.computeIfAbsent(key, k -> new ArrayList<>()).add(recipe);
                    }
                    index.put(machine, lists(positions));
                });
        byInput = freeze(index);
    }

    /** Monotonically increasing across accepted reloads within this logical session. */
    public long generation() {
        return generation;
    }

    /** Chamber samples by exact source item. */
    public Map<String, Sample> samples() {
        return samples;
    }

    /** All consumable raw items, including those ineligible for canning. */
    public Map<String, Food> foods() {
        return foods;
    }

    /** Canning recipes keyed by the filled can. */
    public Map<String, Food> cans() {
        return cans;
    }

    /** Meal-flask eligible fluids only. */
    public Map<String, Liquid> liquids() {
        return liquids;
    }

    /** Nutrition by filled bottle or bowl ID. Excludes wine and empty containers. */
    public Liquid serving(String item) {
        return servings.get(item);
    }

    /** Juices, sauces and porridges by exact source, or null on a miss. */
    public Liquid liquid(String type, String source) {
        return bySource.getOrDefault(type, Map.of()).get(source);
    }

    /** Base machine costs by qualified ID. */
    public Map<String, Machine> machines() {
        return machines;
    }

    /** Finished wines by fluid ID. */
    public Map<String, Wine> wines() {
        return wines;
    }

    /** Barrel recipes keyed by recipe ID, including mash but excluding brandy. */
    public Map<String, Brew> brews() {
        return brews;
    }

    /** Distillation recipes keyed by source fluid. */
    public Map<String, Still> stills() {
        return stills;
    }

    /** Crop definitions by block ID. */
    public Map<String, Crop> crops() {
        return crops;
    }

    /** Exact container mappings by filled item. Bowls are served by the cooker. */
    public Map<String, Container> containers() {
        return containers;
    }

    /** Ordered side effects of one food or liquid serving. */
    public List<Effect> effects(String key) {
        return effects.getOrDefault(key, List.of());
    }

    /** mB of booster per operation. Zero means not accepted. */
    public int boosterMb(String machine, String fluid) {
        return boosters.getOrDefault(machine, Map.of()).getOrDefault(fluid, 0);
    }

    /** Allowed booster fluids and doses by machine. */
    public Map<String, Map<String, Integer>> boosters() {
        return boosters;
    }

    /** Processes per machine with exact matches first. */
    public Map<String, List<Process>> processes() {
        return processes;
    }

    /** Indexed candidates by exact input item or fluid key. */
    public List<Process> processes(String machine, String input) {
        return byInput.getOrDefault(machine, Map.of()).getOrDefault(input, List.of());
    }

    /** All currently permitted, interchangeable IDs. Count and source remain bound to one batch. */
    public Set<String> candidates(String recipe, Ingredient requirement) {
        if (requirement.tag()) return tags.getOrDefault(requirement.key(), Set.of());
        return substitutes.getOrDefault(new Source(recipe, requirement), Set.of(requirement.key()));
    }

    /** Tests a single source. One batch must take the full count from that same source. */
    public boolean accepts(String recipe, Ingredient requirement, String input) {
        return candidates(recipe, requirement).contains(input);
    }

    /** Canonical active schema records by profile ID. No mutable JSON nodes are exposed. */
    public Map<String, String> profiles() {
        return profiles;
    }

    /** Resolved tag membership used by this generation. */
    public Map<String, Set<String>> tags() {
        return tags;
    }

    Set<String> products() {
        return products;
    }
}
