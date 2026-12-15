package com.cultivera.cvera.compat.viewer;

import com.cultivera.cvera.machine.MachineMenu;
import java.util.List;
import net.minecraft.world.inventory.Slot;

/**
 * Slot mappings never expose output, holding, upgrade, remainder or battery slots to a transfer.
 */
final class RecipeTransfer {
    private RecipeTransfer() {}

    static boolean accepts(MachineMenu menu, String machine, RecipePages.Page page) {
        if (!menu.layout().path().equals(machine)
                || menu.value(MachineMenu.Field.PRESET) != 0
                || menu.value(MachineMenu.Field.LOCKS) != 0
                || !menu.getCarried().isEmpty()
                || menu.layout().kitchen() && menu.value(MachineMenu.Field.ATTACHED) == 0)
            return false;
        if (page == null) return menu.layout().kitchen();
        if (!page.hasItemsToTransfer() || !page.machine().equals(machine)) return false;
        int mode = menu.value(MachineMenu.Field.MODE);
        if (machine.equals("food_processor") && !page.key().startsWith("addon/"))
            return mode == (page.key().startsWith("mill/") ? 1 : 0);
        if (machine.equals("organic_chamber") || machine.equals("soil_enricher")) {
            boolean boosted = page.drains().size() > (machine.equals("organic_chamber") ? 1 : 0);
            return mode == 0 || boosted == (mode == 2);
        }
        return true;
    }

    static List<Slot> inputs(MachineMenu menu, boolean jei) {
        return switch (menu.layout().path()) {
            case "electric_pot" -> menu.slots.subList(0, 6);
            case "electric_board" ->
                    jei ? List.of(menu.getSlot(1), menu.getSlot(0)) : List.of(menu.getSlot(0));
            case "organic_chamber", "soil_enricher", "iron_barrel", "barrel" ->
                    menu.slots.subList(0, 2);
            case "can_shaper", "juicer", "food_processor", "porridge_cooker", "electric_skillet" ->
                    List.of(menu.getSlot(0));
            default -> List.of();
        };
    }

    static List<Slot> inventory(MachineMenu menu) {
        int start = menu.layout().size();
        return menu.slots.subList(start, start + 36);
    }
}
