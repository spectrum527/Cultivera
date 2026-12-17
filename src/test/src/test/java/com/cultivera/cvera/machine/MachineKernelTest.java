package com.cultivera.cvera.machine;

import static org.junit.jupiter.api.Assertions.*;

import com.cultivera.cvera.ports.FaceRoutes;
import com.cultivera.cvera.ports.FaceRoutes.Channel;
import com.cultivera.cvera.power.MachinePower;
import org.junit.jupiter.api.Test;

class MachineKernelTest {
    @Test
    void applianceOutlinesTurnWithTheirFronts() {
        var corner = new MachineLayout.Box(1, 0, 2, 4, 3, 8);
        assertEquals(new MachineLayout.Box(8, 0, 1, 14, 3, 4), corner.clockwise());
        for (var path : java.util.List.of("electric_board", "electric_pot", "electric_skillet")) {
            var boxes = MachineLayout.get(path).outline();
            assertFalse(boxes.isEmpty());
            for (var box : boxes)
                assertEquals(box, box.clockwise().clockwise().clockwise().clockwise());
        }
        assertTrue(MachineLayout.get("kitchen_base").outline().isEmpty());
    }

    @Test
    void everyLayoutHasOneInventoryAndNoOverlappingSlots() {
        assertEquals(14, MachineLayout.all().size());
        for (var layout : MachineLayout.all().values()) {
            var slots = layout.slots();
            assertEquals(layout.path().equals("electric_pot"), layout.hasPresets());
            assertEquals(layout.hasPresets() ? 264 : 176, layout.width());
            assertEquals(layout.path().equals("electric_pot") ? 216 : 192, layout.height());
            assertEquals(layout.path().contains("barrel"), layout.passive());
            for (int i = 0; i < slots.size(); i++) {
                var s = slots.get(i);
                assertEquals(i >= layout.size(), s.player());
                assertTrue(s.x() >= 1 && s.x() + 16 < layout.width());
                assertTrue(s.y() >= 1 && s.y() + 16 < layout.height());
                assertFalse(s.input() && s.output());
                for (int j = 0; j < i; j++) {
                    var other = slots.get(j);
                    assertTrue(
                            Math.abs(s.x() - other.x()) >= 18 || Math.abs(s.y() - other.y()) >= 18,
                            layout.path() + " " + s.role() + " overlaps " + other.role());
                }
            }
            if (!layout.passive()) {
                int battery = layout.battery();
                assertEquals("battery", slots.get(battery).role());
                for (int row = 0; row < 4; row++)
                    assertEquals(
                            new MachineLayout.Slot("upgrade", 152, 18 + 18 * row),
                            slots.get(battery + 1 + row));
            }
        }
    }

    @Test
    void defaultFacesRespectGroupAndDirection() {
        var pot = new FaceRoutes(MachineLayout.get("electric_pot"));
        assertTrue(pot.allows(Channel.ITEM, 0, "ingredient", true));
        assertTrue(pot.allows(Channel.ITEM, 2, "dish", true));
        assertTrue(pot.allows(Channel.ITEM, 1, "output", false));
        assertTrue(pot.allows(Channel.ITEM, 3, "remainder", false));
        assertFalse(pot.allows(Channel.ITEM, 1, "remainder", false));
        assertFalse(pot.allows(Channel.ITEM, 2, "ingredient", true));
        assertFalse(pot.allows(Channel.ITEM, -1, "dish", true));
        assertTrue(pot.allows(Channel.POWER, 5, "", true));
        var chamber = new FaceRoutes(MachineLayout.get("organic_chamber"));
        assertTrue(chamber.allows(Channel.FLUID, 2, "water", true));
        assertTrue(chamber.allows(Channel.FLUID, 3, "booster", true));
        assertFalse(chamber.options(Channel.ITEM).contains("sample"));
        assertFalse(chamber.options(Channel.ITEM).contains("soil_kept"));
        assertFalse(chamber.options(Channel.ITEM).contains("battery"));
        assertFalse(chamber.options(Channel.ITEM).contains("upgrade"));
        var barrel = new FaceRoutes(MachineLayout.get("barrel"));
        assertTrue(barrel.allows(Channel.FLUID, 5, "wine", false));
        assertFalse(barrel.set(Channel.POWER, 5, 1));
    }

