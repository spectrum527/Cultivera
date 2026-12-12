package com.cultivera.cvera.assembly;

import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Supplier;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** A shaped recipe with default-state checks on the manual, automated and recipe book paths. */
public final class SafeAssembly extends ShapedRecipe {
    private static Supplier<RecipeSerializer<ShapedRecipe>> serializer;

    private final ItemStackTemplate output;

    private SafeAssembly(
            Recipe.CommonInfo common,
            CraftingRecipe.CraftingBookInfo book,
            ShapedRecipePattern pattern,
            ItemStackTemplate output) {
        super(common, book, pattern, output);
        this.output = output;
    }

    private static Recipe.CommonInfo common(ShapedRecipe recipe) {
        return new Recipe.CommonInfo(recipe.showNotification());
    }

    private static CraftingRecipe.CraftingBookInfo book(ShapedRecipe recipe) {
        return new CraftingRecipe.CraftingBookInfo(recipe.category(), recipe.group());
    }

    private static ItemStackTemplate output(ShapedRecipe recipe) {
        return ((SafeAssembly) recipe).output;
    }

    /** Retain templates during data loading, before item components are bound. */
    public static void register(IEventBus bus) {
        DeferredRegister<RecipeSerializer<?>> serializers =
                DeferredRegister.create(
                        net.minecraft.core.registries.Registries.RECIPE_SERIALIZER, "cvera");
        serializer =
                serializers.register(
                        "assembly",
                        () ->
                                new RecipeSerializer<ShapedRecipe>(
                                        RecordCodecBuilder.mapCodec(
                                                group ->
                                                        group.group(
                                                                        Recipe.CommonInfo.MAP_CODEC
                                                                                .forGetter(
                                                                                        SafeAssembly
                                                                                                ::common),
                                                                        CraftingRecipe
                                                                                .CraftingBookInfo
                                                                                .MAP_CODEC
                                                                                .forGetter(
                                                                                        SafeAssembly
                                                                                                ::book),
                                                                        ShapedRecipePattern
                                                                                .MAP_CODEC
                                                                                .forGetter(
                                                                                        r ->
                                                                                                r.pattern),
                                                                        ItemStackTemplate.CODEC
                                                                                .fieldOf("result")
                                                                                .forGetter(
                                                                                        SafeAssembly
                                                                                                ::output))
                                                                .apply(group, SafeAssembly::new)),
                                        StreamCodec.composite(
                                                Recipe.CommonInfo.STREAM_CODEC,
                                                SafeAssembly::common,
                                                CraftingRecipe.CraftingBookInfo.STREAM_CODEC,
                                                SafeAssembly::book,
                                                ShapedRecipePattern.STREAM_CODEC,
                                                r -> r.pattern,
                                                ItemStackTemplate.STREAM_CODEC,
                                                SafeAssembly::output,
                                                SafeAssembly::new)));
        serializers.register(bus);
    }

    @Override
    public RecipeSerializer<ShapedRecipe> getSerializer() {
        return serializer.get();
    }

    private boolean clean(CraftingInput input) {
        for (int i = 0; i < input.size(); i++)
            if (!AssemblyChecks.valid(input.getItem(i))) return false;
        return true;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return super.matches(input, level) && clean(input);
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return clean(input) ? super.assemble(input) : ItemStack.EMPTY;
    }
}
