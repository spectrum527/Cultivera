package com.cultivera.cvera.compat.curios;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;

final class HeadExpansion {
    private HeadExpansion() {}

    static AttributeModifier modifier() {
        return new AttributeModifier(
                net.minecraft.resources.ResourceLocation.parse("cvera:qa"),
                1,
                AttributeModifier.Operation.ADD_VALUE);
    }
}