    @Test
    void allFacesRoundTripAndUnavailableModesClose() {
        for (var layout : MachineLayout.all().values()) {
            var policy = new FaceRoutes(layout);
            var copy = new FaceRoutes(layout);
            for (Channel c : Channel.values()) {
                assertFalse(policy.set(c, 6, 0));
                assertFalse(policy.set(c, -1, 0));
                for (int i = 0; i < policy.options(c).size(); i++) {
                    for (int f = 0; f < 6; f++) assertTrue(policy.set(c, f, i));
                    copy.restore(c, policy.packed(c));
                    for (int f = 0; f < 6; f++) assertEquals(i, copy.get(c, f));
                }
                copy.restore(c, 0xffffff);
                assertEquals(0, copy.packed(c));
            }
        }
        var routes = new FaceRoutes(MachineLayout.get("juicer"));
        for (int i = 0; i < 6; i++) routes.set(Channel.ITEM, i, 1);
        assertTrue(routes.allows(Channel.ITEM, -1, "ingredient", true));
        routes.set(Channel.ITEM, 3, 0);
        assertFalse(routes.allows(Channel.ITEM, -1, "ingredient", true));
    }

    @Test
    void tankSimulationAndTransferAreConservative() {
        var reservoir = new MachineTank(4000);
        assertEquals(4000, reservoir.fill("water", 4500, true));
        assertEquals(0, reservoir.amount());
        assertEquals(3900, reservoir.fill("water", 3900, false));
        assertEquals(0, reservoir.fill("other", 1, false));
        assertEquals(100, reservoir.fill("water", 200, false));
        var staged = reservoir.copy();
        assertEquals(4000, staged.drain(5000, true));
        assertEquals(4000, staged.drain(5000, false));
        assertEquals(4000, reservoir.amount());
        reservoir.set(staged);
        assertEquals("", reservoir.id());
        assertEquals(0, reservoir.amount());
        assertEquals(1, reservoir.fill("other", 1, false));
    }

    @Test
    void signedMenuTransportAndChargeOverflow() {
        for (long value :
                new long[] {
                    0,
                    32767,
                    32768,
                    65535,
                    65536,
                    1164800,
                    1_337_600,
                    Integer.MAX_VALUE,
                    4_000_000_000L,
                    Long.MAX_VALUE
                }) {
            assertEquals(
                    value,
                    MachinePower.unpack(
                            (short) value,
                            (short) (value >>> 16),
                            (short) (value >>> 32),
                            (short) (value >>> 48)));
        }
        assertEquals(1164800, MachinePower.capacity(128000, 300, 3456, 0));
        assertEquals(1204800, MachinePower.capacity(128000, 300, 3456, 1));
        assertEquals(1_337_600, MachinePower.capacity(128000, 300, 1344 * 3, 0));
        assertEquals(1_377_600, MachinePower.capacity(128000, 300, 1344 * 3, 1));
        assertEquals(32000, MachinePower.capacity(32000, 0, 0, 0));
        assertEquals(
                4611686014142788609L,
                MachinePower.capacity(128000, Integer.MAX_VALUE, Integer.MAX_VALUE, 256));
        assertThrows(
                ArithmeticException.class, () -> MachinePower.capacity(1, 2, Long.MAX_VALUE, 0));
        var power = new MachinePower();
        assertThrows(IllegalArgumentException.class, () -> power.restore(-1));
        assertEquals(0, power.stored());
        assertEquals(1164800, power.receive(1200000, 1164800));
        assertEquals(0, power.receive(1, 147200));
        assertFalse(power.spend(1200000));
        assertEquals(1164800, power.stored());
        assertTrue(power.spend(1036800));
        assertEquals(128000, power.stored());
        assertEquals(19200, power.receive(40000, 147200));
    }
}
