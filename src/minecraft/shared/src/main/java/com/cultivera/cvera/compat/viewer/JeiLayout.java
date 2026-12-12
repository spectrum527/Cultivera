package com.cultivera.cvera.compat.viewer;

import com.cultivera.cvera.compat.viewer.RecipePages.Page;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.network.chat.Component;

interface JeiLayout extends mezz.jei.api.recipe.category.IRecipeCategory<Page> {
    String path();

    IGuiHelper gui();

    @Override
    default Component getTitle() {
        return WorkshopPlatform.itemStack("cvera:" + path(), 1).getHoverName();
    }

    @Override
    default IDrawable getIcon() {
        return gui().createDrawableItemStack(WorkshopPlatform.itemStack("cvera:" + path(), 1));
    }

    @Override
    default int getWidth() {
        return 166;
    }

    @Override
    default int getHeight() {
        return 54;
    }

    @Override
    default void setRecipe(IRecipeLayoutBuilder layout, Page page, IFocusGroup focuses) {
        for (boolean output : List.of(false, true)) {
            var parts = output ? page.outputs() : page.inputs();
            var fluids = output ? page.fills() : page.drains();
            int x = output ? 115 : 3;
            int i = 0;
            for (var part : parts) {
                var role = output ? RecipeIngredientRole.OUTPUT : RecipeIngredientRole.INPUT;
                var slot =
                        layout.addSlot(role, x + i * 19, 5)
                                .setBackground(gui().getSlotDrawable(), -1, -1)
                                .addItemStacks(part.stacks());
                if (part.retained())
                    slot.addRichTooltipCallback(
                            (v, t) -> t.add(Component.translatable("viewer.cvera.retained")));
                i++;
            }
            for (var fluid : fluids) {
                var stack = WorkshopPlatform.fluid(fluid.fluid(), fluid.amountMb());
                var slot =
                        layout.addSlot(
                                        output
                                                ? RecipeIngredientRole.OUTPUT
                                                : RecipeIngredientRole.INPUT,
                                        x + i * 19,
                                        5)
                                .setBackground(gui().getSlotDrawable(), -1, -1)
                                .setFluidRenderer(fluid.amountMb(), false, 16, 16);
                JeiPlatform.fluid(slot, stack.getFluid(), fluid.amountMb());
                if (!output)
                    slot.addRichTooltipCallback(
                            (v, t) -> t.add(Component.translatable("viewer.cvera.manual_fluid")));
                i++;
            }
        }
    }
}
