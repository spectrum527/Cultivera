package com.cultivera.cvera.machine;

import net.minecraft.resources.Identifier;

abstract class ViewerJeiKey implements mezz.jei.api.IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return Identifier.tryParse("cvera:test_view");
    }

}
