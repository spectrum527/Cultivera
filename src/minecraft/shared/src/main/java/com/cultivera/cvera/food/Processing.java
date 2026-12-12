package com.cultivera.cvera.food;

import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.catalog.Profiles;
import com.cultivera.cvera.machine.MachineInput;
import com.cultivera.cvera.machine.MachinePlan;
import com.cultivera.cvera.machine.MachineRecipe;
import com.cultivera.cvera.machine.MachineRecipes;
import com.machinera.mhera.world.MachineAutomation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;

/** Shared admission and processing rules for the juicer, food processor, cooker and shaper. */
public final class Processing implements MachineRecipe {
    private final String type;
    private final String machine;

    private Processing(String path, String type) {
        this.machine = "cvera:" + path;
        this.type = type;
    }

    /** Installs once and resolves against the latest authoritative snapshot. */
    public static void register() {
        MachineRecipes.bind("juicer", new Processing("juicer", "juice"));
        MachineRecipes.bind("food_processor", new Processing("food_processor", "sauce"));
        MachineRecipes.bind("porridge_cooker", new Processing("porridge_cooker", "porridge"));
        MachineRecipes.bind("can_shaper", new Processing("can_shaper", "can"));
    }

    private Profiles.Liquid liquid(String source) {
        var catalog = Catalogs.active();
        var result = catalog.liquid(type, source);
        if (result == null && type.equals("porridge")) {
            var rice = catalog.liquids().get("cvera:porridge/rice");
            if (rice != null
                    && catalog.accepts(
                            rice.fluid(),
                            new Profiles.Ingredient(rice.source(), rice.count(), false),
                            source)) return rice;
        }
        return result;
    }

    private static String flour(ItemStack stack) {
        if (stack.is(ItemTags.create(ResourceLocation.tryParse("cvera:milling/wheat"))))
            return "cvera:wheat_flour";
        if (stack.is(ItemTags.create(ResourceLocation.tryParse("cvera:milling/sorghum"))))
            return "cvera:sorghum_flour";
        return "";
    }

    @Override
    public boolean accepts(String role, ItemStack stack) {
        if (!MachineInput.standard(stack)) return false;
        String id = MachineAutomation.id(stack);
        if (!Catalogs.active().processes(machine, id).isEmpty()) return true;
        if (type.equals("can"))
            return stack.is(ItemTags.create(ResourceLocation.tryParse("cvera:can_casings")));
        return type.equals("sauce") && !flour(stack).isEmpty() || liquid(id) != null;
    }

    @Override
    public boolean acceptsFluid(String role, String id) {
        if (!role.equals("water")) return false;
        if (id.equals("minecraft:water")) return true;
        return Catalogs.active().processes(machine, id).stream()
                .anyMatch(p -> p.fluids().stream().anyMatch(f -> f.fluid().equals(id)));
    }

    @Override
    public MachinePlan resolve(MachineInput in) {
        if (!in.standard(0)) return null;
        var catalog = Catalogs.active();
        var spec = catalog.machines().get(machine);
        String input = in.id(0);
        for (var p : catalog.processes(machine, input)) {
            if (!in.filter().isEmpty() && !in.filter().equals(p.id())) continue;
            if (p.inputs().size() != 1 || !catalog.accepts(p.id(), p.inputs().get(0), input))
                continue;
            if (p.outputs().size() > 1 || p.fluids().size() > 1 || p.fluidOutputs().size() > 1)
                continue;
            if (!p.fluids().isEmpty()
                    && (type.equals("sauce")
                            || type.equals("can")
                            || !in.fluid(0).equals(p.fluids().get(0).fluid()))) continue;
            if (!p.fluidOutputs().isEmpty() && type.equals("can")) continue;
            if (!p.outputs().isEmpty() && type.equals("porridge")) continue;
            var plan =
                    MachinePlan.of(p.id(), p.ticks(), p.euPerTick())
                            .take(0, p.inputs().get(0).count());
            if (!p.fluids().isEmpty()) plan.drain(0, p.fluids().get(0).amountMb());
            for (var item : p.outputs())
                plan.give(
                        type.equals("sauce")
                                ? "powder"
                                : type.equals("can") ? "output" : "remainder",
                        item.key(),
                        item.count());
            for (var fluid : p.fluidOutputs())
                plan.fill(type.equals("sauce") ? 0 : 1, fluid.fluid(), fluid.amountMb());
            return plan;
        }
        if (type.equals("can")) {
            if (!in.item(0).is(ItemTags.create(ResourceLocation.tryParse("cvera:can_casings"))))
                return null;
            return MachinePlan.of(machine, spec.ticks(), spec.euPerTick())
                    .take(0, 1)
                    .give("output", "cvera:empty_can", 1);
        }
        if (type.equals("sauce") && in.mode() == 1) {
            var powder = flour(in.item(0));
            return powder.isEmpty()
                    ? null
                    : MachinePlan.of(powder, spec.ticks(), spec.euPerTick())
                            .take(0, 1)
                            .give("powder", powder, 1);
        }
        var food = liquid(input);
        if (food == null
                || food.count() < 1
                || food.source().isEmpty()
                || food.waterMb() > 0 && !in.fluid(0).equals("minecraft:water")) return null;
        var plan =
                MachinePlan.of(food.fluid(), spec.ticks(), spec.euPerTick())
                        .take(0, food.count())
                        .fill(type.equals("sauce") ? 0 : 1, food.fluid(), food.amountMb());
        if (food.waterMb() > 0) plan.drain(0, food.waterMb());
        if (!food.remainder().isEmpty()) plan.give("remainder", food.remainder(), food.count());
        return plan;
    }
}
