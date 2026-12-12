package com.cultivera.cvera.agriculture;

import com.cultivera.cvera.Content;
import com.cultivera.cvera.GameBindings;
import com.cultivera.cvera.catalog.Catalogs;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Schedules field and wild variants. A sorghum grain is itself the planting item. */
public final class Fields {
    private Fields() {}

    /** Only the five independent field species contribute registered crop blocks. */
    public static void install(
            BiConsumer<String, Supplier<Item>> items,
            BiFunction<String, Supplier<Block>, Supplier<? extends Block>> blocks) {
        for (var species : List.of("grape", "hops", "flax", "sorghum", "corn")) {
            String path = species + "_crop";
            var profile = Catalogs.plan().crops().get("cvera:" + path);
            String seed = profile.seed().substring(6);
            var crop = blocks.apply(path, () -> new FieldCrop(species, seed));
            blocks.apply(
                    "wild_" + species,
                    () ->
                            new WildPlant(
                                    GameBindings.block(
                                            "wild_" + species, CropBody.properties(false))));
            items.accept(seed, () -> GameBindings.seed(seed, crop.get()));
            if (!species.equals(seed))
                items.accept(
                        species,
                        () ->
                                species.equals("grape") || species.equals("corn")
                                        ? Content.edible(species, 2, 1.2f)
                                        : new Item(GameBindings.item(species)));
        }
    }
}
