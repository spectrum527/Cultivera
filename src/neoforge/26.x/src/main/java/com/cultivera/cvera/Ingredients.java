package com.cultivera.cvera;

import com.cultivera.cvera.catalog.FluidVisuals;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Food, mash and wine stay in tanks. Machinera owns the ethanol family. */
final class Ingredients {
    private static final DeferredRegister<FluidType> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, "cvera");
    private static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(net.minecraft.core.registries.Registries.FLUID, "cvera");
    private static final List<Family> FAMILIES = new ArrayList<>();

    static net.minecraft.world.food.FoodProperties food(int hunger, float sat) {
        return new net.minecraft.world.food.FoodProperties.Builder()
                .nutrition(hunger)
                .saturationModifier(sat / (2 * hunger))
                .build();
    }

    private Ingredients() {}

    static void register(IEventBus bus, boolean client) {
        Content.liquids().forEach(path -> FAMILIES.add(new Family(path)));
        TYPES.register(bus);
        FLUIDS.register(bus);
        if (client) Client.install(bus);
    }

    static final class Family {
        final String path;
        final Supplier<? extends FluidType> type;
        final Supplier<? extends BaseFlowingFluid.Source> source;
        final Supplier<? extends BaseFlowingFluid.Flowing> flow;

        Family(String path) {
            this.path = path;
            type = TYPES.register(path, () -> new FluidType(typeProperties(path)) {});
            source = FLUIDS.register(path, () -> new BaseFlowingFluid.Source(properties()));
            flow =
                    FLUIDS.register(
                            "flowing_" + path, () -> new BaseFlowingFluid.Flowing(properties()));
        }

        private static FluidType.Properties typeProperties(String path) {
            boolean thick = path.startsWith("sauce/") || path.startsWith("porridge/");
            boolean mash = path.startsWith("mash/");
            return FluidType.Properties.create()
                    .descriptionId("fluid.cvera." + path.replace('/', '.'))
                    .density(thick ? 1250 : mash ? 1150 : 1020)
                    .viscosity(thick ? 3500 : mash ? 2200 : 1100);
        }

        private BaseFlowingFluid.Properties properties() {
            return new BaseFlowingFluid.Properties(type, source, flow);
        }
    }

    private static final class Client {
        static void install(IEventBus bus) {
            bus.addListener(
                    net.neoforged.neoforge.client.event.RegisterFluidModelsEvent.class,
                    event -> {
                        for (var f : FAMILIES) {
                            var visual = FluidVisuals.of(f.path);
                            var still =
                                    new net.minecraft.client.resources.model.sprite.Material(
                                            Identifier.parse("cvera:" + visual.still()));
                            var flow =
                                    new net.minecraft.client.resources.model.sprite.Material(
                                            Identifier.parse("cvera:" + visual.flow()));
                            int tint = visual.tint();
                            var model =
                                    new net.minecraft.client.renderer.block.FluidModel.Unbaked(
                                            still,
                                            flow,
                                            null,
                                            (net.neoforged.neoforge.client.fluid.FluidTintSource)
                                                    state -> tint);
                            event.register(model, f.source, f.flow);
                        }
                    });
        }
    }
}
