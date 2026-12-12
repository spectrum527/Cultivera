package com.cultivera.cvera.compat.curios;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;

final class HeadExpansion {
    private HeadExpansion() {}

    static AttributeModifier modifier() {
        return new AttributeModifier(
                com.cultivera.cvera.GameBindings.parse("cvera:qa"),
                1,
                AttributeModifier.Operation.ADD_VALUE);
    }
}
