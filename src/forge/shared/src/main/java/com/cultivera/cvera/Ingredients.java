package com.cultivera.cvera;

import com.cultivera.cvera.catalog.FluidVisuals;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Food, mash and wine stay in tanks. Machinera owns the ethanol family. */
final class Ingredients {
    private static final DeferredRegister<FluidType> TYPES =
            DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, "cvera");
    private static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(ForgeRegistries.FLUIDS, "cvera");
    private static final List<Family> FAMILIES = new ArrayList<>();

    static net.minecraft.world.food.FoodProperties food(int hunger, float sat) {
        return new net.minecraft.world.food.FoodProperties.Builder()
                .nutrition(hunger)
                .saturationMod(sat / (2 * hunger))
                .build();
    }

    private Ingredients() {}

    static void register(IEventBus bus) {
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
            return FluidType.Properties.create()
                    .descriptionId("fluid.cvera." + path.replace('/', '.'))
                    .density(thick ? 1250 : mash ? 1150 : 1020)
                    .viscosity(thick ? 3500 : mash ? 2200 : 1100);
        }

        private ForgeFlowingFluid.Properties properties() {
            return new ForgeFlowingFluid.Properties(type, source, flow);
        }
    }

    private static final class Client {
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
