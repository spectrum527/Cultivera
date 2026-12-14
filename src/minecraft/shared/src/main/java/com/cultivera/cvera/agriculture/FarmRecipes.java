package com.cultivera.cvera.agriculture;

import com.cultivera.cvera.GameBindings;
import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.machine.MachineInput;
import com.cultivera.cvera.machine.MachinePlan;
import com.cultivera.cvera.machine.MachineRecipe;
import com.cultivera.cvera.machine.MachineRecipes;
import com.machinera.mhera.world.MachineAutomation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Cultivation keeps a single default specimen. Enrichment consumes both solid ingredients. */
public final class FarmRecipes implements MachineRecipe {
    private final boolean chamber;
    private final String machine;

    private FarmRecipes(boolean chamber) {
        this.chamber = chamber;
        machine = chamber ? "cvera:organic_chamber" : "cvera:soil_enricher";
    }

    /** Binds both resolvers once. Reloads only change the immutable catalog they read. */
    public static void register() {
        MachineRecipes.bind("organic_chamber", new FarmRecipes(true));
        if (Catalogs.modules().enabled("farmersdelight"))
            MachineRecipes.bind("soil_enricher", new FarmRecipes(false));
    }

    @Override
    public boolean accepts(String role, ItemStack stack) {
        if (!MachineInput.standard(stack)) return false;
        return switch (role) {
            case "soil_kept", "dirt" -> stack.is(Items.DIRT);
            case "sample" -> Catalogs.active().samples().containsKey(MachineAutomation.id(stack));
            case "nutrient" ->
                    stack.is(ItemTags.create(GameBindings.parse("cvera:soil_nutrients")));
            default -> false;
        };
    }

    @Override
    public boolean acceptsFluid(String role, String fluid) {
        return switch (role) {
            case "water" -> chamber && fluid.equals("minecraft:water");
            case "booster" -> Catalogs.active().boosterMb(machine, fluid) > 0;
            default -> false;
        };
    }

    @Override
    public MachinePlan resolve(MachineInput in) {
        if (!accepts(chamber ? "sample" : "dirt", in.item(0))
                || !accepts(chamber ? "soil_kept" : "nutrient", in.item(1))) return null;
        var catalog = Catalogs.active();
        int tank = chamber ? 1 : 0;
        int dose = catalog.boosterMb(machine, in.fluid(tank));
        int use;
        MachinePlan plan;
        if (chamber) {
            if (in.item(0).getCount() != 1
                    || in.item(1).getCount() != 1
                    || !in.fluid(0).equals("minecraft:water")) return null;
            var sample = catalog.samples().get(in.id(0));
            if (dose == 100 && sample != null) dose = sample.boosterMb();
            var batch =
                    GrowingBatch.chamber(
                            sample, in.mode(), in.amount(0), in.amount(1), dose, in.locked());
            if (batch == null) return null;
            use = batch.booster();
            plan =
                    MachinePlan.of(
                                    "cvera:grow/"
                                            + in.id(0).replace(':', '/')
                                            + (use > 0 ? "/boost" : "/plain"),
                                    batch.duration(),
                                    batch.power())
                            .keep(0)
                            .keep(1)
                            .drain(0, batch.water())
                            .give("output", in.id(0), batch.copies());
        } else {
            use = GrowingBatch.choose(in.mode(), in.amount(tank), dose, in.locked());
            if (use < 0) return null;
            String suffix = use > 0 ? "/boost" : "/plain";
            var spec = catalog.machines().get(machine);
            plan =
                    MachinePlan.of(machine + suffix, spec.ticks(), spec.fePerTick())
                            .take(0, 1)
                            .take(1, 1)
                            .give("output", "farmersdelight:rich_soil", use > 0 ? 2 : 1);
        }
        if (use > 0) plan.drain(tank, use);
        return plan;
    }
}
