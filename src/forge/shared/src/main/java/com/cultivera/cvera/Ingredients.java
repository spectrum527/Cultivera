package com.cultivera.cvera;

import com.machinera.mhera.forge.ForgeVersion;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Only ethanol has a world block and bucket. Food, mash and wine stay in tanks. */
final class Ingredients {
    private static final DeferredRegister<FluidType> TYPES =
            DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, "cvera");
    private static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(ForgeRegistries.FLUIDS, "cvera");
    private static final List<Family> FAMILIES = new ArrayList<>();
    private static final Family ETHANOL = new Family("ethanol");

    static net.minecraft.world.food.FoodProperties food(int hunger, float sat) {
        return new net.minecraft.world.food.FoodProperties.Builder()
                .nutrition(hunger)
                .saturationMod(sat / (2 * hunger))
                .build();
    }

    private Ingredients() {}

    static LiquidBlock ethanolBlock() {
        return new LiquidBlock(
                ETHANOL.source,
                GameBindings.block(
                        "ethanol",
                        ForgeVersion.liquidProperties()
                                .noCollission()
                                .noLootTable()
                                .strength(100)));
    }

    static BucketItem ethanolBucket(Item.Properties properties) {
        return new BucketItem(ETHANOL.source, properties);
    }

    static void register(IEventBus bus) {
        FAMILIES.add(ETHANOL);
        Content.liquids().forEach(path -> FAMILIES.add(new Family(path)));
        TYPES.register(bus);
        FLUIDS.register(bus);
    }

    static final class Family {
        final String path;
        final Supplier<? extends FluidType> type;
        final Supplier<? extends ForgeFlowingFluid.Source> source;
        final Supplier<? extends ForgeFlowingFluid.Flowing> flow;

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
                                                                    : 1100)) {
                                        @Override
                                        public void initializeClient(
                                                java.util.function.Consumer<
                                                                IClientFluidTypeExtensions>
                                                        sink) {
                                            sink.accept(Client.sprite(path));
                                        }
                                    });
            source = FLUIDS.register(path, () -> new ForgeFlowingFluid.Source(properties()));
            flow =
                    FLUIDS.register(
                            "flowing_" + path, () -> new ForgeFlowingFluid.Flowing(properties()));
        }

        private ForgeFlowingFluid.Properties properties() {
            var properties = new ForgeFlowingFluid.Properties(type, source, flow);
            if (this == ETHANOL) {
                properties
                        .block(Content::ethanolBlock)
                        .bucket(() -> Content.item("ethanol_bucket"));
            }
            return properties;
        }
    }

    private static final class Client {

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
