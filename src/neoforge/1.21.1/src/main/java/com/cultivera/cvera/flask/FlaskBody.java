package com.cultivera.cvera.flask;

import com.cultivera.cvera.catalog.Catalogs;
import com.machinera.mhera.industrial.WorkshopPlatform;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

abstract class FlaskBody extends Item {
    FlaskBody(Properties props) {
        super(props);
    }

    static CompoundTag read(ItemStack stack) {
        var root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return root == null ? new CompoundTag() : root.getCompound("cvera_meal").copy();
    }

    static void write(ItemStack stack, CompoundTag tag) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.put("cvera_meal", tag));
    }

    /** Registers only this item. Vanilla bottle capabilities remain untouched. */
    public static void install(IEventBus bus) {
        bus.addListener(
                RegisterCapabilitiesEvent.class,
                e ->
                        e.registerItem(
                                Capabilities.FluidHandler.ITEM,
                                (stack, context) -> new Tank(stack),
                                com.cultivera.cvera.Content.item("meal_flask")));
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            java.util.List<Component> lines,
            TooltipFlag flag) {
        var tag = read(stack);
        String key = tag.getString("fluid");
        var p = Catalogs.active().liquids().get(key);
        lines.add(
                Component.translatable(
                        "tooltip.cvera.volume", tag.getInt("amount"), MealDose.CAPACITY));
        if (p != null) {
            lines.add(WorkshopPlatform.itemStack(p.filled(), 1).getHoverName());
            com.cultivera.cvera.food.Meals.describe(p.effect(), lines);
        } else if (!key.isEmpty())
            lines.add(Component.translatable("tooltip.cvera.unavailable", key));
        if (Catalogs.modules().enabled("curios")) {
            lines.add(Component.translatable("message.cvera.auto." + !tag.getBoolean("disabled")));
            lines.add(
                    Component.translatable("tooltip.cvera.flask_toggle")
                            .withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }

    private record Tank(ItemStack stack) implements IFluidHandlerItem {
        @Override
        public ItemStack getContainer() {
            return stack;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public int getTankCapacity(int tank) {
            return tank == 0 ? MealDose.CAPACITY : 0;
        }

        private static String key(FluidStack liquid) {
            if (liquid.isEmpty() || !liquid.getComponentsPatch().isEmpty()) return "";
            return String.valueOf(
                    net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(
                            liquid.getFluid()));
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            var tag = read(stack);
            String fluid = tag.getString("fluid");
            int amount = tag.getInt("amount");
            return tank != 0
                            || amount <= 0
                            || amount > MealDose.CAPACITY
                            || !Catalogs.active().liquids().containsKey(fluid)
                    ? FluidStack.EMPTY
                    : WorkshopPlatform.fluid(fluid, amount);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack resource) {
            String id = key(resource);
            var tag = read(stack);
            String stored = tag.getString("fluid");
            return tank == 0
                    && stack.getCount() == 1
                    && Catalogs.active().liquids().containsKey(id)
                    && (stored.isEmpty()
                            ? tag.getInt("amount") == 0
                            : stored.equals(id) && tag.getInt("amount") > 0);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!isFluidValid(0, resource)) return 0;
            int before = read(stack).getInt("amount");
            int amount = Math.min(MealDose.CAPACITY - before, resource.getAmount());
            if (amount <= 0) return 0;
            if (action.execute()) MealFlask.setContents(stack, key(resource), before + amount);
            return amount;
        }

        @Override
        public FluidStack drain(FluidStack request, FluidAction action) {
            return isFluidValid(0, request) ? drain(request.getAmount(), action) : FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int max, FluidAction action) {
            var available = getFluidInTank(0);
            if (max <= 0 || stack.getCount() != 1 || available.isEmpty()) return FluidStack.EMPTY;
            int amount = Math.min(max, available.getAmount());
            String id = key(available);
            if (action.execute()) MealFlask.setContents(stack, id, available.getAmount() - amount);
            return WorkshopPlatform.fluid(id, amount);
        }
    }
}
