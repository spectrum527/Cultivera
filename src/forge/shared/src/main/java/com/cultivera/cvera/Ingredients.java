package com.cultivera.cvera;

import com.cultivera.cvera.catalog.FluidVisuals;
import com.machinera.mhera.forge.ForgeVersion;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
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
        if (FMLEnvironment.dist.isClient()) Client.install(bus);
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
                                    new FluidType(typeProperties(path)) {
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

        private static FluidType.Properties typeProperties(String path) {
            boolean thick = path.startsWith("sauce/") || path.startsWith("porridge/");
            boolean mash = path.startsWith("mash/");
            boolean spirit = path.equals("ethanol");
            var props =
                    FluidType.Properties.create()
                            .descriptionId("fluid.cvera." + path.replace('/', '.'))
                            .density(spirit ? 790 : thick ? 1250 : mash ? 1150 : 1020)
                            .viscosity(spirit ? 900 : thick ? 3500 : mash ? 2200 : 1100);
            if (spirit) {
                props.sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                        .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY);
            }
            return props;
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
        static void install(IEventBus bus) {
            bus.addListener(
                    (FMLClientSetupEvent event) ->
                            event.enqueueWork(
                                    () -> {
                                        ItemBlockRenderTypes.setRenderLayer(
                                                ETHANOL.source.get(), RenderType.translucent());
                                        ItemBlockRenderTypes.setRenderLayer(
                                                ETHANOL.flow.get(), RenderType.translucent());
                                    }));
        }

        static IClientFluidTypeExtensions sprite(String name) {
            var visual = FluidVisuals.of(name);
            var still = ResourceLocation.tryParse("cvera:" + visual.still());
            var flow = ResourceLocation.tryParse("cvera:" + visual.flow());
            int tint = visual.tint();
            return new IClientFluidTypeExtensions() {
                @Override
                public ResourceLocation getStillTexture() {
                    return still;
                }

                @Override
                public ResourceLocation getFlowingTexture() {
                    return flow;
                }

                @Override
                public int getTintColor() {
                    return tint;
                }
            };
        }
    }
}
