package com.cultivera.cvera.compat.curios;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;

final class HeadExpansion {
    private HeadExpansion() {}

    static AttributeModifier modifier() {
        return new AttributeModifier(
                java.util.UUID.randomUUID(), "cvera_test", 1, AttributeModifier.Operation.ADDITION);
    }
}
