package com.cultivera.cvera.machine;

import mezz.jei.api.*;
import mezz.jei.api.runtime.IJeiRuntime;
import com.cultivera.cvera.GameBindings;

/** Test observer for JEI’s live recipe manager. */
@JeiPlugin
public final class ViewerJeiTest extends ViewerJeiKey {
    static volatile IJeiRuntime runtime;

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
        var type = manager.getRecipeType(GameBindings.parse("cvera:" + path)).orElse(null);
        if (type == null) return -1;
        var actual = (int) manager.createRecipeLookup(type).get().count();
        if (show) runtime.getRecipesGui().showTypes(java.util.List.of(type));
        return actual;
    }
}
