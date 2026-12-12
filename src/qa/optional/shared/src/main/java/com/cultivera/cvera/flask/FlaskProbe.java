package com.cultivera.cvera.flask;

import com.cultivera.cvera.Content;
import net.minecraft.world.item.ItemStack;

/** Test-only preparation of exact doses, through each target's native stack storage. */
public final class FlaskProbe {
    private FlaskProbe() {}

    /** Creates a flask with enough apple juice for the requested boundary case. */
    public static ItemStack apple(int amount) {
        return filled("cvera:juice/minecraft/apple", amount);
    }

    /** Creates a test flask containing an optional source fluid. */
    public static ItemStack filled(String fluid, int amount) {
        var stack = new ItemStack(Content.item("meal_flask"));
        MealFlask.setContents(stack, fluid, amount);
        return stack;
    }

    /** Returns the amount persisted on this version's real stack. */
    public static int amount(ItemStack stack) {
        return com.cultivera.cvera.SaveTags.getInt(MealFlask.read(stack), "amount");
    }

    /** Reads only the persisted source ID, even with its module removed. */
    public static String fluid(ItemStack stack) {
        return com.cultivera.cvera.SaveTags.getString(MealFlask.read(stack), "fluid");
    }
}
