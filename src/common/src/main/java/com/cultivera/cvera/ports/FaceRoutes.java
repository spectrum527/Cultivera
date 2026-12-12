package com.cultivera.cvera.ports;

import com.cultivera.cvera.machine.MachineLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

/** Local faces use Machinera order: top, bottom, left, right, front, rear. */
public final class FaceRoutes {
    /** Channels have independent settings. */
    public enum Channel {
        ITEM,
        FLUID,
        POWER
    }

    private final int[][] routes = new int[3][6];
    private final List<String> items;
    private final List<String> fluids;
    private final boolean powered;

    /** Derives routes from the slots and physical ports actually present on the machine. */
    public FaceRoutes(MachineLayout layout) {
        var item = new ArrayList<>(List.of("off"));
        var liquid = new ArrayList<>(List.of("off"));
        var inputs =
                layout.slots().stream()
                        .filter(MachineLayout.Slot::input)
                        .map(MachineLayout.Slot::role)
                        .distinct()
                        .toList();
        var outputs =
                layout.slots().stream()
                        .filter(MachineLayout.Slot::output)
                        .map(MachineLayout.Slot::role)
                        .distinct()
                        .toList();
        if (!inputs.isEmpty()) item.add("in");
        if (!outputs.isEmpty()) item.add("out");
        item.addAll(inputs);
        item.addAll(outputs);
        items = List.copyOf(item);
        if (layout.tanks().stream().anyMatch(MachineLayout.Tank::input)) liquid.add("in");
        if (layout.tanks().stream().anyMatch(t -> !t.input())) liquid.add("out");
        for (var tank : layout.tanks()) liquid.add(tank.role());
        fluids = List.copyOf(liquid);
        powered = !layout.passive();
        if (!inputs.isEmpty())
            routes[0][0] = item.indexOf(inputs.contains("ingredient") ? "ingredient" : "in");
        if (!outputs.isEmpty())
            routes[0][1] =
                    item.indexOf(
                            outputs.contains("output")
                                    ? "output"
                                    : outputs.contains("powder") ? "powder" : "out");
        if (inputs.contains("dish")) routes[0][2] = item.indexOf("dish");
        if (inputs.contains("tool")) routes[0][2] = item.indexOf("tool");
        if (outputs.contains("remainder")) routes[0][3] = item.indexOf("remainder");
        for (var t : layout.tanks()) {
            int face = t.input() && !t.role().equals("booster") ? 2 : 3;
            routes[1][face] = liquid.indexOf(t.role());
            if (layout.passive() && !t.input()) routes[1][5] = liquid.indexOf(t.role());
        }
        if (powered) routes[2][5] = 1;
    }

    /** Available channel modes, with blocked always first. */
    public List<String> options(Channel channel) {
        return switch (channel) {
            case ITEM -> items;
            case FLUID -> fluids;
            case POWER -> powered ? List.of("off", "in") : List.of("off");
        };
    }

    /** Current mode index. */
    public int get(Channel channel, int face) {
        return routes[channel.ordinal()][face];
    }

    /** Validates a server configuration change without affecting other faces or channels. */
    public boolean set(Channel channel, int face, int mode) {
        if (face < 0 || face >= 6 || mode < 0 || mode >= options(channel).size()) return false;
        routes[channel.ordinal()][face] = mode;
        return true;
    }

    /** A negative face denotes an unsided query and requires all six faces to agree. */
    public boolean allows(Channel channel, int face, String role, boolean input) {
        return permits(
                face,
                f -> {
                    String route = options(channel).get(get(channel, f));
                    return route.equals(input ? "in" : "out")
                            || route.equals(role) && !route.equals("off");
                });
    }

    private static boolean permits(int face, IntPredicate test) {
        if (face >= 0) return face < 6 && test.test(face);
        for (int i = 0; i < 6; i++) if (!test.test(i)) return false;
        return true;
    }

    /** Packs six indices into a stable unsigned 24-bit value for saving and synchronization. */
    public int packed(Channel channel) {
        int value = 0;
        for (int f = 0; f < 6; f++) value |= get(channel, f) << (4 * f);
        return value;
    }

    /** Unrecognized saved routes fail closed. */
    public void restore(Channel channel, int value) {
        for (int f = 0; f < 6; f++)
            if (!set(channel, f, (value >>> (4 * f)) & 15)) set(channel, f, 0);
    }
}
