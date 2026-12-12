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
import net.neoforged.neoforge.transfer.ItemAccessResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;

abstract class FlaskBody extends Item {
    FlaskBody(Properties props) {
        super(props);
    }

    static CompoundTag read(ItemStack stack) {
        var root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return root == null ? new CompoundTag() : root.getCompoundOrEmpty("cvera_meal").copy();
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
                                Capabilities.Fluid.ITEM,
                                (stack, context) -> new Tank(context),
                                com.cultivera.cvera.Content.item("meal_flask")));
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            net.minecraft.world.item.component.TooltipDisplay display,
            java.util.function.Consumer<Component> sink,
            TooltipFlag flag) {
        var lines = new java.util.ArrayList<Component>();
        var tag = read(stack);
        String key = tag.getStringOr("fluid", "");
        var p = Catalogs.active().liquids().get(key);
        lines.add(
                Component.translatable(
                        "tooltip.cvera.volume", tag.getIntOr("amount", 0), MealDose.CAPACITY));
        if (p != null) {
            lines.add(WorkshopPlatform.itemStack(p.filled(), 1).getHoverName());
            com.cultivera.cvera.food.Meals.describe(p.effect(), lines);
        } else if (!key.isEmpty())
            lines.add(Component.translatable("tooltip.cvera.unavailable", key));
        if (Catalogs.modules().enabled("curios")) {
            lines.add(
                    Component.translatable(
                            "message.cvera.auto." + !tag.getBooleanOr("disabled", false)));
            lines.add(
                    Component.translatable("tooltip.cvera.flask_toggle")
                            .withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        lines.forEach(sink);
    }

    private static final class Tank extends ItemAccessResourceHandler<FluidResource> {
        Tank(ItemAccess access) {
            super(access, 1);
        }

        @Override
        protected int getCapacity(int slot, FluidResource resource) {
            return MealDose.CAPACITY;
        }

        @Override
        protected FluidResource getResourceFrom(ItemResource item, int slot) {
            var data = read(item.toStack());
            String id = data.getStringOr("fluid", "");
            return getAmountFrom(item, slot) > 0
                    ? FluidResource.of(WorkshopPlatform.fluid(id, 1))
                    : FluidResource.EMPTY;
        }

        @Override
        protected int getAmountFrom(ItemResource item, int slot) {
            var data = read(item.toStack());
            int amount = data.getIntOr("amount", 0);
            return amount > 0
                            && amount <= MealDose.CAPACITY
                            && Catalogs.active()
                                    .liquids()
                                    .containsKey(data.getStringOr("fluid", ""))
                    ? amount
                    : 0;
        }

        private static String key(FluidResource resource) {
            return net.minecraft.core.registries.BuiltInRegistries.FLUID
                    .getKey(resource.getFluid())
                    .toString();
        }

        @Override
        public boolean isValid(int slot, FluidResource value) {
            if (slot != 0
                    || value.isEmpty()
                    || !value.toStack(1).getComponentsPatch().isEmpty()
                    || !Catalogs.active().liquids().containsKey(key(value))) return false;
            var data = read(itemAccess.getResource().toStack());
            String stored = data.getStringOr("fluid", "");
            int amount = data.getIntOr("amount", 0);
            return stored.isEmpty()
                    ? amount == 0
                    : stored.equals(key(value)) && amount > 0 && amount <= MealDose.CAPACITY;
        }

        @Override
        protected ItemResource update(
                ItemResource item, int slot, FluidResource value, int amount) {
            var stack = item.toStack();
            MealFlask.setContents(stack, amount > 0 ? key(value) : "", amount);
            return ItemResource.of(stack);
        }
    }
}
