package com.cultivera.cvera.machine;

import com.mojang.logging.LogUtils;
import com.wikiera.core.api.EraRecipeProvider;
import java.util.ServiceLoader;

final class ViewerWikiTest {
    static void verify(int round) {
        var providers =
                ServiceLoader.load(EraRecipeProvider.class).stream()
                        .map(ServiceLoader.Provider::get)
                        .toList();
        var cvera =
                providers.stream()
                        .filter(p -> p.id().equals("cvera:machines"))
                        .findFirst()
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "Missing Cultivera Wikiera provider " + providers));
        var byOutput = cvera.getRecipesForOutput("cvera:empty_can");
        var byInput = cvera.getRecipesForInput("mhera:tin_casing");
        var grape =
                cvera.getRecipesForInput("cvera:grape").stream()
                        .filter(r -> r.machine().equals("cvera:organic_chamber"))
                        .count();
        if (byOutput.stream().noneMatch(r -> r.machine().equals("cvera:can_shaper"))
                || byInput.stream().noneMatch(r -> r.produces("cvera:empty_can"))
                || grape != (round == 1 ? 0 : 2))
            throw new IllegalStateException(
                    "Wikiera fixture mismatch " + grape + " " + byInput + " " + byOutput);
        LogUtils.getLogger()
                .info(
                        "CVERA WIKIERA OK round {} grape {} tin_casing -> empty_can and reverse",
                        round,
                        grape);
    }
}
