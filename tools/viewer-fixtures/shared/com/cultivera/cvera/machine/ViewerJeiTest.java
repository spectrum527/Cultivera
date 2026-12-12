package com.cultivera.cvera.machine;

import mezz.jei.api.*;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;

/** Test observer for JEI’s live recipe manager. */
@JeiPlugin
public final class ViewerJeiTest implements IModPlugin {
    static volatile IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.tryParse("cvera:test_view");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime rt) {
        runtime = rt;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }

    static int count(String path, boolean show) {
        if (runtime == null) return -1;
        var manager = runtime.getRecipeManager();
        var type = manager.getRecipeType(ResourceLocation.tryParse("cvera:" + path)).orElse(null);
        if (type == null) return -1;
        var actual = (int) manager.createRecipeLookup(type).get().count();
        if (show) runtime.getRecipesGui().showTypes(java.util.List.of(type));
        return actual;
    }
}
