package com.cultivera.cvera.agriculture;

import com.cultivera.cvera.api.*;
import com.cultivera.cvera.catalog.Profiles.*;
import java.util.*;
import java.util.random.RandomGenerator;

/** Pure harvest queries for automation. The world bridge encodes the upper segment as /top. */
public final class CropPolicies implements CultiveraExtensionProvider, CropAdapter {
    @Override
    public String ownerId() {
        return "cvera:fields";
    }

    @Override
    public void register(RegistrationContext context) {
        context.crop("cvera:annual", this);
    }

    @Override
    public Cell root(Cell c) {
        if (!c.block().endsWith("/top")) return c;
        return new Cell(
                c.x(), c.y() - 1, c.z(), c.block().substring(0, c.block().length() - 4), c.age());
    }

    @Override
    public boolean mature(Cell root, Crop crop) {
        return root.block().equals(crop.block()) && root.age() == crop.maxAge();
    }

    private boolean vine(Crop crop) {
        return crop.block().equals("cvera:grape_crop") || crop.block().equals("cvera:hops_crop");
    }

    @Override
    public List<Ingredient> preview(Cell root, Crop crop) {
        return drops(root, crop, crop.max(), crop.seedMax());
    }

    private List<Ingredient> drops(Cell root, Crop crop, int count, int seeds) {
        if (!mature(root, crop)) return List.of();
        var item = new Ingredient(crop.produce(), count, false);
        return vine(crop) || seeds == 0
                ? List.of(item)
                : List.of(item, new Ingredient(crop.seed(), seeds, false));
    }

    @Override
    public List<Ingredient> harvest(Cell root, Crop crop, RandomGenerator random) {
        if (!mature(root, crop)) return List.of();
        return drops(
                root,
                crop,
                random.nextInt(crop.min(), crop.max() + 1),
                random.nextInt(crop.seedMin(), crop.seedMax() + 1));
    }

    @Override
    public Cell replant(Cell root, Crop crop) {
        return mature(root, crop)
                ? new Cell(root.x(), root.y(), root.z(), crop.block(), vine(crop) ? 4 : 0)
                : root;
    }
}
