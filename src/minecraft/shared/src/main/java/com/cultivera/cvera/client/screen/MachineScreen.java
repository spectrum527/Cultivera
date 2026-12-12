package com.cultivera.cvera.client.screen;

import com.cultivera.cvera.machine.MachineLayout;
import com.cultivera.cvera.machine.MachineMenu;
import com.cultivera.cvera.machine.MachineMenu.Field;
import com.cultivera.cvera.machine.MachineStatus;
import com.cultivera.cvera.ports.FaceRoutes;
import com.cultivera.cvera.ports.FaceRoutes.Channel;
import com.machinera.mhera.gui.AuthoredScreen;
import com.machinera.mhera.gui.PanelCanvas;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

/** Shared native panel. All mutations are container intents, never local inventory writes. */
final class MachineScreen extends AuthoredScreen<MachineMenu> {
    private static final int INK = 0xff203641,
            EDGE = 0xff435d6a,
            SHINE = 0xffedf6fb,
            STEEL = 0xffaebecc,
            SURFACE = 0xffc1d1dc,
            CYAN = 0xff39ced7,
            WELL = 0xff6d8492,
            GREEN = 0xff34714e,
            GOLD = 0xfff4c65a;
    private final MachineLayout layout;
    private final FaceRoutes routes;
    private final MachineLayout.Area status;
    private boolean sides, confirm;
    private int face;
    private int focus = -1;

    MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, menu.layout().width(), menu.layout().height());
        layout = menu.layout();
        routes = new FaceRoutes(layout);
        status =
                layout.gauges().stream()
                        .filter(g -> g.role().equals("status"))
                        .findFirst()
                        .orElseThrow();
    }

    private static Component t(String key, Object... args) {
        return Component.translatable("gui.cvera.machine." + key, args);
    }

    private int read(Field field) {
        return menu.value(field);
    }

    private static void rect(PanelCanvas c, int x, int y, int w, int h, int colour) {
        if (w > 0 && h > 0) c.fill(x, y, x + w, y + h, colour);
    }

    private static void bevel(PanelCanvas c, int x, int y, int w, int h, int color, boolean inset) {
        rect(c, x, y, w, h, inset ? SHINE : EDGE);
        rect(c, x, y, w - 1, h - 1, inset ? EDGE : SHINE);
        rect(c, x + 1, y + 1, w - 2, h - 2, color);
    }

    private static void button(
            PanelCanvas c, int x, int y, int w, int h, Component name, boolean on) {
        bevel(c, x, y, w, h, on ? INK : SURFACE, on);
        c.fittedText(name, x + w / 2, y + (h - 8) / 2, w - 3, on ? SHINE : INK);
    }

    private static int pixels(int value, int maximum, int length) {
        return maximum <= 0
                ? 0
                : (int) Math.min(length, Math.max(0, (long) value * length / maximum));
    }

    private String state() {
        return MachineStatus.values()[
                Math.min(MachineStatus.values().length - 1, read(Field.STATUS))]
                .name()
                .toLowerCase(Locale.ROOT);
    }

    private String route(Channel channel) {
        int value =
                read(
                        switch (channel) {
                            case ITEM -> Field.ITEM;
                            case FLUID -> Field.FLUID;
                            case POWER -> Field.EU;
                        });
        int option = (value >>> (4 * face)) & 15;
        var choices = routes.options(channel);
        return choices.get(option < choices.size() ? option : 0);
    }

    private Component faceLabel(Channel channel) {
        return t(channel.name().toLowerCase(Locale.ROOT))
                .copy()
                .append(" ")
                .append(t(route(channel)));
    }

    private Component mode() {
        if (layout.passive()) return t("grade", read(Field.MODE) + 1);
        if (layout.modes() > 1)
            return t((layout.modes() == 3 ? "mode." : "grind.") + read(Field.MODE));
        return t(read(Field.FILTER) == 1 ? "unlock" : "lock");
    }

    @Override
    protected void paint(PanelCanvas c) {
        rect(c, 0, 0, imageWidth, imageHeight, INK);
        bevel(c, 1, 1, imageWidth - 2, imageHeight - 2, STEEL, false);
        rect(c, 3, 3, imageWidth - 6, 12, 0xffd3e1e8);
        rect(c, 4, 4, 3, 10, layout.passive() ? 0xff9a5548 : GREEN);
        c.fittedText(title, 61, 6, 102, INK);
        if (!layout.passive()) {
            boolean locked = read(Field.FILTER) != 0;
            bevel(c, 114, 4, 15, 11, locked ? INK : SURFACE, locked);
            int lockColor = locked ? GOLD : EDGE;
            rect(c, 118, 9, 7, 4, lockColor);
            rect(c, 119, 7, 1, 2, lockColor);
            rect(c, 120, 6, 3, 1, lockColor);
            rect(c, 123, 7, 1, locked ? 2 : 1, lockColor);
            rect(c, 121, 10, 1, 2, locked ? INK : SHINE);
            button(c, 130, 4, 12, 11, Component.literal("×"), false);
        }
        int signal = read(Field.REDSTONE);
        bevel(c, 143, 4, 13, 11, signal == 1 ? INK : SURFACE, signal != 0);
        int red = signal == 1 ? WELL : 0xffbc3034;
        rect(c, 146, 10, 7, 2, red);
        rect(c, 148, 7, 3, 3, red);
        rect(c, 147, 9, 5, 2, red);
        if (signal == 2) rect(c, 147, 6, 5, 1, INK);
        button(c, 157, 4, 14, 11, Component.literal("≡"), sides);
        int line = layout.height() - 89;
        rect(c, 5, line, 166, 1, EDGE);
        rect(c, 5, line + 1, 166, 1, SHINE);
        for (int i = 0; i < layout.slots().size(); i++) {
            var s = layout.slots().get(i);
            int x = s.x(), y = s.y();
            int color = s.player() ? 0xff859aa7 : s.output() ? 0xff547385 : WELL;
            if (s.power() && read(Field.ATTACHED) == 0) color = INK;
            bevel(c, x - 1, y - 1, 18, 18, color, true);
            if (s.player()) continue;
            if (s.input()) rect(c, x + 2, y, 12, 1, 0xff9dcc85);
            if (s.output()) rect(c, x + 2, y + 15, 12, 1, CYAN);
            if (s.role().equals("sample")
                    || s.role().equals("soil_kept")
                    || menu.locked(i) && !layout.path().equals("electric_pot")) {
                rect(c, x - 6, y + 6, 5, 5, GOLD);
                rect(c, x - 5, y + 3, 3, 3, GOLD);
                rect(c, x - 4, y + 4, 1, 2, INK);
            }
            if (s.role().equals("battery") && !menu.getSlot(i).hasItem()) {
                rect(c, x + 7, y + 3, 3, 5, GOLD);
                rect(c, x + 5, y + 7, 6, 2, GOLD);
                rect(c, x + 6, y + 9, 2, 4, GOLD);
            }
            if (s.role().equals("upgrade") && !menu.getSlot(i).hasItem()) {
                rect(c, x + 4, y + 7, 8, 2, 0xffa2bbc9);
                rect(c, x + 7, y + 4, 2, 8, 0xffa2bbc9);
            }
        }
        for (var a : layout.gauges()) {
            int x = a.x(), y = a.y(), w = a.w(), h = a.h();
            switch (a.role()) {
                case "energy" -> {
                    bevel(c, x - 1, y - 1, w + 2, h + 2, INK, true);
                    int filled = pixels(read(Field.ENERGY), read(Field.CAPACITY), h);
                    rect(c, x, y + h - filled, w, filled, GOLD);
                    for (int dy = 4; dy < h; dy += 4) rect(c, x, y + dy, w, 1, 0xff655d4e);
                }
                case "progress" -> {
                    int elapsed = pixels(read(Field.PROGRESS), read(Field.DURATION), w);
                    for (int i = 0; i < w; i++) {
                        int half = i < w - 6 ? 3 : Math.max(1, w - i);
                        rect(c, x + i, y + h / 2 - half, 1, half * 2, i < elapsed ? CYAN : EDGE);
                    }
                }
                case "dock" -> {
                    bevel(c, x, y, w, h, WELL, true);
                    c.fittedText(t("dock"), x + w / 2, y + h / 2 - 4, w - 6, SHINE);
                }
                case "rounds" -> {
                    int grade = read(Field.GRADE);
                    for (int i = 0; i < 3; i++) {
                        int offset = x + i * 16;
                        bevel(c, offset, y, 15, 16, i < grade ? GREEN : WELL, true);
                        c.text(
                                Component.literal(Integer.toString(i + 1)),
                                offset + 7,
                                y + 4,
                                SHINE,
                                true);
                    }
                    bevel(c, x, y + 18, w, 8, INK, true);
                    rect(
                            c,
                            x + 1,
                            y + 19,
                            pixels(read(Field.PROGRESS), read(Field.DURATION), w - 2),
                            5,
                            CYAN);
                    if (grade > 0)
                        button(c, x, y + 29, w, 14, t(confirm ? "warn" : "open"), confirm);
                }
                case "status" -> paintStatus(c);
                default -> {
                    int index = layout.tanks().get(0).role().equals(a.role()) ? 0 : 1;
                    var tank = layout.tanks().get(index);
                    int amount = read(index == 0 ? Field.AMOUNT0 : Field.AMOUNT1);
                    int id = read(index == 0 ? Field.ID0 : Field.ID1);
                    bevel(c, x - 1, y - 1, w + 2, h + 2, INK, true);
                    int filled = pixels(amount, tank.capacity(), h);
                    if (filled > 0 && id > 0) c.fluid(id, x, y + h - filled, w, filled);
                    for (int dy = 0; dy < h; dy += 6)
                        rect(c, x, y + dy, dy % 18 == 0 ? 5 : 3, 1, SHINE);
                    rect(c, x, y + h + 1, w, 2, tank.input() ? GREEN : CYAN);
                }
            }
        }
        if (focus >= 0) {
            var controls = controls();
            if (focus < controls.size()) {
                var target = controls.get(focus);
                rect(c, target.x(), target.y() + target.h() - 2, target.w(), 2, GOLD);
            }
        }
    }

    private List<MachineLayout.Area> controls() {
        var result = new ArrayList<MachineLayout.Area>();
        result.add(new MachineLayout.Area("ports", 157, 4, 14, 11));
        result.add(new MachineLayout.Area("signal", 143, 4, 13, 11));
        if (!layout.passive()) {
            result.add(new MachineLayout.Area("lock", 114, 4, 15, 11));
            result.add(new MachineLayout.Area("cancel", 130, 4, 12, 11));
        }
        int x = status.x(), y = status.y();
        if (sides) {
            result.add(new MachineLayout.Area("side", x, y, 19, 15));
            int span = (status.w() - 19) / 3;
            for (int i = 0; i < 3; i++)
                result.add(new MachineLayout.Area("channel", x + 19 + i * span, y, span, 15));
        } else {
            if (layout.modes() > 1) result.add(new MachineLayout.Area("mode", x, y, 49, 15));
            if (layout.path().equals("iron_barrel"))
                result.add(new MachineLayout.Area("batches", x + 49, y, 36, 15));
            if (layout.passive() && read(Field.GRADE) > 0)
                result.add(new MachineLayout.Area("valve", 74, 59, 48, 14));
        }
        return result;
    }

    @Override
    protected boolean panelKeyPressed(int key, int scan, int modifiers) {
        boolean previous = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0;
        if (key == GLFW.GLFW_KEY_TAB) {
            int count = controls().size();
            focus =
                    focus < 0
                            ? (previous ? count - 1 : 0)
                            : Math.floorMod(focus + (previous ? -1 : 1), count);
            return true;
        }
        if (focus >= 0
                && (key == GLFW.GLFW_KEY_ENTER
                        || key == GLFW.GLFW_KEY_KP_ENTER
                        || key == GLFW.GLFW_KEY_SPACE)) {
            var controls = controls();
            if (focus >= controls.size()) focus = 0;
            var area = controls.get(focus);
            int action =
                    actionAt(area.x() + area.w() / 2, area.y() + area.h() / 2, previous ? 1 : 0);
            if (action >= 0 && minecraft != null && minecraft.gameMode != null)
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
            return true;
        }
        return super.panelKeyPressed(key, scan, modifiers);
    }

    private void paintStatus(PanelCanvas c) {
        int x = status.x(), y = status.y(), w = status.w(), h = status.h();
        if (sides) {
            button(c, x, y, 19, h, t("face." + face), true);
            int span = (w - 19) / 3;
            for (var channel : Channel.values())
                button(
                        c,
                        x + 19 + channel.ordinal() * span,
                        y,
                        span,
                        h,
                        faceLabel(channel),
                        !route(channel).equals("off"));
            return;
        }
        int width = layout.passive() ? 49 : layout.modes() > 1 ? 50 : 0;
        if (width > 0) button(c, x, y, width, h, mode(), false);
        if (layout.path().equals("iron_barrel")) {
            button(c, x + width, y, 36, h, t("batch", read(Field.BATCHES)), false);
            width += 36;
        }
        bevel(c, x + width, y, w - width, h, INK, true);
        var label = t(state()).copy();
        if (read(Field.YIELD) > 0) label.append(" ").append(t("net", read(Field.YIELD)));
        c.fittedText(
                label,
                x + width + (w - width) / 2,
                y + 4,
                w - width - 4,
                read(Field.STATUS) == MachineStatus.RUNNING.ordinal() ? CYAN : SHINE);
    }

    @Override
    protected Component tooltipAt(int x, int y) {
        if (y >= 4 && y < 15 && x >= 114 && x <= 170) {
            if (x >= 157) return t("configure");
            if (x >= 143) return t("control." + read(Field.REDSTONE));
            if (!layout.passive())
                return x >= 130 ? t("cancel") : t(read(Field.FILTER) == 1 ? "unlock" : "lock");
        }
        for (int i = 0; i < layout.size(); i++) {
            var s = layout.slots().get(i);
            if (x < s.x() || x >= s.x() + 16 || y < s.y() || y >= s.y() + 16) continue;
            var result = t(s.role()).copy();
            if (menu.locked(i)) result.append(" · ").append(t("locked"));
            else if (s.role().equals("sample") || s.role().equals("soil_kept"))
                result.append(" · ").append(t("manual"));
            return result;
        }
        for (var a : layout.gauges())
            if (a.contains(x, y)) {
                switch (a.role()) {
                    case "energy":
                        return t(
                                "cost",
                                read(Field.ENERGY),
                                read(Field.CAPACITY),
                                read(Field.VOLTAGE),
                                read(Field.POWER),
                                (long) read(Field.POWER) * read(Field.DURATION));
                    case "rounds":
                    case "progress":
                        return t(
                                "elapsed",
                                read(Field.PROGRESS),
                                read(Field.DURATION),
                                read(Field.POWER));
                    case "dock":
                        return t("dock");
                    case "status":
                        {
                            if (!sides) return null;
                            int index = (x - a.x() - 19) / ((a.w() - 19) / 3);
                            return x >= a.x() + 19 && index < 3
                                    ? faceLabel(Channel.values()[index])
                                    : t("alternate");
                        }
                    default:
                        {
                            int i = layout.tanks().get(0).role().equals(a.role()) ? 0 : 1;
                            var tank = layout.tanks().get(i);
                            return t(
                                    "tank",
                                    t(a.role()),
                                    WorkshopPlatform.previewFluid(
                                            read(i == 0 ? Field.ID0 : Field.ID1)),
                                    read(i == 0 ? Field.AMOUNT0 : Field.AMOUNT1),
                                    tank.capacity(),
                                    read(i == 0 ? Field.DOSE0 : Field.DOSE1));
                        }
                }
            }
        if (layout.passive() && x >= 74 && x < 122 && y >= 59 && y < 73)
            return t(confirm ? "warn" : "valve");
        return null;
    }

    @Override
    protected int actionAt(int x, int y, int button) {
        if (button != 0 && button != 1) return -1;
        if (y >= 4 && y < 15 && x >= 114 && x <= 170) {
            if (x >= 157) {
                sides = !sides;
                return -1;
            }
            if (x >= 143) return 1;
            if (!layout.passive()) return x >= 130 ? 3 : 2;
        }
        if (status.contains(x, y)) {
            int dx = x - status.x();
            if (sides) {
                if (dx < 19) {
                    face = Math.floorMod(face + (button == 0 ? 1 : -1), 6);
                    return -1;
                }
                int channel = (dx - 19) / ((status.w() - 19) / 3);
                return channel < 3 ? (button == 0 ? 10 : 28) + channel * 6 + face : -1;
            }
            if (layout.modes() > 1 && dx < (layout.passive() ? 49 : 50)) return 0;
            if (layout.path().equals("iron_barrel") && dx < 85) return 4;
        }
        if (layout.passive() && read(Field.GRADE) > 0 && x >= 74 && x < 122 && y >= 59 && y < 73) {
            confirm = !confirm;
            return confirm ? -1 : 5;
        }
        confirm = false;
        return -1;
    }
}
