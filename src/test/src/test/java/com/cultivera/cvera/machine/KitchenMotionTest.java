package com.cultivera.cvera.machine;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class KitchenMotionTest {
    private record Point(float x, float y, float z) {}

    private static List<Point> frame(String id, int turns, double ticks) {
        var points = new ArrayList<Point>();
        KitchenMotion.draw(
                id,
                turns,
                ticks,
                (x, y, z, u, v, nx, ny, nz) -> {
                    assertTrue(x >= 0 && x <= 1 && y >= 0 && y <= 1 && z >= 0 && z <= 1);
                    assertTrue(0 < u && u < 1 && 0 < v && v < 1);
                    assertEquals(1, nx * nx + ny * ny + nz * nz, 1e-5);
                    points.add(new Point(x, y, z));
                });
        return points;
    }

    @Test
    void movingPartsFollowTheirMountsThroughFourFacings() {
        for (var layout : MachineLayout.all().values()) {
            var id = layout.path();
            if (!layout.kitchen()) {
                assertTrue(frame(id, 0, 0).isEmpty());
                continue;
            }
            var start = frame(id, 0, 0);
            assertFalse(start.isEmpty());
            assertEquals(0, start.size() % 24);
            assertNotEquals(start, frame(id, 0, 1));
            for (double tick = 0; tick < 96; tick += .5) {
                var points = frame(id, 0, tick);
                for (int turn = 1; turn <= 4; turn++) {
                    var next = frame(id, turn % 4, tick);
                    for (int i = 0; i < points.size(); i++) {
                        var p = points.get(i);
                        var q = next.get(i);
                        assertEquals(1 - p.z, q.x, 1e-6);
                        assertEquals(p.y, q.y, 1e-6);
                        assertEquals(p.x, q.z, 1e-6);
                    }
                    points = next;
                }
            }
        }
    }

    @Test
    void everyMachineUsesAWorkingStripAndAStillIdleModel() throws IOException {
        var root = Path.of("assets/cvera");
        for (var layout : MachineLayout.all().values()) {
            var id = layout.path();
            var variants =
                    JsonParser.parseString(
                                    Files.readString(root.resolve("blockstates/" + id + ".json")))
                            .getAsJsonObject()
                            .getAsJsonObject("variants");
            for (var facing : List.of("north", "east", "south", "west")) {
                for (boolean active : List.of(false, true)) {
                    assertEquals(
                            "cvera:block/" + id + (active ? "_active" : ""),
                            variants.getAsJsonObject("facing=" + facing + ",active=" + active)
                                    .get("model")
                                    .getAsString());
                }
            }
            var textures =
                    JsonParser.parseString(
                                    Files.readString(
                                            root.resolve("models/block/" + id + "_active.json")))
                            .getAsJsonObject()
                            .getAsJsonObject("textures");
            assertEquals(
                    "cvera:block/" + id + "_active",
                    textures.get(layout.kitchen() ? "top" : "front").getAsString());
            var strip = root.resolve("textures/block/" + id + "_active.png");
            assertTrue(
                    JsonParser.parseString(Files.readString(Path.of(strip + ".mcmeta")))
                                    .getAsJsonObject()
                                    .getAsJsonObject("animation")
                                    .get("frametime")
                                    .getAsInt()
                            > 0);
            var png = ImageIO.read(strip.toFile());
            assertEquals(16, png.getWidth());
            assertEquals(128, png.getHeight());
            var frames = new HashSet<Integer>();
            for (int y = 0; y < png.getHeight(); y += 16)
                frames.add(Arrays.hashCode(png.getRGB(0, y, 16, 16, null, 0, 16)));
            assertEquals(8, frames.size(), id);
            var idle = ImageIO.read(root.resolve("textures/block/" + id + ".png").toFile());
            assertEquals(16, idle.getHeight());
        }
    }
}
