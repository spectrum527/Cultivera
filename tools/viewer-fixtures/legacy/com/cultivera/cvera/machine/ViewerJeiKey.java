package com.cultivera.cvera.machine;

import net.minecraft.resources.ResourceLocation;

abstract class ViewerJeiKey implements mezz.jei.api.IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.tryParse("cvera:test_view");
    }

}
