package com.cultivera.cvera;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Only ethanol has a world block and bucket. Food, mash and wine stay in tanks. */
final class Ingredients {
    private static final DeferredRegister<FluidType> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, "cvera");
    private static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(net.minecraft.core.registries.Registries.FLUID, "cvera");
    private static final List<Family> FAMILIES = new ArrayList<>();
    private static final Family ETHANOL = new Family("ethanol");

    static net.minecraft.world.food.FoodProperties food(int hunger, float sat) {
        return new net.minecraft.world.food.FoodProperties.Builder()
                .nutrition(hunger)
                .saturationModifier(sat / (2 * hunger))
                .build();
    }

    private Ingredients() {}

    static LiquidBlock ethanolBlock() {
        return new LiquidBlock(
                ETHANOL.source.get(),
                GameBindings.block(
                        "ethanol",
                        BlockBehaviour.Properties.of()
                                .noCollission()
                                .liquid()
                                .replaceable()
                                .noLootTable()
                                .strength(100)));
    }

    static BucketItem ethanolBucket(Item.Properties properties) {
        return new BucketItem(ETHANOL.source.get(), properties);
    }

    static void register(IEventBus bus) {
        FAMILIES.add(ETHANOL);
        Content.liquids().forEach(path -> FAMILIES.add(new Family(path)));
        TYPES.register(bus);
        FLUIDS.register(bus);
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) Client.install(bus);
    }

    static final class Family {
        final String path;
        final Supplier<? extends FluidType> type;
        final Supplier<? extends BaseFlowingFluid.Source> source;
        final Supplier<? extends BaseFlowingFluid.Flowing> flow;

        Family(String path) {
            this.path = path;
            type =
                    TYPES.register(
                            path,
                            () ->
                                    new FluidType(
                                            FluidType.Properties.create()
                                                    .descriptionId(
                                                            "fluid.cvera." + path.replace('/', '.'))
                                                    .viscosity(
                                                            path.startsWith("sauce/")
                                                                    ? 3500
                                                                    : 1100)) {});
            source = FLUIDS.register(path, () -> new BaseFlowingFluid.Source(properties()));
            flow =
                    FLUIDS.register(
                            "flowing_" + path, () -> new BaseFlowingFluid.Flowing(properties()));
        }

        private BaseFlowingFluid.Properties properties() {
            var properties = new BaseFlowingFluid.Properties(type, source, flow);
            if (this == ETHANOL) {
                properties
                        .block(Content::ethanolBlock)
                        .bucket(() -> Content.item("ethanol_bucket"));
            }
            return properties;
        }
    }

    private static final class Client {
        static void install(IEventBus bus) {
            bus.addListener(
                    net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent
                            .class,
                    event ->
                            FAMILIES.forEach(
                                    f -> event.registerFluidType(sprite(f.path), f.type.get())));
        }

        static IClientFluidTypeExtensions sprite(String name) {
            return new IClientFluidTypeExtensions() {
                @Override
                public ResourceLocation getStillTexture() {
                    return ResourceLocation.tryParse("cvera:block/liquid/" + name);
                }

                @Override
                public ResourceLocation getFlowingTexture() {
                    return getStillTexture();
                }
            };
        }
    }
}
