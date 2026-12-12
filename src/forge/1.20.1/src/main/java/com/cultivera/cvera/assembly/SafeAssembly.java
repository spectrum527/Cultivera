package com.cultivera.cvera.assembly;

import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

/** A shaped recipe with default-state checks on the manual, automated and recipe book paths. */
public final class SafeAssembly extends ShapedRecipe {
    private static Supplier<? extends RecipeSerializer<?>> serializer;

    private SafeAssembly(ShapedRecipe base) {
        super(
                base.getId(),
                base.getGroup(),
                base.category(),
                base.getWidth(),
                base.getHeight(),
                base.getIngredients(),
                base.getResultItem(net.minecraft.core.RegistryAccess.EMPTY),
                base.showNotification());
    }

    /** Registers the serializer with the active loader. */
    public static void register(IEventBus bus) {
        DeferredRegister<RecipeSerializer<?>> serializers =
                DeferredRegister.create(
                        net.minecraftforge.registries.ForgeRegistries.RECIPE_SERIALIZERS, "cvera");
        serializer = serializers.register("assembly", Codec::new);
        serializers.register(bus);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return serializer.get();
    }

    private boolean clean(net.minecraft.world.inventory.CraftingContainer input) {
        for (int i = 0; i < input.getContainerSize(); i++)
            if (!AssemblyChecks.valid(input.getItem(i))) return false;
        return true;
    }

    @Override
    public boolean matches(net.minecraft.world.inventory.CraftingContainer input, Level level) {
        return super.matches(input, level) && clean(input);
    }

    @Override
    public ItemStack assemble(
            net.minecraft.world.inventory.CraftingContainer input,
            net.minecraft.core.RegistryAccess registry) {
        return clean(input) ? super.assemble(input, registry) : ItemStack.EMPTY;
    }

    private static final class Codec implements RecipeSerializer<SafeAssembly> {
        @Override
        public SafeAssembly fromJson(ResourceLocation id, com.google.gson.JsonObject data) {
            return new SafeAssembly(RecipeSerializer.SHAPED_RECIPE.fromJson(id, data));
        }

        @Override
        public SafeAssembly fromNetwork(
                ResourceLocation id, net.minecraft.network.FriendlyByteBuf buf) {
            return new SafeAssembly(RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf));
        }

        @Override
        public void toNetwork(net.minecraft.network.FriendlyByteBuf buf, SafeAssembly recipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe);
        }
    }
}
