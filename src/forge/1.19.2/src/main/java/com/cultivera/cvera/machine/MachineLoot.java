package com.cultivera.cvera.machine;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** Preserve one sealed batch on a single dropped block, even for multi-drop loot tables. */
abstract class MachineLoot extends MachineBody {
    MachineLoot(Properties props) {
        super(props);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootContext.Builder context) {
        var drops = super.getDrops(state, context);
        if (context.getOptionalParameter(LootContextParams.BLOCK_ENTITY)
                instanceof MachineNode node) {
            for (var stack : drops)
                if (stack.is(asItem())) {
                    node.writeCarry(stack);
                    break;
                }
        }
        return drops;
    }
}
