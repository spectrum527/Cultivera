package com.cultivera.cvera.cellar;

import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.catalog.Profiles;
import com.cultivera.cvera.machine.MachineInput;
import com.cultivera.cvera.machine.MachinePlan;
import com.cultivera.cvera.machine.MachineRecipe;
import com.cultivera.cvera.machine.MachineRecipes;
import com.machinera.mhera.world.MachineAutomation;
import net.minecraft.world.item.ItemStack;

/** A sealed batch has one liquid key per grade. Aging changes neither volume nor fuel value. */
public final class Cellar implements MachineRecipe {
    private final String path;

    private Cellar(String path) {
        this.path = path;
    }

    /** Installs all four cellar processes on their matching layouts. */
    public static void register() {
        for (String path : new String[] {"barrel", "iron_barrel", "distiller", "rectifier"})
            MachineRecipes.bind(path, new Cellar(path));
    }

    @Override
    public boolean accepts(String role, ItemStack stack) {
        if (!role.equals("ingredient") || !MachineInput.standard(stack)) return false;
        var catalog = Catalogs.active();
        return catalog.brews().values().stream()
                .anyMatch(
                        b ->
                                b.ingredients().stream()
                                        .anyMatch(
                                                ingredient ->
                                                        catalog.accepts(
                                                                b.id(),
                                                                ingredient,
                                                                MachineAutomation.id(stack))));
    }

    @Override
    public boolean accepts(MachineInput in, int slot, String role, ItemStack stack) {
        return role.equals("ingredient")
                && MachineInput.standard(stack)
                && inputLimit(in, slot, role, stack) > 0;
    }

    @Override
    public int inputLimit(MachineInput in, int slot, String role, ItemStack stack) {
        if (slot < 0 || slot > 1 || !role.equals("ingredient")) return 0;
        var catalog = Catalogs.active();
        String id = MachineAutomation.id(stack);
        String other = in.id(1 - slot);
        int max = 0;
        for (var brew : catalog.brews().values()) {
            if (!in.filter().isEmpty() && !in.filter().equals(brew.id())) continue;
            var ingredients = brew.ingredients();
            for (int i = 0; i < ingredients.size(); i++) {
                var part = ingredients.get(i);
                if (!catalog.accepts(brew.id(), part, id)) continue;
                if (!other.isEmpty()
                        && (ingredients.size() != 2
                                || !catalog.accepts(brew.id(), ingredients.get(1 - i), other)))
                    continue;
                max = Math.max(max, part.count() * in.batches());
            }
        }
        return max;
    }

    @Override
    public boolean acceptsFluid(String role, String id) {
        var catalog = Catalogs.active();
        return switch (path) {
            case "distiller" -> catalog.stills().containsKey(id);
            case "rectifier" -> catalog.wines().containsKey(id);
            default -> id.equals("minecraft:water");
        };
    }

    @Override
    public MachinePlan resolve(MachineInput in) {
        var catalog = Catalogs.active();
        String liquid = in.fluid(0);
        var spec = catalog.machines().get("cvera:" + path);
        if (path.equals("rectifier")) {
            var wine = catalog.wines().get(liquid);
            return wine == null
                    ? null
                    : MachinePlan.of(liquid, spec.ticks(), spec.euPerTick())
                            .drain(0, 250)
                            .fill(1, "cvera:ethanol", wine.ethanolMbPer250());
        }
        if (path.equals("distiller")) {
            var still = catalog.stills().get(liquid);
            return still == null
                    ? null
                    : MachinePlan.of(liquid, still.ticks(), still.euPerTick())
                            .drain(0, still.inputMb())
                            .fill(1, still.output(), still.outputMb());
        }
        if (!liquid.equals("minecraft:water") || in.amount(1) != 0) return null;
        for (var brew : catalog.brews().values()) {
            if (!in.filter().isEmpty() && !in.filter().equals(brew.id())) continue;
            for (int first = 0; first < 2; first++) {
                var plan = barrel(in, brew, first, spec.ticks());
                if (plan != null) return plan;
            }
        }
        return null;
    }

    private MachinePlan barrel(MachineInput in, Profiles.Brew brew, int first, int ticks) {
        var inputs = brew.ingredients();
        int n = in.batches();
        if (inputs.isEmpty()
                || inputs.size() > 2
                || n < 1
                || n > (path.equals("iron_barrel") ? 4 : 1)) return null;
        if (inputs.size() == 1 && !in.item(1 - first).isEmpty()) return null;
        if (in.amount(0) < n * brew.waterMb() || brew.outputMb() != 1000) return null;
        var plan = MachinePlan.of(brew.id(), ticks, 0).drain(0, brew.waterMb() * n);
        for (int i = 0; i < inputs.size(); i++) {
            int slot = i ^ first;
            var ingredient = inputs.get(i);
            int count = ingredient.count() * n;
            if (!in.standard(slot)
                    || in.item(slot).getCount() != count
                    || !Catalogs.active().accepts(brew.id(), ingredient, in.id(slot))) return null;
            plan.take(slot, count);
        }
        var grades = brew.grades();
        return plan.age(grades.get(0), grades.get(1), grades.get(2));
    }
}
