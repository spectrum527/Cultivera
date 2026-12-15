package com.cultivera.cvera.machine;

import com.cultivera.cvera.GameBindings;
import com.cultivera.cvera.api.MachineProcess;
import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.catalog.Profiles;
import com.machinera.mhera.world.MachineAutomation;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/**
 * Ordered, additive strategies for the physical machine layouts. No callbacks run during binding.
 */
public final class MachineRecipes {
    private static final Map<String, Family> RESOLVERS = new ConcurrentHashMap<>();
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();
    private static final Family EMPTY = new Family(null, List.of());

    private record Book(MachineRecipe family, Map<String, MachinePreset> recipes) {}

    private static final Map<ServerLevel, Map<String, Book>> BOOKS = new WeakHashMap<>();

    static {
        Catalogs.watch(
                (side, snapshot) -> {
                    if (side == Catalogs.Side.SERVER) BOOKS.clear();
                });
    }

    private MachineRecipes() {}

    /** Installs the native resolver. Other mods should use {@link #contribute}. */
    public static void bind(String path, MachineRecipe resolver) {
        MachineLayout.get(path);
        RESOLVERS.compute(
                path,
                (k, current) -> {
                    if (current != null && current.nativeRecipe() != null)
                        throw new IllegalStateException("Duplicate machine resolver " + path);
                    return new Family(
                            Objects.requireNonNull(resolver),
                            current == null ? List.of() : current.extras());
                });
    }

    /** Admission for addon processing must be explicit, including on empty slots and pipelines. */
    public interface Extension extends MachineRecipe, MachineProcess {
        /** Accept only stacks that this extension can process on the named role. */
        @Override
        boolean accepts(String role, ItemStack stack);

        /** Unknown liquids are not admitted by this extension. */
        @Override
        default boolean acceptsFluid(String role, String id) {
            return false;
        }
    }

    /**
     * Adds one machine strategy on the mod setup thread or server thread. Native recipes win,
     * followed by higher priorities and stable provider keys. An explicit recipe lock takes
     * precedence. A strategy must return IDs in its own namespace. Closing removes this strategy
     * only. Removal invalidates cached resolutions and prevents interrupted batches from being
     * handed to a different provider.
     */
    public static AutoCloseable contribute(
            String path, String key, int priority, Extension extension) {
        var layout = MachineLayout.get(path);
        var id = GameBindings.parse(key);
        if (id == null || !key.contains(":") || id.getNamespace().equals("cvera") || layout.base())
            throw new IllegalArgumentException("Invalid extension " + key + " on " + path);
        var spec = Objects.requireNonNull(extension.spec());
        var roles =
                layout.slots().stream()
                        .filter(s -> !s.player() && !s.power())
                        .map(MachineLayout.Slot::role)
                        .toList();
        if (spec.supply() != Catalogs.active().machines().get("cvera:" + path).supply()
                || !roles.containsAll(spec.slots())
                || (long) spec.inputs() + spec.outputs() > layout.materials()
                || spec.fluidInputs()
                        > layout.tanks().stream().filter(MachineLayout.Tank::input).count()
                || spec.fluidOutputs() > layout.tanks().stream().filter(t -> !t.input()).count())
            throw new IllegalArgumentException("Extension exceeds physical layout " + path);
        var added = new Entry(key, id.getNamespace() + ":", priority, extension, spec);
        RESOLVERS.compute(
                path,
                (k, old) -> {
                    var family = old == null ? EMPTY : old;
                    var list = new ArrayList<>(family.extras());
                    if (list.stream().anyMatch(e -> e.key().equals(key)))
                        throw new IllegalArgumentException("Duplicate machine contribution " + key);
                    list.add(added);
                    list.sort(
                            Comparator.comparingInt(Entry::priority)
                                    .reversed()
                                    .thenComparing(Entry::key));
                    return new Family(family.nativeRecipe(), List.copyOf(list));
                });
        return () ->
                RESOLVERS.computeIfPresent(
                        path,
                        (k, current) -> {
                            var list = current.extras().stream().filter(e -> e != added).toList();
                            return list.size() == current.extras().size()
                                    ? current
                                    : new Family(current.nativeRecipe(), list);
                        });
    }

    static MachineRecipe forLayout(MachineLayout layout) {
        return RESOLVERS.getOrDefault(layout.path(), EMPTY);
    }

