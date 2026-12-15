package com.cultivera.cvera.machine;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Shared ordering for registration, physical slots, menu data and input/output dispatch. */
public record MachineLayout(
        String path,
        int width,
        int height,
        List<Slot> slots,
        List<Area> gauges,
        List<Tank> tanks,
        int battery) {
    private static final Map<String, List<Box>> OUTLINES = new LinkedHashMap<>();
    private static final Map<String, MachineLayout> ALL = read();

    /** A north-facing part in native block model coordinates. */
    public record Box(int x, int y, int z, int endX, int endY, int endZ) {
        /** Rotate a part clockwise about the block center. */
        public Box clockwise() {
            return new Box(16 - endZ, y, x, 16 - z, endY, endX);
        }
    }

    /** An empty outline uses the full block. */
    public List<Box> outline() {
        return OUTLINES.getOrDefault(path, List.of());
    }

    /** The first inventory slot is the first 16px icon inside its 18px well. */
    public record Slot(String role, int x, int y) {
        /** True for player storage, which never belongs to a block entity. */
        public boolean player() {
            return role.equals("inventory") || role.equals("hotbar");
        }

        /** True for slots physically owned by the power base of paired machines. */
        public boolean power() {
            return role.equals("battery") || role.equals("upgrade");
        }

        /** Slots available for inserting materials from a pipe. */
        public boolean input() {
            return switch (role) {
                case "ingredient", "casing", "dirt", "nutrient", "dish", "tool", "grain" -> true;
                default -> false;
            };
        }

        /** Slots that can be drained by automation. */
        public boolean output() {
            return switch (role) {
                case "output", "remainder", "powder" -> true;
                default -> false;
            };
        }

        /** Physical limits apply to manual insertion, shift-clicks, hoppers and upgrades alike. */
        public int limit() {
            return switch (role) {
                case "sample", "soil_kept", "tool", "battery" -> 1;
                default -> 64;
            };
        }
    }

    /** Non-slot region in native panel coordinates. */
    public record Area(String role, int x, int y, int w, int h) {
        /** Hit-test using half-open pixel bounds. */
        public boolean contains(int px, int py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    /** Physical tank and the single associated gauge. */
    public record Tank(Area area, int capacity, boolean input) {
        /** Stable direction-independent tank role. */
        public String role() {
            return area.role();
        }
    }

    /** All registered layouts in declared order. */
    public static Map<String, MachineLayout> all() {
        return ALL;
    }

    /** Looks up one unqualified machine path. */
    public static MachineLayout get(String path) {
        var layout = ALL.get(path);
        if (layout == null) throw new IllegalArgumentException("Unknown machine " + path);
        return layout;
    }

    /** Number of slots excluding the player's own inventory. */
    public int size() {
        return slots.size() - 36;
    }

    /** Number of slots held in the working half, excluding the power supply. */
    public int materials() {
        return battery < 0 ? size() : battery;
    }

    /** Physical positions of a material group in the same order as the menu and ports. */
    public List<Integer> group(String role) {
        return java.util.stream.IntStream.range(0, materials())
                .filter(i -> slots.get(i).role().equals(role))
                .boxed()
                .toList();
    }

    /** A recipe browser is opt-in through the panel layout. */
    public boolean hasPresets() {
        return gauges.stream().anyMatch(a -> a.role().equals("presets"));
    }

    /** True for machines that may only draw power through a paired base. */
    public boolean kitchen() {
        return path.startsWith("electric_");
    }

    /** True for a kitchen power supply. */
    public boolean base() {
        return path.equals("kitchen_base");
    }

    /** Barrel machines do not accept power or upgrades. */
    public boolean passive() {
        return battery < 0;
    }

    /** Allowed number of process settings. */
    public int modes() {
        return switch (path) {
            case "organic_chamber", "soil_enricher", "barrel", "iron_barrel" -> 3;
            case "food_processor" -> 2;
            default -> 1;
        };
    }

    private static Map<String, MachineLayout> read() {
        Map<String, MachineLayout> result = new LinkedHashMap<>();
        var in = MachineLayout.class.getResourceAsStream("/cvera_layouts.json");
        if (in == null) throw new IllegalStateException("Missing machine layouts");
        try (var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            for (var entry : JsonParser.parseReader(reader).getAsJsonObject().entrySet()) {
                var path = entry.getKey();
                JsonObject data = entry.getValue().getAsJsonObject();
                if (data.has("outline")) {
                    var boxes = new ArrayList<Box>();
                    for (var raw : data.getAsJsonArray("outline")) {
                        var b = raw.getAsJsonArray();
                        boxes.add(
                                new Box(
                                        b.get(0).getAsInt(),
                                        b.get(1).getAsInt(),
                                        b.get(2).getAsInt(),
                                        b.get(3).getAsInt(),
                                        b.get(4).getAsInt(),
                                        b.get(5).getAsInt()));
                    }
                    OUTLINES.put(path, List.copyOf(boxes));
                }
                var size = data.getAsJsonArray("size");
                List<Slot> slots = new ArrayList<>();
                List<Area> areas = new ArrayList<>();
                List<Tank> tanks = new ArrayList<>();
                int battery = -1;
                for (var value : data.getAsJsonArray("slots")) {
                    var raw = value.getAsJsonObject();
                    var role = raw.get("role").getAsString();
                    if (role.equals("battery")) battery = slots.size();
                    for (int y = 0; y < raw.get("rows").getAsInt(); y++)
                        for (int x = 0; x < raw.get("cols").getAsInt(); x++)
                            slots.add(
                                    new Slot(
                                            role,
                                            raw.get("x").getAsInt() + x * 18,
                                            raw.get("y").getAsInt() + y * 18));
                }
                for (var value : data.getAsJsonArray("gauges")) {
                    var raw = value.getAsJsonObject();
                    var role = raw.get("role").getAsString();
                    var area =
                            new Area(
                                    role,
                                    raw.get("x").getAsInt(),
                                    raw.get("y").getAsInt(),
                                    raw.get("w").getAsInt(),
                                    raw.get("h").getAsInt());
                    areas.add(area);
                    if (switch (role) {
                        case "status", "energy", "progress", "rounds", "dock", "presets" -> true;
                        default -> false;
                    }) continue;
                    boolean input =
                            switch (role) {
                                case "water", "booster", "base_wine", "finished_wine" -> true;
                                default -> false;
                            };
                    int cap =
                            path.equals("barrel")
                                    ? 1000
                                    : path.equals("organic_chamber") && role.equals("water")
                                            ? 8000
                                            : 4000;
                    tanks.add(new Tank(area, cap, input));
                }
                if (slots.stream().filter(Slot::player).count() != 36
                        || tanks.size() > 2
                        || battery >= 0 && battery + 5 != slots.size() - 36)
                    throw new IllegalArgumentException("Invalid machine layout " + path);
                result.put(
                        path,
                        new MachineLayout(
                                path,
                                size.get(0).getAsInt(),
                                size.get(1).getAsInt(),
                                List.copyOf(slots),
                                List.copyOf(areas),
                                List.copyOf(tanks),
                                battery));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read machine layouts", e);
        }
        return Collections.unmodifiableMap(result);
    }
}
