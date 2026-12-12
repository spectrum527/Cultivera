package com.cultivera.cvera.qa;

import com.cultivera.cvera.assembly.SafeAssembly;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

final class Harness {
    private Harness() {}

    static Block block(String id) {
        return net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(
                ResourceLocation.tryParse(id));
    }

    static boolean assembles(ServerLevel world, String name, List<ItemStack> items) {
        var base =
                world.getRecipeManager()
                        .byKey(ResourceLocation.tryParse("cvera:" + name))
                        .orElseThrow();
        if (!(base instanceof SafeAssembly r))
            throw new IllegalStateException("Incorrect recipe type");
        if (items.isEmpty()) {
            items =
                    r.getIngredients().stream()
                            .map(
                                    ingredient -> {
                                        if (ingredient.isEmpty()) return ItemStack.EMPTY;
                                        var options = ingredient.getItems();
                                        if (options.length == 0)
                                            throw new IllegalStateException(
                                                    "Empty ingredient in " + name);
                                        return options[0].copy();
                                    })
                            .toList();
        }
        var input = new TransientCraftingContainer(WorkshopProbe.player(world).inventoryMenu, 3, 3);
        for (int i = 0; i < 9; i++) input.setItem(i, items.get(i));
        return r.matches(input, world) && !r.assemble(input, world.registryAccess()).isEmpty();
    }

    private static IFluidHandlerItem tank(ItemStack stack) {
        return net.minecraftforge.fluids.FluidUtil.getFluidHandler(stack)
                .orElseThrow(IllegalStateException::new);
    }

    private static final String APPLE = "cvera:juice/minecraft/apple";

    static int amount(ItemStack stack) {
        return tank(stack).getFluidInTank(0).getAmount();
    }

    static void topUp(ItemStack stack) {
        tank(stack).fill(WorkshopPlatform.fluid(APPLE, 1), FluidAction.EXECUTE);
    }

    static void checkFlask(ItemStack stack) {
        var t = tank(stack);
        if (t.getTankCapacity(0) != 8000
                || t.fill(WorkshopPlatform.fluid(APPLE, 1562), FluidAction.SIMULATE) != 1562
                || amount(stack) != 0) throw new IllegalStateException("Flask simulation");
        t.fill(WorkshopPlatform.fluid(APPLE, 1562), FluidAction.EXECUTE);
        if (t.fill(WorkshopPlatform.fluid("cvera:ethanol", 1), FluidAction.EXECUTE) != 0
                || t.fill(WorkshopPlatform.fluid("cvera:juice/cvera/grape", 1), FluidAction.EXECUTE)
                        != 0
                || t.drain(1, FluidAction.SIMULATE).getAmount() != 1
                || amount(stack) != 1562) throw new IllegalStateException("Flask mixed liquids");
    }
}
