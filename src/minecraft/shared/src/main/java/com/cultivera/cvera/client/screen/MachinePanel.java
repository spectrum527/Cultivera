package com.cultivera.cvera.client.screen;

import com.cultivera.cvera.machine.MachineLayout;
import com.cultivera.cvera.machine.MachineLayout.Area;
import com.cultivera.cvera.machine.MachineMenu;
import com.cultivera.cvera.ports.FaceRoutes.Channel;
import com.machinera.mhera.gui.PanelCanvas;
import net.minecraft.network.chat.Component;

/** Native-pixel parts from the installed Machinera GUI atlases. All coordinates are panel-local. */
final class MachinePanel {
    static final int INK = 0xff323b48;
    static final int LCD = 0xff8de6ee;
    static final int LIGHT = 0xffdce4ec;
    static final int GOLD = 0xffffc558;
    private static final String CANNER = "guicanner";
    private static final String COMMON = "common";

    private MachinePanel() {}

    static int pixels(long value, long maximum, int length) {
        if (maximum <= 0 || value <= 0) return 0;
        return Math.max(1, (int) ((double) Math.min(value, maximum) / maximum * length));
    }

    static void chassis(PanelCanvas c, MachineMenu menu) {
        var layout = menu.layout();
        c.frame(0, 0, layout.width(), layout.height());
        var player = layout.slots().get(layout.size());
        c.blit(CANNER, player.x() - 1, player.y() - 6, 7, 104, 162, 2);
        c.inventory(player.x(), player.y(), layout.slots().get(layout.size() + 27).y());
        for (int i = 0; i < layout.size(); i++) {
            var slot = layout.slots().get(i);
            int x = slot.x(), y = slot.y();
            switch (slot.role()) {
                case "battery" -> c.blit(CANNER, x - 1, y - 1, 7, 77, 18, 18);
                case "upgrade" -> c.blit(CANNER, x - 1, y - 1, 151, 22, 18, 18);
                case "output" -> {
                    if (layout.path().equals("can_shaper")
                            || layout.path().equals("soil_enricher")
                            || layout.path().equals("electric_skillet"))
                        c.blit(COMMON, x - 5, y - 5, 99, 35, 26, 26);
                    else c.slot(x, y);
                }
                default -> c.slot(x, y);
            }
            if (slot.power() && !menu.getSlot(i).isActive())
                c.fill(x, y, x + 16, y + 16, 0x99101923);
            if (slot.role().equals("sample")
                    || slot.role().equals("soil_kept")
                    || menu.locked(i) && !layout.path().equals("electric_pot"))
                padlock(c, x - 7, y + 5, true);
        }
    }

    private static void padlock(PanelCanvas c, int x, int y, boolean locked) {
        int color = locked ? GOLD : INK;
        c.fill(x + 1, y, x + 4, y + 1, color);
        c.fill(x, y + 1, x + 1, y + 3, color);
        c.fill(x + 4, y + 1, x + 5, y + (locked ? 3 : 2), color);
        c.fill(x, y + 3, x + 5, y + 7, color);
        c.fill(x + 2, y + 4, x + 3, y + 6, locked ? INK : LIGHT);
    }

    static void power(PanelCanvas c, Area a, long stored, long capacity) {
        int x = a.x(), y = a.y();
        // Match the chemical pool's lightning bolt, recessed FE gauge and discharge socket.
        c.blit(COMMON, x + 1, y, 100, 65, 7, 13);
        int lit = pixels(stored, capacity, 13);
        if (lit > 0) c.blit(COMMON, x + 1, y + 13 - lit, 116, 78 - lit, 7, lit);
        c.blit("guichemicalpool", x, y + 17, 11, 43, 11, 26);
        int fill = pixels(stored, capacity, 21);
        int bottom = y + 40;
        if (fill > 0) {
            c.fill(x + 2, bottom - fill, x + 8, bottom, 0xffd64526);
            c.fill(x + 3, bottom - fill, x + 5, bottom, 0xfff49a30);
            for (int dy = 4; dy < fill; dy += 4)
                c.fill(x + 2, bottom - dy, x + 8, bottom - dy + 1, 0x6610161e);
        }
        c.fill(x + 4, y + 43, x + 5, y + a.h(), INK);
        c.fill(x + 5, y + 43, x + 6, y + a.h(), LIGHT);
    }

