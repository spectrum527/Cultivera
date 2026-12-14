package com.cultivera.cvera.catalog;

import java.util.List;

/** Immutable server policy values. All keys are qualified IDs, all liquid quantities use mB. */
public final class Profiles {
    private Profiles() {}

    /** Exact template retained by the chamber. Energy is charged for each additional copy. */
    public record Sample(
            String input,
            int fePerTickPerCopy,
            int waterMb,
            int boosterMb,
            int ticks,
            int normal,
            int boosted) {}

    /** Nutrition of one item. An empty can or remainder key indicates no such product. */
    public record Food(
            String input,
            int hunger,
            int saturationTenths,
            String effect,
            String can,
            String remainder) {}

    /** Edible fluid. Amount is per batch, nutrition per 250 mB. Imported juice has no source. */
    public record Liquid(
            String fluid,
            String type,
            String source,
            int count,
            int waterMb,
            int amountMb,
            String filled,
            int hunger,
            int saturationTenths,
            String effect,
            String remainder) {}

    /** Exclusive, whole-unit fill and optional reverse drain mapping. */
    public record Container(
            String empty, String filled, String fluid, int amountMb, boolean reversible) {}

    /** Exactly one of id (status effect) or handler (approved game action) is populated. */
    public record Effect(
            String id,
            int amplifier,
            int ticks,
            int percent,
            String handler,
            int amount,
            String sharedCooldown,
            int cooldownTicks) {}

    /** Finished, drinkable grade. Mash is never independently drinkable. */
    public record Wine(
            String fluid,
            String recipe,
            int grade,
            String barrelProduct,
            String bottle,
            String buff,
            int duration,
            int ethanolMbPer250) {}

    /** Duration, power draw and spare buffer before upgrades. */
    public record Machine(
            String id,
            com.cultivera.cvera.api.MachineProcess.Supply supply,
            int fePerTick,
            int ticks,
            int reserve) {}

    /** Item quantity or single-source tag requirement. Outputs always use exact IDs. */
    public record Ingredient(String key, int count, boolean tag) {}

    /** Fluid quantity without component data. */
    public record Fluid(String fluid, int amountMb) {}

    /** Fermentable ingredients, water cost and the three ordered barrel products. */
    public record Brew(
            String id,
            List<Ingredient> ingredients,
            int waterMb,
            int outputMb,
            List<String> grades) {
        /** Retains no mutable ingredient or product lists. */
        public Brew {
            ingredients = List.copyOf(ingredients);
            grades = List.copyOf(grades);
        }
    }

    /** One grade-specific distillation transaction. */
    public record Still(
            String input, String output, int inputMb, int outputMb, int ticks, int fePerTick) {}

    /** Harvest profile interpreted by the declared crop adapter. */
    public record Crop(
            String seed,
            String block,
            String produce,
            String profile,
            int maxAge,
            int min,
            int max,
            int seedMin,
            int seedMax) {}

    /** Data-driven operation resolved against a machine's actual slot limits. */
    public record Process(
            String id,
            String machine,
            List<Ingredient> inputs,
            List<Fluid> fluids,
            List<Ingredient> outputs,
            List<Fluid> fluidOutputs,
            int ticks,
            int fePerTick) {
        /** Copies each list once when compiling the catalog. */
        public Process {
            inputs = List.copyOf(inputs);
            fluids = List.copyOf(fluids);
            outputs = List.copyOf(outputs);
            fluidOutputs = List.copyOf(fluidOutputs);
        }
    }
}
