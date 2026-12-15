package com.cultivera.cvera.qa;

import com.cultivera.cvera.api.ContainerAdapter.Transfer;
import com.cultivera.cvera.api.CultiveraExtensionProvider;
import com.cultivera.cvera.api.RegistrationContext;
import com.cultivera.cvera.integration.machinera.ContainerTransfers;
import com.cultivera.cvera.kitchen.ItemStackKitchenAdapter;
import com.cultivera.cvera.machine.MachineInput;
import com.cultivera.cvera.machine.MachinePreset;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Test-only stateful adapter, deliberately separate from the fixed glass-bottle table. */
public final class WorkshopExtension
        implements CultiveraExtensionProvider, ContainerTransfers.ItemAdapter {
    @Override
    public String ownerId() {
        return "cvera_qa:containers";
    }

    @Override
    public void register(RegistrationContext context) {
        // Only the kitchen/network fixtures install these synthetic container recipes.
        if (!context.environment().enabled("farmersdelight")) return;
        context.container("minecraft:sponge", this);
        context.container("minecraft:wet_sponge", this);
        context.container("minecraft:purple_dye", this);
        context.kitchen("cvera_qa:vegetable_pair", new VegetablePair());
    }

    /** Overlapping ingredients and two portions exercise the public kitchen contract. */
    private static final class VegetablePair implements ItemStackKitchenAdapter {
        @Override
        public String machine() {
            return "electric_pot";
        }

        @Override
        public int ticks() {
            return 4;
        }

        @Override
        public boolean accepts(int slot, ItemStack item) {
            return slot == 7
                    ? item.is(Items.BOWL)
                    : slot == 0 && (item.is(Items.CARROT) || item.is(Items.BEETROOT))
                            || slot == 1 && item.is(Items.BEETROOT);
        }

        @Override
        public MachinePreset preset() {
            return new MachinePreset(
                    List.of(
                            new MachinePreset.Part(new ItemStack(Items.CARROT), s -> accepts(0, s)),
                            new MachinePreset.Part(
                                    new ItemStack(Items.BEETROOT), s -> accepts(1, s))),
                    new ItemStack(Items.COOKIE, 2),
                    new ItemStack(Items.BOWL));
        }

        @Override
        public boolean matches(List<ItemStack> inputs) {
            return accepts(0, inputs.get(0))
                    && accepts(1, inputs.get(1))
                    && inputs.stream().skip(2).allMatch(ItemStack::isEmpty);
        }

        @Override
        public ItemStack dish(List<ItemStack> inputs) {
            return new ItemStack(Items.BOWL);
        }

        @Override
        public List<ItemStack> maximumOutputs(List<ItemStack> inputs) {
            return List.of(new ItemStack(Items.COOKIE, 2));
        }

        @Override
        public List<ItemStack> assemble(
                List<ItemStack> inputs, java.util.random.RandomGenerator random) {
            return maximumOutputs(inputs);
        }

        @Override
        public List<ItemStack> remainders(List<ItemStack> inputs) {
            return List.of(new ItemStack(Items.GLASS_BOTTLE));
        }
    }

    @Override
    public Optional<Transfer<ItemStack>> fill(ItemStack source, String fluid, int amount) {
        if (!source.is(Items.SPONGE) || !MachineInput.standard(source) || amount < 250)
            return Optional.empty();
        if (fluid.equals("minecraft:water"))
            return Optional.of(new Transfer<>(new ItemStack(Items.WET_SPONGE), fluid, 250));
        if (fluid.equals("cvera:juice/cvera/grape"))
            return Optional.of(
                    new Transfer<>(
                            com.machinera.mhera.industrial.WorkshopPlatform.itemStack(
                                    "minecraft:purple_dye", 1),
                            fluid,
                            250));
        return Optional.empty();
    }

    @Override
    public Optional<Transfer<ItemStack>> drain(ItemStack source, int free) {
        if (!MachineInput.standard(source) || free < 250) return Optional.empty();
        if (source.is(Items.WET_SPONGE))
            return Optional.of(new Transfer<>(new ItemStack(Items.SPONGE), "minecraft:water", 250));
        if (com.machinera.mhera.world.MachineAutomation.id(source).equals("minecraft:purple_dye"))
            return Optional.of(
                    new Transfer<>(new ItemStack(Items.SPONGE), "cvera:juice/cvera/grape", 250));
        return Optional.empty();
    }
}
