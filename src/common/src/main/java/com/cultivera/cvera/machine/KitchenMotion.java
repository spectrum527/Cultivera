package com.cultivera.cvera.machine;

/**
 * Moving parts of the three kitchen models. Coordinates and pivots match the north-facing
 * appliances in kitchen_models.py. Food is a visual cue only, never a copy of a private inventory.
 */
final class KitchenMotion {
    // The last two rows of all three side sheets carry the same sixteen material swatches.
    static final String SHEET = "cvera:textures/block/electric_board_side.png";
    private static final String SWATCHES = "KDLMSBWHcortaYgv";
    private static final double TURN = Math.PI * 2;

    @FunctionalInterface
    interface Vertex {
        void put(float x, float y, float z, float u, float v, float nx, float ny, float nz);
    }

    private final Vertex vertex;
    private final double facing, right, back;

    private KitchenMotion(int clockwiseTurns, Vertex vertex) {
        this.vertex = vertex;
        facing = clockwiseTurns * TURN / 4;
        right = Math.cos(facing);
        back = Math.sin(facing);
    }

    static void draw(String path, int clockwiseTurns, double ticks, Vertex target) {
        var model = new KitchenMotion(clockwiseTurns, target);
        switch (path) {
            case "electric_pot" -> model.stir(ticks);
            case "electric_board" -> model.chop(ticks);
            case "electric_skillet" -> model.toss(ticks);
            default -> {}
        }
    }

    private void stir(double ticks) {
        double angle = TURN * ticks / 48;
        // The copper paddle breaks the surface just below the motor shaft.
        box(8, 9.42, 7, 6.8, 1.05, 1.1, angle, 0, 'o', 't');
        box(8, 9.91, 7, 1.42, .64, 1.42, angle, 0, 'M', 'B');
        // Different orbits let the paddle overtake the floating vegetables.
        for (int i = 0; i < 5; i++) {
            double a = angle * .5 + i * TURN / 5;
            double r = 2.8 + .47 * Math.sin(2 * a);
            double y = 9.12 + .18 * Math.sin(3 * a);
            box(
                    8 + r * Math.cos(a),
                    y,
                    7.3 + r * Math.sin(a),
                    1.15,
                    .72,
                    .85,
                    a + .5,
                    .18,
                    "vrYvr".charAt(i),
                    "gaWgt".charAt(i));
        }
    }

    private void chop(double ticks) {
        double beat = ticks % 12 / 12;
        double rise = 1 - Math.cos(beat * TURN);
        double edge = 4.54 + .87 * rise;
        // Telescoping rod, holder, blade and polished lower edge.
        box(8, (edge + 2.2 + 8.7) / 2, 6.5, 1, 8.7 - edge - 2.2, 1, 0, 0, 'S', 'S');
        box(8, edge + 1.875, 6.5, 7, .75, 1.5, 0, 0, 'L', 'S');
        box(8, edge + 1, 6.5, 7, 1, 1, 0, 0, 'B', 'S');
        box(8, edge + .25, 6.5, 7, .5, 1, 0, 0, 'W', 'W');

        // The feed advances only when the blade is clear. Slices kick out to opposite sides.
        double feed = Math.max(0, (rise - 1.35) / .65);
        box(8, 5.08, 8.8 - feed * .52, 1.8, 1.14, 3.5 + feed, 0, 0, 'r', 'a');
        box(8, 5.05, 10.94, 1.3, .96, .86, 0, 0, 'v', 'g');
        for (int i = 0; i < 2; i++) {
            double slide = (ticks % 24 / 24 + .5 * i) % 1;
            double hop = Math.max(0, Math.sin(Math.min(slide * 4, 1) * Math.PI));
            double scale = Math.min(1, 5 * (1 - slide));
            box(
                    8 + (i == 0 ? -4 : 4) * slide,
                    4.51 + .37 * scale + .48 * hop,
                    5.46 - 1.8 * slide,
                    1.8 * scale,
                    .74 * scale,
                    .86 * scale,
                    slide,
                    0,
                    'r',
                    't');
        }
    }

    private void toss(double ticks) {
        double beat = ticks % 36 / 36;
        // Pivot the whole turner about the gear case. Its lip clears the hot plate on return.
        double swing = .495 - .685 * Math.cos(TURN * (beat - .14));
        double sin = Math.sin(swing);
        double cos = Math.cos(swing);
        box(7.5, 8.95 - 1.65 * cos, 10.9 - 1.65 * sin, .85, 3.4, .9, 0, swing, 'M', 'S');
        box(
                7.5,
                8.95 - 3.3 * cos + sin,
                10.9 - 3.3 * sin - cos,
                3.18,
                .46,
                2.86,
                0,
                swing,
                'S',
                'B');
        // Launch in a staggered arc. The pieces turn in flight and fall back to the pan.
        for (int i = 0; i < 5; i++) {
            double flight = Math.min(1, ((beat + .66 - i * .034) % 1) / .42);
            double arc = 4 * flight * (1 - flight);
            double x = 4.66 + 1.63 * i + .15 * (i - 2) * arc;
            double y = 5.41 + (i % 2 == 0 ? 5.5 : 4.36) * arc;
            double z = 7.85 + (i % 2 == 0 ? 0 : 1.35) - .7 * arc;
            box(
                    x,
                    y,
                    z,
                    1.31,
                    .8,
                    1.54,
                    .19 * i,
                    TURN * flight,
                    "rvotr".charAt(i),
                    "agYgt".charAt(i));
        }
    }

    // Vertex indices use one bit per positive half-axis (x, y, z). Each quad winds outward.
    private static final int[][] FACES = {
        {0, 4, 6, 2}, {1, 3, 7, 5}, {0, 1, 5, 4}, {2, 6, 7, 3}, {0, 2, 3, 1}, {4, 5, 7, 6}
    };

    private record Axis(double x, double y, double z) {}

    private void box(
            double x,
            double y,
            double z,
            double width,
            double height,
            double depth,
            double yaw,
            double pitch,
            char sides,
            char top) {
        double cx = 8 + right * (x - 8) - back * (z - 8);
        double cz = 8 + back * (x - 8) + right * (z - 8);
        double c = Math.cos(yaw + facing), s = Math.sin(yaw + facing);
        double cp = Math.cos(pitch), sp = Math.sin(pitch);
        Axis a = new Axis(c, 0, s),
                b = new Axis(-s * sp, cp, c * sp),
                d = new Axis(-s * cp, -sp, c * cp);
        for (int face = 0; face < FACES.length; face++) {
            Axis normal = face < 2 ? a : face < 4 ? b : d;
            int sign = (face & 1) == 0 ? -1 : 1;
            float u = (SWATCHES.indexOf(face == 3 ? top : sides) + .5f) / 16;
            for (int corner : FACES[face]) {
                double dx = (corner & 1) == 0 ? -width / 2 : width / 2;
                double dy = (corner & 2) == 0 ? -height / 2 : height / 2;
                double dz = (corner & 4) == 0 ? -depth / 2 : depth / 2;
                vertex.put(
                        (float) (cx + dx * a.x + dy * b.x + dz * d.x) / 16,
                        (float) (y + dy * b.y + dz * d.y) / 16,
                        (float) (cz + dx * a.z + dy * b.z + dz * d.z) / 16,
                        u,
                        14.5f / 16,
                        (float) normal.x * sign,
                        (float) normal.y * sign,
                        (float) normal.z * sign);
            }
        }
    }
}
