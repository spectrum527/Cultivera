package com.cultivera.cvera.machine;

import static org.junit.jupiter.api.Assertions.*;

import com.cultivera.cvera.ports.FaceRoutes;
import com.cultivera.cvera.ports.FaceRoutes.Channel;
import com.cultivera.cvera.power.MachinePower;
import org.junit.jupiter.api.Test;

class MachineKernelTest {
    @Test
    void everyLayoutHasOneInventoryAndNoOverlappingSlots() {
        assertEquals(14, MachineLayout.all().size());
        for (var layout : MachineLayout.all().values()) {
            var slots = layout.slots();
            assertEquals(176, layout.width());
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
        for (int eu : new int[] {0, 32767, 32768, 65535, 65536, 291200, Integer.MAX_VALUE})
            assertEquals(eu, MachinePower.unpack((short) eu, (short) (eu >>> 16)));
        assertEquals(291200, MachinePower.capacity(32000, 300, 864, 0));
        assertEquals(
                Integer.MAX_VALUE,
                MachinePower.capacity(32000, Integer.MAX_VALUE, Integer.MAX_VALUE, 256));
        var power = new MachinePower();
        power.restore(Double.NaN);
        assertEquals(0, power.stored());
        assertEquals(291200, power.receive(300000, 291200));
        assertEquals(0, power.receive(1, 36800));
        assertFalse(power.spend(300000));
        assertEquals(291200, power.stored());
        assertTrue(power.spend(259200));
        assertEquals(32000, power.stored());
        assertEquals(4800, power.receive(10000, 36800));
    }
}
