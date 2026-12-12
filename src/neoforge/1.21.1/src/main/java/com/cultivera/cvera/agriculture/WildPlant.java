package com.cultivera.cvera.agriculture;

import net.minecraft.world.level.block.BushBlock;

final class WildPlant extends BushBlock {
    WildPlant(Properties properties) {
        super(properties);
    }

    private static final com.mojang.serialization.MapCodec<WildPlant> CODEC =
            simpleCodec(WildPlant::new);

    @Override
    public com.mojang.serialization.MapCodec<WildPlant> codec() {
        return CODEC;
    }
}