    static void progress(PanelCanvas c, Area a, String path, int work, int duration) {
        // The working frame is always sixteen rows below the idle silhouette in common.png.
        int v =
                switch (path) {
                    case "food_processor" -> 34;
                    case "can_shaper" -> 65;
                    case "juicer" -> 97;
                    default -> 0;
                };
        int w = v >= 65 ? 20 : 21;
        int h = v == 0 ? 15 : v == 34 ? 11 : 13;
        int x = a.x() + (a.w() - w) / 2, y = a.y() + (a.h() - h) / 2;
        c.blit(COMMON, x, y, 166, v, w, h);
        int filled = pixels(work, duration, w);
        if (filled > 0) c.blit(COMMON, x, y, 166, v + 16, filled, h);
    }

    static void tank(PanelCanvas c, MachineLayout.Tank tank, int amount, int fluid) {
        // The canner's 19x58 housing includes its coloured cap and a 15x50 fluid window.
        var a = tank.area();
        int x = a.x(), y = a.y();
        c.blit(CANNER, x, y, tank.input() ? 30 : 127, 18, 19, 58);
        if (tank.role().equals("booster")) c.fill(x + 1, y + 1, x + 18, y + 2, 0xff81d979);
        int filled = pixels(amount, tank.capacity(), 50);
        if (filled > 0 && fluid > 0) c.fluid(fluid, x + 2, y + 56 - filled, 15, filled);
        c.blit(CANNER, x + 9, y + 10, 185, 79, 7, 41);
    }

    static void lcd(PanelCanvas c, int x, int y, int w, int h) {
        c.fill(x, y, x + w, y + h, 0xff181d24);
        c.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xff344252);
        c.fill(x + 2, y + 2, x + w - 1, y + h - 1, 0xff141e29);
        for (int line = y + 3; line < y + h - 1; line += 2)
            c.fill(x + 2, line, x + w - 1, line + 1, 0xff19232e);
    }

    static void button(PanelCanvas c, Area a, boolean down, boolean hover) {
        int x = a.x(), y = a.y(), right = x + a.w(), bottom = y + a.h();
        c.fill(x, y, right, bottom, hover ? 0xff287e96 : 0xff252e39);
        c.fill(x + 1, y + 1, right - 1, bottom - 1, down ? 0xff111b27 : LIGHT);
        c.fill(x + 2, y + 2, right - 1, bottom - 1, down ? 0xff516678 : 0xff5a6675);
        c.fill(
                x + 2,
                y + 2,
                right - 2,
                bottom - 2,
                down ? (hover ? 0xff2b485b : 0xff1c303f) : (hover ? 0xffbecad6 : 0xffa6b3c0));
    }

    static void icon(PanelCanvas c, Area a, boolean down, int signal) {
        int x = a.x() + a.w() / 2, y = a.y() + a.h() / 2;
        switch (a.role()) {
            case "lock" -> padlock(c, x - 2, y - 3, down);
            case "cancel" -> c.blit(COMMON, x - 3, y - 3, 214, 50, 6, 7);
            case "signal" -> {
                c.blit(CANNER, x - 3, y - 3, 197, 64, 7, 7);
                if (signal == 1) c.fill(x - 4, y, x + 5, y + 1, LIGHT);
                if (signal == 2) c.fill(x - 3, y - 4, x + 4, y - 3, GOLD);
            }
            case "ports" -> {
                int ink = down ? LCD : INK;
                for (int i = -3; i <= 3; i += 3) {
                    c.fill(x - 4, y + i, x + 5, y + i + 1, ink);
                    int knob = i == 0 ? x + 1 : x - 3;
                    c.fill(knob, y + i - 1, knob + 2, y + i + 2, ink);
                }
            }
        }
    }

    static void channel(PanelCanvas c, Area a, Channel channel, Component route, boolean active) {
        int x = a.x() + 3, y = a.y() + 3;
        switch (channel) {
            case ITEM -> c.blit(CANNER, x + 2, y + 2, 197, 21, 7, 8);
            case FLUID -> c.blit(COMMON, x, y - 1, 111, 111, 12, 15);
            case POWER -> c.blit(COMMON, x + 2, y - 1, 116, 65, 7, 13);
        }
        c.fittedText(route, a.x() + (a.w() + 12) / 2, a.y() + 5, a.w() - 17, active ? LCD : INK);
    }
}
