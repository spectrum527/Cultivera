package com.cultivera.cvera.client.screen;

import static com.cultivera.cvera.client.screen.MachinePanel.*;

import com.cultivera.cvera.machine.MachineLayout.Area;
import com.cultivera.cvera.machine.MachineMenu;
import com.cultivera.cvera.machine.MachineMenu.Field;
import com.cultivera.cvera.machine.PresetPage;
import com.machinera.mhera.gui.PanelCanvas;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Menu-local, non-inventory recipe cells. No stack can be taken from the preview. */
final class PresetPanel {
    private final MachineMenu menu;
    private final Area zone;
    private final List<Area> choices;

    PresetPanel(MachineMenu menu, Area zone) {
        this.menu = menu;
        this.zone = zone;
        choices =
                java.util.stream.IntStream.range(0, PresetPage.SIZE)
                        .mapToObj(
                                i ->
                                        new Area(
                                                "recipe",
                                                zone.x() + 20 * (i % 4),
                                                zone.y() + 20 * (i / 4),
                                                20,
                                                20))
                        .toList();
    }

    private static Component t(String key) {
        return Component.translatable("gui.cvera.machine." + key);
    }

    void controls(List<Area> list) {
        list.addAll(choices);
        list.add(new Area("previous", zone.x(), zone.y() + 82, 18, 15));
        list.add(new Area("next", zone.x() + 62, zone.y() + 82, 18, 15));
        list.add(new Area("free", zone.x(), zone.y() + 173, 80, 17));
    }

    private int selected() {
        return menu.value(Field.PRESET);
    }

    private int page() {
        return menu.value(Field.PAGE);
    }

    private Area ingredient(int i) {
        return new Area("part", zone.x() + 1 + i % 3 * 18, zone.y() + 133 + i / 3 * 18, 18, 18);
    }

    private Area dish() {
        return new Area("dish", zone.x() + 61, zone.y() + 142, 18, 18);
    }

    void paint(PanelCanvas c) {
        int x = zone.x(), y = zone.y(), mid = x + 40;
        c.fittedText(t(selected() == 0 ? "ingredient" : "buffer"), 54, 62, 53, INK);
        c.fittedText(t("dish"), 93, 66, 41, INK);
        c.fittedText(t("output"), 137, 58, 30, INK);
        c.fill(x - 5, 6, x - 4, y + zone.h(), 0xff788590);
        c.fill(x - 4, 6, x - 3, y + zone.h(), LIGHT);
        c.fittedText(t("presets"), mid, 6, 78, INK);
        lcd(c, x + 19, y + 82, 42, 15);
        c.fittedText(
                Component.literal((page() + 1) + " / " + Math.max(1, menu.value(Field.PAGES))),
                mid,
                y + 86,
                40,
                LCD);
        lcd(c, x, y + 101, 80, 18);
        var product = menu.book().icon(PresetPage.RESULT);
        c.fittedText(
                selected() < 0
                        ? t("invalid")
                        : product.isEmpty()
                                ? t("pick")
                                : product.getHoverName()
                                        .copy()
                                        .append(
                                                product.getCount() > 1
                                                        ? " ×" + product.getCount()
                                                        : ""),
                mid,
                y + 106,
                76,
                selected() < 0 ? GOLD : LCD);
        c.fittedText(t("per_batch"), x + 28, y + 122, 52, INK);
        c.fittedText(t("dish"), x + 70, y + 122, 22, INK);
        for (int i = 0; i < 6; i++) {
            var a = ingredient(i);
            c.slot(a.x() + 1, a.y() + 1);
        }
        var dish = dish();
        c.slot(dish.x() + 1, dish.y() + 1);
        if (menu.book().icon(PresetPage.VESSEL).isEmpty())
            c.fill(dish.x() + 6, dish.y() + 8, dish.x() + 12, dish.y() + 10, INK);
    }

    void drawControl(PanelCanvas c, Area a, boolean hover) {
        if (a.role().equals("recipe")) {
            int i = choices.indexOf(a);
            boolean active = selected() == page() * PresetPage.SIZE + i + 1;
            c.fill(
                    a.x(),
                    a.y(),
                    a.x() + 20,
                    a.y() + 20,
                    active ? 0xff058c91 : hover ? GOLD : 0xffb2b9c4);
            c.slot(a.x() + 2, a.y() + 2);
            return;
        }
        boolean free = a.role().equals("free") && selected() == 0 && menu.value(Field.FILTER) == 0;
        button(c, a, free, hover);
        c.fittedText(
                switch (a.role()) {
                    case "previous" -> Component.literal("<");
                    case "next" -> Component.literal(">");
                    default -> t("free");
                },
                a.x() + a.w() / 2,
                a.y() + 4,
                a.w() - 4,
                free ? LCD : INK);
    }

    int action(Area a) {
        return switch (a.role()) {
            case "previous" -> PresetPage.PREVIOUS;
            case "next" -> PresetPage.NEXT;
            case "free" -> PresetPage.CLEAR;
            default -> PresetPage.choice(page(), choices.indexOf(a));
        };
    }

    Component tooltip(int x, int y) {
        for (int i = 0; i < choices.size(); i++) {
            if (!choices.get(i).contains(x, y)) continue;
            var stack = menu.book().icon(i);
            if (stack.isEmpty()) return null;
            return stack.getHoverName()
                    .copy()
                    .append(" ×" + stack.getCount())
                    .append(" · ")
                    .append(
                            t(
                                    menu.value(Field.LOCKS) != 0 || hasMeal()
                                            ? "finish_first"
                                            : "select"));
        }
        for (int i = 0; i < 6; i++)
            if (ingredient(i).contains(x, y)) {
                var stack = menu.book().icon(PresetPage.SIZE + i);
                return stack.isEmpty() ? null : stack.getHoverName();
            }
        if (dish().contains(x, y)) {
            var stack = menu.book().icon(PresetPage.VESSEL);
            return stack.isEmpty()
                    ? null
                    : stack.getHoverName()
                            .copy()
                            .append(" ×" + menu.book().icon(PresetPage.RESULT).getCount());
        }
        if (y >= zone.y() + 173) return t("free_hint");
        return null;
    }

    private boolean hasMeal() {
        return menu.layout().group("holding").stream().anyMatch(i -> menu.getSlot(i).hasItem());
    }

    interface Painter {
        void draw(ItemStack stack, int x, int y);
    }

    void icons(Painter painter) {
        for (int i = 0; i <= PresetPage.VESSEL; i++) {
            var stack = menu.book().icon(i);
            if (stack.isEmpty()) continue;
            var a =
                    i < choices.size()
                            ? choices.get(i)
                            : i == PresetPage.VESSEL ? dish() : ingredient(i - PresetPage.SIZE);
            int padding = (a.w() - 16) / 2;
            painter.draw(stack, a.x() + padding, a.y() + padding);
        }
    }
}
