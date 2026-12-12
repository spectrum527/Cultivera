package com.cultivera.cvera.machine;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.runtime.EmiReloadManager;

final class ViewerEmiTest {
    static int count(String path, boolean show) {
        if (!EmiReloadManager.isLoaded()) return -1;
        var mgr = EmiApi.getRecipeManager();
        var category =
                mgr.getCategories().stream()
                        .filter(c -> c.getId().toString().equals("cvera:" + path))
                        .findFirst()
                        .orElse(null);
        if (category == null) return -1;
        int n = mgr.getRecipes(category).size();
        if (show) EmiApi.displayRecipeCategory(category);
        return n;
    }
}
