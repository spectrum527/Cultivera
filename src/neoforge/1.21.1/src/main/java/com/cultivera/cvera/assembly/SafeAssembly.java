package com.cultivera.cvera.assembly;

import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** A shaped recipe with default-state checks on the manual, automated and recipe book paths. */
public final class SafeAssembly extends ShapedRecipe {
    private static Supplier<? extends RecipeSerializer<?>> serializer;
    private final ShapedRecipe original;

    private SafeAssembly(ShapedRecipe base) {
        super(
                base.getGroup(),
                base.category(),
                new ShapedRecipePattern(
                        base.getWidth(),
                        base.getHeight(),
                        base.getIngredients(),
                        java.util.Optional.empty()),
                base.getResultItem(null),
                base.showNotification());
        this.original = base;
    }

    /** Registers the serializer with the active loader. */
    public static void register(IEventBus bus) {
        DeferredRegister<RecipeSerializer<?>> serializers =
                DeferredRegister.create(
                        net.minecraft.core.registries.Registries.RECIPE_SERIALIZER, "cvera");
        serializer = serializers.register("assembly", Codec::new);
        serializers.register(bus);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return serializer.get();
    }

    private boolean clean(net.minecraft.world.item.crafting.CraftingInput input) {
        for (int i = 0; i < input.size(); i++)
            if (!AssemblyChecks.valid(input.getItem(i))) return false;
        return true;
    }

    @Override
    public boolean matches(net.minecraft.world.item.crafting.CraftingInput input, Level level) {
        return super.matches(input, level) && clean(input);
    }

    @Override
    public ItemStack assemble(
            net.minecraft.world.item.crafting.CraftingInput input,
            net.minecraft.core.HolderLookup.Provider registry) {
        return clean(input) ? super.assemble(input, registry) : ItemStack.EMPTY;
    }

    private static final class Codec implements RecipeSerializer<SafeAssembly> {
        @Override
        public com.mojang.serialization.MapCodec<SafeAssembly> codec() {
            return RecipeSerializer.SHAPED_RECIPE.codec().xmap(SafeAssembly::new, r -> r.original);
        }

        @Override
        public net.minecraft.network.codec.StreamCodec<
                        net.minecraft.network.RegistryFriendlyByteBuf, SafeAssembly>
                streamCodec() {
            return RecipeSerializer.SHAPED_RECIPE
                    .streamCodec()
                    .map(SafeAssembly::new, r -> r.original);
        }
    }
}
