package com.cultivera.cvera.compat.viewer;

import com.cultivera.cvera.compat.viewer.RecipePages.Page;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

interface JeiDrawing extends JeiLayout {
    IGuiHelper gui();

    @Override
    default void draw(
            Page recipe,
            IRecipeSlotsView slots,
            GuiGraphicsExtractor canvas,
            double mouseX,
            double mouseY) {
        var font = Minecraft.getInstance().font;
        gui().getRecipeArrowFilled().draw(canvas, 83, 5);
        canvas.text(font, recipe.cost(), 3, 29, 0xff414141, false);
        canvas.text(font, recipe.details(), 3, 41, 0xff5b5b5b, false);
    }
}