    // Hints cannot claim that a machine is running, change its reservation or block a recipe.
    static MachineStatus missing(MachineInput input) {
        var family = RESOLVERS.getOrDefault(input.layout().path(), EMPTY);
        if (family.nativeRecipe() != null) {
            var hint = hint(family.nativeRecipe().missing(input));
            if (hint != MachineStatus.IDLE) return hint;
        }
        for (var entry : family.extras()) {
            if (!input.filter().isEmpty() && !input.filter().startsWith(entry.namespace()))
                continue;
            try {
                var hint = hint(entry.extension().missing(input));
                if (hint != MachineStatus.IDLE) return hint;
            } catch (RuntimeException | LinkageError error) {
                failed(entry.key(), "missing", error);
            }
        }
        return MachineStatus.IDLE;
    }

    private static MachineStatus hint(String name) {
        if (name == null) return MachineStatus.IDLE;
        return switch (name) {
            case "need_water" -> MachineStatus.NEED_WATER;
            case "need_boost" -> MachineStatus.NEED_BOOST;
            case "need_tool" -> MachineStatus.NEED_TOOL;
            case "need_dish" -> MachineStatus.NEED_DISH;
            case "no_power" -> MachineStatus.NO_POWER;
            default -> MachineStatus.IDLE;
        };
    }

    /** Server-thread view shared by menus, item admission and work reservations until reload. */
    public static Map<String, MachinePreset> presets(ServerLevel level, MachineLayout layout) {
        if (!layout.hasPresets()) return Map.of();
        var cache = BOOKS.computeIfAbsent(level, ignored -> new java.util.HashMap<>());
        var family = forLayout(layout);
        var book = cache.get(layout.path());
        if (book == null || book.family() != family) {
            int slots =
                    Math.min(
                            layout.group("ingredient").size(), PresetPage.VESSEL - PresetPage.SIZE);
            var entries = new TreeMap<>(family.presets(level));
            entries.entrySet()
                    .removeIf(
                            e ->
                                    e.getKey().length() > 512
                                            || !e.getKey().contains(":")
                                            || GameBindings.parse(e.getKey()) == null
                                            || e.getValue().parts().size() > slots);
            book = new Book(family, java.util.Collections.unmodifiableMap(entries));
            cache.put(layout.path(), book);
        }
        return book.recipes();
    }

    private record Entry(
            String key,
            String namespace,
            int priority,
            Extension extension,
            MachineProcess.Spec spec) {
        boolean role(String role) {
            return spec.slots().contains(role);
        }

        private static boolean sameSample(String id, MachinePlan.Output out) {
            return MachineInput.standard(out.stack())
                    && id.equals(MachineAutomation.id(out.stack()));
        }

        boolean fits(MachineInput in, MachinePlan p) {
            if (!p.id.startsWith(namespace)
                    || GameBindings.parse(p.id) == null
                    || p.inputs.size() > spec.inputs()
                    || p.outputs.size() > spec.outputs()
                    || p.drains.size() > spec.fluidInputs()
                    || p.fills.size() > spec.fluidOutputs()) return false;
            var layout = in.layout();
            for (int slot : p.inputs.keySet()) {
                if (slot >= layout.materials()) return false;
                String role = layout.slots().get(slot).role();
                if (!role(role) || !extension.accepts(in, slot, role, in.item(slot))) return false;
            }
            if (p.outputs.stream().anyMatch(out -> !role(out.role()))) return false;
            for (int t : p.drains.keySet())
                if (t >= layout.tanks().size()
                        || !extension.acceptsFluid(layout.tanks().get(t).role(), in.fluid(t)))
                    return false;
            if (!layout.passive() && p.power <= 0
                    || p.drains.isEmpty() && p.inputs.values().stream().noneMatch(n -> n > 0))
                return false;
            return switch (layout.path()) {
                case "organic_chamber" ->
                        p.inputs.getOrDefault(0, -1) == 0
                                && p.inputs.getOrDefault(1, -1) == 0
                                && p.drains.containsKey(0)
                                && in.standard(0)
                                && in.standard(1)
                                && in.id(1).equals("minecraft:dirt")
                                && in.fluid(0).equals("minecraft:water")
                                && p.roll == null
                                && p.outputs.stream().allMatch(out -> sameSample(in.id(0), out));
                case "electric_pot" ->
                        p.outputs.stream().noneMatch(out -> out.role().equals("output"));
                case "electric_board" -> p.tool == 1;
                case "barrel", "iron_barrel" -> {
                    var brew = Catalogs.active().brews().get(p.id);
                    yield brew != null
                            && brew.grades().equals(p.vintages)
                            && p.drains.getOrDefault(0, 0) == brew.waterMb() * in.batches();
                }
                default -> true;
            };
        }
    }

