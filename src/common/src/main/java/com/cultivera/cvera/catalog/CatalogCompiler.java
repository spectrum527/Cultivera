package com.cultivera.cvera.catalog;

import static com.cultivera.cvera.catalog.Schema.*;

import com.cultivera.cvera.api.*;
import com.cultivera.cvera.catalog.Profiles.*;
import com.cultivera.cvera.catalog.Profiles.Process;
import com.cultivera.cvera.compat.optional.Modules;
import com.cultivera.cvera.machine.MachineLayout;
import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Function;
import org.slf4j.LoggerFactory;

final class CatalogCompiler {
    static final int MAX_PROFILES = 2048;
    private final JsonObject data;
    private final Schema schema;
    final Modules modules;
    final Extensions extensions;
    private final Map<String, JsonObject> defaults = new TreeMap<>();
    final Map<String, String> fieldSeeds;
    private final Set<String> buffs = new TreeSet<>();
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger(CatalogCompiler.class);
    private static final String NONE = "cvera:none";
    final CatalogSnapshot plan;

    CatalogCompiler(Modules modules, Iterable<CultiveraExtensionProvider> providers) {
        this.modules = modules;
        try (var in = CatalogCompiler.class.getResourceAsStream("/cvera/catalog.json")) {
            if (in == null) throw new IllegalStateException("Missing generated Cultivera catalog");
            data =
                    JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                            .getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        schema = new Schema(data.getAsJsonObject("rules"));
        extensions = Extensions.load(modules, schema, providers);
        var versions = data.getAsJsonObject("versions");
        for (var e : data.getAsJsonArray("profiles")) {
            var profile = e.getAsJsonObject();
            String id = string(profile, "id");
            if (versions.has(id)
                    && !versions.getAsJsonArray(id)
                            .contains(new JsonPrimitive(modules.minecraftVersion()))) continue;
            if (!enabled(profile)) continue;
            schema.validate(profile);
            unique(defaults, id, profile);
            if (profile.has("buff")) buffs.add(string(profile, "buff"));
        }
        // Keep the physical planting items independent of optional harvest overrides.
        var seeds = new TreeMap<String, String>();
        for (var profile : defaults.values()) {
            if (!string(profile, "kind").equals("crop")) continue;
            var block = string(profile, "block");
            if (block.startsWith("cvera:")) {
                var seed = string(profile, "seed");
                require(seed.startsWith("cvera:"), seed);
                unique(seeds, block, seed);
            }
        }
        fieldSeeds = Map.copyOf(seeds);
        var claimed = new HashSet<String>();
        for (var entry : extensions.profiles.entrySet()) {
            try {
                var stage = new TreeMap<>(defaults);
                var keys = new HashSet<String>();
                for (var profile : entry.getValue()) {
                    if (!enabled(profile)) continue;
                    String key = string(profile, "id");
                    if (claimed.contains(key))
                        throw new IllegalArgumentException("Duplicate extension ID " + key);
                    keys.add(key);
                    if (disabled(profile)) stage.remove(key);
                    else stage.put(key, profile);
                }
                build(stage, null, 0);
                defaults.clear();
                defaults.putAll(stage);
                claimed.addAll(keys);
            } catch (RuntimeException ex) {
                LOG.warn("Ignored incompatible profiles from {}", entry.getKey(), ex);
            }
        }
        plan = build(defaults, null, 0);
    }

    private boolean enabled(JsonObject profile) {
        if (disabled(profile)) return true;
        for (var mod : profile.getAsJsonArray("requires"))
            if (!modules.enabled(mod.getAsString())) return false;
        return true;
    }

    CatalogSnapshot reload(Map<String, String> files, RegistryView registry, long generation) {
        var candidate = new TreeMap<>(defaults);
        var names = new HashSet<String>();
        if (files.size() > MAX_PROFILES)
            throw new IllegalArgumentException("Profile count limit exceeded");
        for (var entry : files.entrySet()) {
            try {
                var profile = parse(entry.getValue());
                if (!enabled(profile)) continue;
                schema.validate(profile);
                String id = string(profile, "id");
                if (!names.add(id))
                    throw new IllegalArgumentException("Duplicate profile ID " + id);
                if (disabled(profile)) candidate.remove(id);
                else candidate.put(id, profile);
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid profile " + entry.getKey(), e);
            }
        }
        return build(candidate, registry, generation);
    }

    CatalogSnapshot synchronizedView(
            com.cultivera.cvera.protocol.CatalogFrame.Update update, RegistryView local) {
        var profiles = new TreeMap<String, JsonObject>();
        update.profiles()
                .forEach(
                        (id, text) -> {
                            var profile = parse(text);
                            require(
                                    enabled(profile)
                                            && !disabled(profile)
                                            && id.equals(string(profile, "id")),
                                    id);
                            schema.validate(profile);
                            profiles.put(id, profile);
                        });
        var tagged =
                new RegistryView() {
                    @Override
                    public boolean item(String key) {
                        return local.item(key);
                    }

                    @Override
                    public boolean block(String key) {
                        return local.block(key);
                    }

                    @Override
                    public boolean fluid(String key) {
                        return local.fluid(key);
                    }

                    @Override
                    public boolean effect(String key) {
                        return local.effect(key);
                    }

                    @Override
                    public Set<String> itemsInTag(String key) {
                        var members = update.tags().getOrDefault(key, Set.of());
                        for (String id : members) require(item(Schema.key(id)), id);
                        return members;
                    }
                };
        var snapshot = build(profiles, tagged, update.generation());
        require(
                snapshot.profiles().keySet().equals(update.profiles().keySet()),
                "Unresolved client registry keys");
        return snapshot;
    }

    private CatalogSnapshot build(
            Map<String, JsonObject> profiles, RegistryView registry, long generation) {
        if (profiles.size() > MAX_PROFILES)
            throw new IllegalArgumentException("Profile count limit exceeded");
        Build b = new Build(registry);
        profiles.values().stream()
                // Item registries freeze before tags are bound. Keep tagged defaults in the launch
                // plan, then resolve them only when a complete server tag set is available.
                .filter(p -> registry == null || generation > 0 || tags(p) == 0)
                .sorted(
                        Comparator.comparingInt(CatalogCompiler::tags)
                                .thenComparingInt(p -> -optional(p, "priority", 0))
                                .thenComparing(p -> string(p, "id")))
                .forEach(b::profile);
        return b.finish(generation);
    }

    private static int tags(JsonObject p) {
        if (p.has("grain") && p.getAsJsonObject("grain").has("tag")) return 1;
        for (String key : List.of("inputs", "ingredients"))
            if (p.has(key))
                for (var entry : p.getAsJsonArray(key))
                    if (entry.getAsJsonObject().has("tag")) return 1;
        return 0;
    }

    private static int optional(JsonObject object, String field, int fallback) {
        return object.has(field) ? number(object, field) : fallback;
    }

    private static String optional(JsonObject object, String field) {
        return object.has(field) ? string(object, field) : "";
    }

    private static <V> void unique(Map<String, V> map, String key, V value) {
        if (map.putIfAbsent(key, value) != null)
            throw new IllegalArgumentException("Duplicate mapping for " + key);
    }

    private static <T> List<T> map(JsonArray array, Function<JsonObject, T> function) {
        var result = new ArrayList<T>();
        for (var element : array) result.add(function.apply(element.getAsJsonObject()));
        return List.copyOf(result);
    }

    private static void require(boolean test, String id) {
        if (!test) throw new IllegalArgumentException("Invalid or ambiguous profile: " + id);
    }

    final class Build {
        final Map<String, Sample> samples = new LinkedHashMap<>();
        final Map<String, Food> foods = new LinkedHashMap<>(), cans = new LinkedHashMap<>();
        final Map<String, Liquid> liquids = new LinkedHashMap<>();
        final Map<String, Map<String, Liquid>> bySource = new TreeMap<>();
        final Map<String, Machine> machines = new TreeMap<>();
        final Map<String, Wine> wines = new LinkedHashMap<>();
        final Map<String, Still> stills = new LinkedHashMap<>();
        final Map<String, Brew> brews = new LinkedHashMap<>();
        final Map<String, Crop> crops = new LinkedHashMap<>();
        final Map<String, Container> containers = new LinkedHashMap<>();
        final Map<String, List<Effect>> effects = new TreeMap<>();
        final Map<String, Map<String, Integer>> boosters = new TreeMap<>();
        final Map<String, List<Process>> processes = new LinkedHashMap<>();
        final Map<String, Set<String>> tags = new TreeMap<>();
        final Map<CatalogSnapshot.Source, Set<String>> substitutes = new HashMap<>();
        final Map<String, String> profiles = new TreeMap<>();
        private final Set<String> fillKeys = new HashSet<>();
        private final Set<String> packages = new HashSet<>(), barrelProducts = new HashSet<>();
        private final Map<String, List<Effect>> actions = new TreeMap<>();
        private final RegistryView registry;

        Build(RegistryView registry) {
            this.registry = registry;
            for (var e : data.getAsJsonArray("machines")) {
                var m = e.getAsJsonObject();
                String id = string(m, "id");
                unique(
                        machines,
                        id,
                        new Machine(
                                id,
                                com.cultivera.cvera.api.MachineProcess.Supply.valueOf(
                                        string(m, "supply")),
                                number(m, "fe_per_tick"),
                                number(m, "ticks"),
                                number(m, "reserve")));
            }
            for (var entry : data.getAsJsonObject("effects").entrySet()) {
                List<Effect> list = new ArrayList<>();
                for (var e : entry.getValue().getAsJsonArray()) {
                    var a = e.getAsJsonObject();
                    if (a.has("versions")
                            && !a.getAsJsonArray("versions")
                                    .contains(new JsonPrimitive(modules.minecraftVersion())))
                        continue;
                    list.add(
                            new Effect(
                                    optional(a, "effect"),
                                    optional(a, "amplifier", 0),
                                    optional(a, "ticks", 0),
                                    optional(a, "percent", 100),
                                    optional(a, "handler"),
                                    optional(a, "amount", 0),
                                    optional(a, "shared_cooldown"),
                                    optional(a, "cooldown_ticks", 0)));
                }
                actions.put(entry.getKey(), List.copyOf(list));
            }
            for (var entry : data.getAsJsonArray("external")) {
                var p = entry.getAsJsonObject();
                String fluid = string(p, "fluid"), filled = string(p, "filled");
                if (!modules.enabled(fluid.split(":")[0]) || !fluid(fluid) || !item(filled))
                    continue;
                addLiquid(
                        new Liquid(
                                fluid,
                                "juice",
                                "",
                                0,
                                0,
                                250,
                                filled,
                                number(p, "hunger"),
                                number(p, "saturation_tenths"),
                                NONE,
                                ""));
            }
        }

        private boolean item(String key) {
            return !key.equals("minecraft:air") && (registry == null || registry.item(key));
        }

        private boolean fluid(String key) {
            return !key.equals("minecraft:empty") && (registry == null || registry.fluid(key));
        }

        private boolean machine(String key) {
            return (machines.containsKey(key) || extensions.machines().containsKey(key))
                    && (registry == null || registry.block(key));
        }

        // Each native fluid ingredient or product must fit one physical tank in a single batch.
        // Addon-owned machines validate their own storage through MachineProcess.accepts.
        private void requireTank(String machine, boolean input, int mb, String recipe) {
            if (mb == 0 || !machines.containsKey(machine)) return;
            var layout = MachineLayout.get(machine.substring("cvera:".length()));
            require(
                    layout.tanks().stream().anyMatch(t -> t.input() == input && mb <= t.capacity()),
                    recipe + " (" + machine + ", " + mb + " mB " + (input ? "in" : "out") + ")");
        }

        private Set<String> members(Ingredient ingredient) {
            if (!ingredient.tag())
                return item(ingredient.key()) ? Set.of(ingredient.key()) : Set.of();
            if (registry == null) return Set.of();
            return tags.computeIfAbsent(
                    ingredient.key(),
                    key -> {
                        var values = registry.itemsInTag(key);
                        require(
                                !values.isEmpty() && values.size() <= 4096,
                                "Empty or oversized item tag " + key);
                        return Set.copyOf(values);
                    });
        }

        private Ingredient ingredient(JsonObject o) {
            boolean tag = o.has("tag");
            return new Ingredient(string(o, tag ? "tag" : "item"), number(o, "count"), tag);
        }

        private Fluid fluid(JsonObject o) {
            return new Fluid(string(o, "fluid"), number(o, "amount_mb"));
        }

        private boolean available(Ingredient value) {
            return value.tag() && registry == null || !members(value).isEmpty();
        }

        private boolean boundTags(JsonObject p) {
            if (p.has("grain")) return boundTag(p.getAsJsonObject("grain"));
            for (String field : List.of("inputs", "ingredients"))
                if (p.has(field))
                    for (var entry : p.getAsJsonArray(field))
                        if (!boundTag(entry.getAsJsonObject())) return false;
            return true;
        }

        private boolean boundTag(JsonObject input) {
            if (!input.has("tag")) return true;
            String key = string(input, "tag");
            var values = registry.itemsInTag(key);
            return !values.isEmpty() && values.size() <= 4096;
        }

        private void profile(JsonObject p) {
            String id = string(p, "id");
            if (registry != null && defaults.get(id) == p && tags(p) > 0 && !boundTags(p)) {
                LOG.warn("Disabled Cultivera default {} because a required item tag is empty", id);
                return;
            }
            boolean valid =
                    switch (string(p, "kind")) {
                        case "food" -> food(p);
                        case "sample" -> sample(p);
                        case "booster" -> booster(p);
                        case "crop" -> crop(p);
                        case "porridge" -> porridge(p);
                        case "container" -> container(p);
                        case "machine_process" -> process(p);
                        case "brew", "distillation" -> wine(p);
                        default -> throw new IllegalArgumentException("Unknown profile " + id);
                    };
            if (valid) unique(profiles, id, p.toString());
            else LOG.debug("Skipped unavailable or shadowed profile {}", id);
        }

        private boolean sample(JsonObject p) {
            String item = string(p, "input");
            if (!item(item)) return false;
            var out = p.getAsJsonArray("outputs");
            var value =
                    new Sample(
                            item,
                            number(p, "fe_per_tick_per_copy"),
                            number(p, "water_mb"),
                            number(p, "booster_mb"),
                            number(p, "ticks"),
                            out.get(0).getAsInt(),
                            out.get(1).getAsInt());
            return samples.putIfAbsent(item, value) == null;
        }

        private boolean booster(JsonObject p) {
            String key = string(p, "fluid");
            if (!fluid(key)) return false;
            boolean added = false;
            for (var target : p.getAsJsonArray("machines")) {
                String id = target.getAsString();
                if (machine(id))
                    added |=
                            boosters.computeIfAbsent(id, k -> new TreeMap<>())
                                            .putIfAbsent(key, number(p, "amount_mb"))
                                    == null;
            }
            return added;
        }

        private boolean crop(JsonObject p) {
            var h = p.getAsJsonObject("harvest");
            var crop =
                    new Crop(
                            string(p, "seed"),
                            string(p, "block"),
                            string(p, "produce"),
                            string(p, "profile"),
                            number(p, "max_age"),
                            number(h, "min"),
                            number(h, "max"),
                            number(h, "seed_min"),
                            number(h, "seed_max"));
            require(
                    crop.min() <= crop.max()
                            && crop.seedMin() <= crop.seedMax()
                            && (crop.profile().equals("cvera:annual")
                                    || extensions.crops().containsKey(crop.profile())),
                    crop.block());
            var planted = fieldSeeds.get(crop.block());
            require(
                    planted == null || planted.equals(crop.seed()) && crop.maxAge() == 7,
                    crop.block());
            if (!item(crop.seed())
                    || !item(crop.produce())
                    || registry != null && !registry.block(crop.block())) return false;
            return crops.putIfAbsent(crop.block(), crop) == null;
        }

        private boolean container(JsonObject p) {
            var c =
                    new Container(
                            string(p, "empty"),
                            string(p, "filled"),
                            string(p, "fluid"),
                            number(p, "amount_mb"),
                            p.get("reversible").getAsBoolean());
            if (!item(c.empty()) || !item(c.filled()) || !fluid(c.fluid())) return false;
            addContainer(c);
            return true;
        }

        private void addContainer(Container c) {
            require(
                    !c.filled().equals(c.empty())
                            && fillKeys.add(c.empty() + "@" + c.fluid())
                            && packages.add(c.filled()),
                    c.filled());
            unique(containers, c.filled(), c);
        }

        private void addLiquid(Liquid l) {
            unique(liquids, l.fluid(), l);
            if (!l.source().isEmpty())
                bySource.computeIfAbsent(l.type(), k -> new TreeMap<>()).putIfAbsent(l.source(), l);
            if (l.type().equals("porridge")) require(packages.add(l.filled()), l.filled());
            else
                addContainer(
                        new Container("minecraft:glass_bottle", l.filled(), l.fluid(), 250, true));
        }

        private boolean effect(String key) {
            if (key.equals(NONE)) return true;
            var list = actions.get(key);
            if (list == null) {
                require(extensions.effects().containsKey(key), key);
                return true; // Executed through Extensions.effects(), never reinterpreted as a
                // built-in action.
            }
            for (var action : list)
                if (!action.id().isEmpty() && registry != null && !registry.effect(action.id()))
                    return false;
            effects.put(key, list);
            return true;
        }

        private boolean food(JsonObject p) {
            String input = string(p, "input"),
                    can = optional(p, "can"),
                    remainder = optional(p, "remainder"),
                    effect = string(p, "effect");
            if (!item(input)
                    || foods.containsKey(input)
                    || !remainder.isEmpty() && !item(remainder)
                    || !effect(effect)) return false;
            var nutrition = p.getAsJsonObject("nutrition");
            int hunger = number(nutrition, "hunger"), sat = number(nutrition, "saturation_tenths");
            if (!can.isEmpty() && !item(can)) can = "";
            int added = 0;
            if (p.has("process"))
                for (var e : p.getAsJsonArray("process")) {
                    var r = e.getAsJsonObject();
                    String m = string(r, "machine"),
                            fluid = string(r, "fluid"),
                            bottle = string(r, "bottle");
                    if (!machine(m) || !fluid(fluid) || !item(bottle)) continue;
                    int count = number(r, "count"),
                            mb = number(r, "amount_mb"),
                            water = number(r, "water_mb");
                    require(
                            mb % 250 == 0 && (effect.equals(NONE) || count == 1 && mb == 250),
                            input);
                    String type =
                            switch (m) {
                                case "cvera:juicer" -> "juice";
                                case "cvera:food_processor" -> "sauce";
                                default -> {
                                    require(extensions.machines().containsKey(m), input);
                                    yield m;
                                }
                            };
                    requireTank(m, true, water, input);
                    requireTank(m, false, mb, input);
                    int servings = mb / 250;
                    int servingHunger = Math.min(20, hunger * count / servings);
                    require(servingHunger > 0, input);
                    addLiquid(
                            new Liquid(
                                    fluid,
                                    type,
                                    input,
                                    count,
                                    water,
                                    mb,
                                    bottle,
                                    servingHunger,
                                    Math.max(10, Math.min(200, sat * count / servings)),
                                    effect,
                                    remainder));
                    added++;
                }
            if (can.isEmpty() && added == 0) return false;
            var value = new Food(input, hunger, sat == 0 ? 6 : sat, effect, can, remainder);
            unique(foods, input, value);
            if (!can.isEmpty()) {
                require(packages.add(can), can);
                unique(cans, can, value);
            }
            return true;
        }

        private boolean porridge(JsonObject p) {
            var grain = ingredient(p.getAsJsonObject("grain"));
            String key = string(p, "fluid"), bowl = string(p, "bowl"), effect = string(p, "effect");
            int mb = number(p, "amount_mb"), water = number(p, "water_mb");
            require(mb % 250 == 0, key);
            if (!available(grain)
                    || !fluid(key)
                    || !item(bowl)
                    || !machine("cvera:porridge_cooker")) return false;
            requireTank("cvera:porridge_cooker", true, water, key);
            requireTank("cvera:porridge_cooker", false, mb, key);
            var nutrition = p.getAsJsonObject("nutrition");
            if (effect.equals("farmersdelight:comfort") && !modules.enabled("farmersdelight"))
                effect = NONE;
            if (effect.equals("farmersdelight:comfort")) {
                if (registry != null && !registry.effect(effect)) return false;
                String handler = "cvera:porridge_effect/" + number(p, "duration");
                effects.put(
                        handler,
                        List.of(new Effect(effect, 0, number(p, "duration"), 100, "", 0, "", 0)));
                effect = handler;
            } else if (!effect(effect)) return false;
            var l =
                    new Liquid(
                            key,
                            "porridge",
                            grain.tag() ? "#" + grain.key() : grain.key(),
                            grain.count(),
                            water,
                            mb,
                            bowl,
                            number(nutrition, "hunger"),
                            Math.max(10, number(nutrition, "saturation_tenths")),
                            effect,
                            "");
            addLiquid(l);
            for (String source : members(grain)) bySource.get("porridge").putIfAbsent(source, l);
            return true;
        }

        private boolean process(JsonObject p) {
            String machine = string(p, "machine"), id = string(p, "id");
            var value =
                    new Process(
                            id,
                            machine,
                            map(p.getAsJsonArray("inputs"), this::ingredient),
                            map(p.getAsJsonArray("fluids"), this::fluid),
                            map(p.getAsJsonArray("outputs"), this::ingredient),
                            map(p.getAsJsonArray("fluid_outputs"), this::fluid),
                            number(p, "ticks"),
                            number(p, "fe_per_tick"));
            require(
                    !(value.inputs().isEmpty() && value.fluids().isEmpty())
                            && !(value.outputs().isEmpty() && value.fluidOutputs().isEmpty()),
                    id);
            if (!machine(machine)
                    || !value.inputs().stream().allMatch(this::available)
                    || !value.outputs().stream().allMatch(this::available)
                    || !value.fluids().stream().allMatch(f -> fluid(f.fluid()))
                    || !value.fluidOutputs().stream().allMatch(f -> fluid(f.fluid()))) return false;
            var extension = extensions.machines().get(machine);
            if (extension != null) {
                var spec = extension.spec();
                require(
                        value.inputs().size() <= spec.inputs()
                                && value.outputs().size() <= spec.outputs()
                                && value.fluids().size() <= spec.fluidInputs()
                                && value.fluidOutputs().size() <= spec.fluidOutputs()
                                && extension.accepts(value),
                        id);
            } else {
                // Generic recipes cannot bypass the pot, board, barrel or cultivation state
                // machines.
                int inputs = value.inputs().size(),
                        outputs = value.outputs().size(),
                        inLiquids = value.fluids().size(),
                        outLiquids = value.fluidOutputs().size();
                boolean fits =
                        switch (machine) {
                            case "cvera:food_processor" ->
                                    inputs == 1
                                            && outputs <= 1
                                            && inLiquids == 0
                                            && outLiquids <= 1;
                            case "cvera:juicer" ->
                                    inputs == 1
                                            && outputs <= 1
                                            && inLiquids <= 1
                                            && outLiquids == 1;
                            case "cvera:porridge_cooker" ->
                                    inputs == 1
                                            && outputs == 0
                                            && inLiquids <= 1
                                            && outLiquids == 1;
                            case "cvera:can_shaper" ->
                                    inputs == 1
                                            && outputs == 1
                                            && inLiquids == 0
                                            && outLiquids == 0;
                            default -> false;
                        };
                require(fits, id);
            }
            if (machines.containsKey(machine) && machines.get(machine).supply().consumesFe())
                require(value.fePerTick() > 0, id);
            for (var f : value.fluids()) requireTank(machine, true, f.amountMb(), id);
            for (var f : value.fluidOutputs()) requireTank(machine, false, f.amountMb(), id);
            processes.computeIfAbsent(machine, k -> new ArrayList<>()).add(value);
            return true;
        }

        private boolean wine(JsonObject p) {
            String id = string(p, "id"), buff = string(p, "buff");
            boolean still = p.has("input_mb");
            int amount = number(p, "output_mb");
            require(buffs.contains(buff) || extensions.effects().containsKey(buff), buff);
            var mashes = data.getAsJsonObject("mashes");
            List<Ingredient> ingredients =
                    still
                            ? (mashes.has(id)
                                    ? map(mashes.getAsJsonArray(id), this::ingredient)
                                    : List.of())
                            : map(p.getAsJsonArray("ingredients"), this::ingredient);
            if (!ingredients.stream().allMatch(this::available)) return false;
            if (still) {
                int input = number(p, "input_mb");
                require(amount <= input && number(p, "fe_per_tick") > 0, id);
                // A mash is also a barrel recipe. Each sealed batch produces exactly 1000 mB.
                require(ingredients.isEmpty() || input == 1000, id);
                requireTank("cvera:distiller", true, input, id);
                requireTank("cvera:distiller", false, amount, id);
            }
            int duration = 0, grade = 0;
            var products = new ArrayList<String>();
            var grades = new ArrayList<Wine>();
            for (var entry : p.getAsJsonArray("grades")) {
                JsonObject g = entry.getAsJsonObject();
                String finished = string(g, still ? "output" : "fluid"),
                        base = still ? string(g, "input") : finished,
                        bottle = string(g, "bottle");
                if (!fluid(finished) || !fluid(base) || !item(bottle)) return false;
                require(number(g, "duration") > duration && !products.contains(base), id);
                duration = number(g, "duration");
                products.add(base);
                grades.add(
                        new Wine(
                                finished,
                                id,
                                ++grade,
                                base,
                                bottle,
                                buff,
                                duration,
                                number(p, "ethanol_mb_per_250")));
            }
            for (var w : grades) {
                unique(wines, w.fluid(), w);
                addContainer(
                        new Container("minecraft:glass_bottle", w.bottle(), w.fluid(), 250, true));
                if (still)
                    unique(
                            stills,
                            w.barrelProduct(),
                            new Still(
                                    w.barrelProduct(),
                                    w.fluid(),
                                    number(p, "input_mb"),
                                    amount,
                                    number(p, "ticks"),
                                    number(p, "fe_per_tick")));
            }
            if (!ingredients.isEmpty()) {
                for (String key : products) require(barrelProducts.add(key), key);
                unique(
                        brews,
                        id,
                        new Brew(
                                id,
                                ingredients,
                                still ? 1000 : number(p, "water_mb"),
                                still ? number(p, "input_mb") : amount,
                                products));
            }
            return true;
        }

        CatalogSnapshot finish(long generation) {
            for (var w : wines.values()) {
                require(
                        !liquids.containsKey(w.fluid()) && !liquids.containsKey(w.barrelProduct()),
                        w.fluid());
                String key = w.fluid();
                Set<String> visited = new HashSet<>();
                while (stills.containsKey(key)) {
                    require(visited.add(key), key);
                    var next = stills.get(key);
                    Wine output = wines.get(next.output()), input = wines.get(key);
                    require(input == null || input.grade() == output.grade(), key);
                    key = next.output();
                }
            }
            for (var e : data.getAsJsonArray("substitutions")) {
                var s = e.getAsJsonObject();
                if (!modules.enabled(string(s, "requires"))
                        || !Arrays.asList(string(s, "versions").split("\\|"))
                                .contains(modules.minecraftVersion())) continue;
                String recipe = string(s, "recipe"),
                        primary = string(s, "primary"),
                        alternate = string(s, "alternative");
                int count = Integer.parseInt(string(s, "count"));
                if (!brews.containsKey(recipe) && !liquids.containsKey(recipe)) continue;
                if (!item(primary) || !item(alternate)) continue;
                var key = new CatalogSnapshot.Source(recipe, new Ingredient(primary, count, false));
                substitutes
                        .computeIfAbsent(key, k -> new LinkedHashSet<>(Set.of(primary)))
                        .add(alternate);
                if (liquids.containsKey(recipe)) {
                    var value = liquids.get(recipe);
                    if (value.source().equals(primary) && value.count() == count)
                        bySource.get(value.type()).putIfAbsent(alternate, value);
                }
            }
            substitutes.replaceAll((k, v) -> Collections.unmodifiableSet(new LinkedHashSet<>(v)));
            if (registry != null && generation > 0)
                for (String key :
                        List.of(
                                "cvera:soil_nutrients",
                                "cvera:can_casings",
                                "cvera:milling/wheat",
                                "cvera:milling/sorghum")) {
                    var entries = registry.itemsInTag(key);
                    if (!entries.isEmpty()) tags.put(key, Set.copyOf(entries));
                }
            return new CatalogSnapshot(this, generation);
        }
    }
}
