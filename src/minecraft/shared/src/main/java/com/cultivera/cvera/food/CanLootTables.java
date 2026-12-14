package com.cultivera.cvera.food;

import com.cultivera.cvera.catalog.Catalogs;
import java.util.function.Function;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

/** Appends native canned-food loot pools onto matching vanilla chest tables during table load. */
public final class CanLootTables {
    private CanLootTables() {}

    /**
     * Adds active canned-food pools when {@code lootTableId} matches a supported chest table.
     *
     * <p>Resolves {@link Item} directly from the registry without constructing {@code ItemStack}
     * instances so loot table loading stays safe before item data components bind on 26.x.
     */
    public static void append(String lootTableId, LootTable table, Function<String, Item> items) {
        var active = Catalogs.server().cans().keySet();
        if (active.isEmpty()) return;
        for (var spec : CanLoot.poolsFor(lootTableId, active)) {
            if (table.getPool(spec.name()) != null) continue;
            var rolls =
                    spec.minRolls() == spec.maxRolls()
                            ? ConstantValue.exactly(spec.minRolls())
                            : UniformGenerator.between(spec.minRolls(), spec.maxRolls());
            var pool = LootPool.lootPool().name(spec.name()).setRolls(rolls);
            if (spec.chance() < 1.0f) {
                pool.when(LootItemRandomChanceCondition.randomChance(spec.chance()));
            }
            boolean added = false;
            for (var entry : spec.entries()) {
                var resolved = items.apply(entry.itemId());
                if (resolved == null || resolved == Items.AIR) continue;
                var item = LootItem.lootTableItem(resolved).setWeight(entry.weight());
                if (entry.minCount() != 1 || entry.maxCount() != 1) {
                    var count =
                            entry.minCount() == entry.maxCount()
                                    ? ConstantValue.exactly(entry.minCount())
                                    : UniformGenerator.between(entry.minCount(), entry.maxCount());
                    item.apply(SetItemCountFunction.setCount(count));
                }
                pool.add(item);
                added = true;
            }
            if (added) table.addPool(pool.build());
        }
    }
}
