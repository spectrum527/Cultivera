package com.cultivera.cvera.compat.wikiera;

import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.catalog.Profiles.Fluid;
import com.cultivera.cvera.compat.viewer.RecipePages;
import com.cultivera.cvera.compat.viewer.RecipePages.Page;
import com.cultivera.cvera.compat.viewer.RecipePages.Part;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.wikiera.core.api.EraRecipeProvider;
import com.wikiera.core.model.WikiBlock;
import com.wikiera.core.model.WikiItemStack;
import com.wikiera.core.model.WikiMachineRecipe;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Wikiera SPI. A new lookup always sees the current catalog, including removed optional content.
 */
public final class CultiveraRecipeProvider implements EraRecipeProvider {
    @Override
    public String id() {
        return "cvera:machines";
    }

    @Override
    public List<WikiMachineRecipe> getRecipesForOutput(String id) {
        return query(id, false);
    }

    @Override
    public List<WikiMachineRecipe> getRecipesForInput(String id) {
        return query(id, true);
    }

    private static List<WikiMachineRecipe> query(String id, boolean input) {
        if (id == null || id.isBlank()) return List.of();
        var bottle = Catalogs.active().containers().get(id);
        String fluid = bottle == null ? id : bottle.fluid();
        return RecipePages.active().stream()
                .filter(
                        page -> {
                            var stacks = input ? page.inputs() : page.outputs();
                            var fluids = input ? page.drains() : page.fills();
                            return stacks.stream().anyMatch(part -> part.ids().contains(id))
                                    || fluids.stream()
                                            .anyMatch(
                                                    f ->
                                                            f.fluid().equals(fluid)
                                                                    && (!page.machine()
                                                                                    .startsWith(
                                                                                            "mhera:")
                                                                            || bottle == null));
                        })
                .map(page -> convert(page, id))
                .toList();
    }

    private static WikiMachineRecipe convert(Page page, String focus) {
        String machine = page.machine().contains(":") ? page.machine() : "cvera:" + page.machine();
        return new WikiMachineRecipe(
                machine,
                WorkshopPlatform.itemStack(machine, 1).getHoverName().getString(),
                page.inputs().stream().map(p -> stack(p, focus)).toList(),
                page.outputs().stream().map(p -> stack(p, focus)).toList(),
                page.power(),
                page.ticks(),
                fluids(page.drains()),
                fluids(page.fills()),
                WikiBlock.ProgressStyle.ARROW,
                "FE");
    }

    private static WikiItemStack stack(Part part, String focus) {
        String id = part.ids().contains(focus) ? focus : part.ids().get(0);
        return part.retained()
                ? new WikiItemStack(
                        id,
                        part.count(),
                        "↻ " + WorkshopPlatform.itemStack(id, 1).getHoverName().getString(),
                        "")
                : WikiItemStack.of(id, part.count());
    }

    private static String fluids(List<Fluid> fluids) {
        return fluids.stream()
                .map(
                        f ->
                                f.amountMb()
                                        + " mB "
                                        + WorkshopPlatform.previewFluid(
                                                        WorkshopPlatform.previewFluidId(f.fluid()))
                                                .getString())
                .collect(Collectors.joining(" + "));
    }
}
