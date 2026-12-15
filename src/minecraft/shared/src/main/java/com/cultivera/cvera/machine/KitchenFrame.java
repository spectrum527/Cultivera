package com.cultivera.cvera.machine;

import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** A client-side snapshot. No inventory, optional recipe classes or level references escape. */
record KitchenFrame(String path, int turns, double ticks) {
    static boolean active(MachineNode node) {
        var state = node.getBlockState();
        return node.layout.kitchen()
                && state.hasProperty(MachineBlock.ACTIVE)
                && state.getValue(MachineBlock.ACTIVE);
    }

    static KitchenFrame capture(MachineNode node, float partial) {
        var level = node.getLevel();
        if (!active(node) || level == null) return null;
        int turns =
                switch (node.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)) {
                    case EAST -> 1;
                    case SOUTH -> 2;
                    case WEST -> 3;
                    default -> 0;
                };
        // Bound the clock to whole cycles, offset neighbouring appliances and follow pause.
        long offset = Math.floorMod(node.getBlockPos().hashCode(), 288);
        double time = level.getGameTime() % 288 + offset + (double) partial;
        return new KitchenFrame(node.layout.path(), turns, time);
    }

    void draw(KitchenMotion.Vertex output) {
        KitchenMotion.draw(path, turns, ticks, output);
    }
}