    private record Family(MachineRecipe nativeRecipe, List<Entry> extras) implements MachineRecipe {
        @Override
        public Map<String, MachinePreset> presets(ServerLevel level) {
            var entries = new TreeMap<String, MachinePreset>();
            if (nativeRecipe != null) entries.putAll(nativeRecipe.presets(level));
            for (var entry : extras) {
                try {
                    Map.copyOf(entry.extension().presets(level))
                            .forEach(
                                    (key, preset) -> {
                                        if (key.startsWith(entry.namespace()))
                                            entries.putIfAbsent(key, preset);
                                    });
                } catch (RuntimeException | LinkageError error) {
                    failed(entry.key(), "presets", error);
                }
            }
            return entries;
        }

        private boolean selected(MachineInput in, MachinePlan plan) {
            return plan != null
                    && (in.filter().isEmpty() || in.filter().equals(plan.id))
                    && (in.locked().isEmpty() || in.locked().equals(plan.id));
        }

        @Override
        public MachinePlan resolve(MachineInput in) {
            var primary = nativeRecipe == null ? null : nativeRecipe.resolve(in);
            if (selected(in, primary)) return primary;
            for (var entry : extras)
                try {
                    var p = entry.extension().resolve(in);
                    if (!selected(in, p) || !entry.fits(in, p)) continue;
                    p.owner = entry.key();
                    p.policy = entry.extension();
                    if (entry.extension().accepts(describe(in, p, p.outputs))) return p;
                } catch (RuntimeException | LinkageError ex) {
                    failed(entry.key(), "resolve", ex);
                }
            return null;
        }

        @Override
        public boolean accepts(MachineInput in, int slot, String role, ItemStack stack) {
            if (nativeRecipe != null && nativeRecipe.accepts(in, slot, role, stack)) return true;
            if (role.equals("soil_kept") || role.equals("sample") && !MachineInput.standard(stack))
                return false;
            for (var entry : extras)
                try {
                    if (entry.role(role) && entry.extension().accepts(in, slot, role, stack.copy()))
                        return true;
                } catch (RuntimeException | LinkageError ex) {
                    failed(entry.key(), "admission", ex);
                }
            return false;
        }

        @Override
        public int inputLimit(MachineInput in, int slot, String role, ItemStack stack) {
            if (nativeRecipe != null && nativeRecipe.accepts(in, slot, role, stack))
                return nativeRecipe.inputLimit(in, slot, role, stack);
            for (var entry : extras)
                try {
                    if (entry.role(role) && entry.extension().accepts(in, slot, role, stack.copy()))
                        return entry.extension().inputLimit(in, slot, role, stack.copy());
                } catch (RuntimeException | LinkageError failure) {
                    failed(entry.key(), "inputLimit", failure);
                }
            return 0;
        }

        @Override
        public boolean acceptsFluid(String role, String id) {
            if (nativeRecipe != null && nativeRecipe.acceptsFluid(role, id)) return true;
            if (role.equals("water")) return false;
            for (var entry : extras)
                try {
                    if (entry.spec().fluidInputs() > 0 && entry.extension().acceptsFluid(role, id))
                        return true;
                } catch (RuntimeException | LinkageError ex) {
                    failed(entry.key(), "fluid", ex);
                }
            return false;
        }
    }

    /** Report a failing provider once for each phase, without taking unrelated recipes offline. */
    public static void failed(String owner, String phase, Throwable error) {
        if (WARNED.add(owner + "/" + phase))
            LogUtils.getLogger()
                    .warn("Isolated machine extension {} during {}", owner, phase, error);
    }

    /** Callback values contain immutable ID and quantity records only, never native live stacks. */
    static Profiles.Process describe(
            MachineInput in, MachinePlan p, List<MachinePlan.Output> yields) {
        var items = new ArrayList<Profiles.Ingredient>();
        p.inputs.forEach(
                (slot, n) ->
                        items.add(new Profiles.Ingredient(in.id(slot), Math.max(1, n), false)));
        var liquids = new ArrayList<Profiles.Fluid>();
        p.drains.forEach((slot, n) -> liquids.add(new Profiles.Fluid(in.fluid(slot), n)));
        var products =
                yields.stream()
                        .map(
                                out ->
                                        new Profiles.Ingredient(
                                                MachineAutomation.id(out.stack()),
                                                out.stack().getCount(),
                                                false))
                        .toList();
        var produced = new ArrayList<Profiles.Fluid>();
        p.fills.forEach(f -> produced.add(new Profiles.Fluid(f.id(), f.mb())));
        if (!p.vintages.isEmpty())
            produced.add(new Profiles.Fluid(p.vintages.get(0), 1000 * in.batches()));
        return new Profiles.Process(
                p.id,
                "cvera:" + in.layout().path(),
                items,
                liquids,
                products,
                produced,
                p.ticks,
                p.power);
    }
}
