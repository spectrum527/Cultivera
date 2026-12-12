package com.cultivera.cvera.qa;

import com.cultivera.cvera.api.ContainerAdapter.Transfer;
import com.cultivera.cvera.api.CultiveraExtensionProvider;
import com.cultivera.cvera.api.RegistrationContext;
import com.cultivera.cvera.integration.machinera.ContainerTransfers;
import com.cultivera.cvera.machine.MachineInput;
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
        context.container("minecraft:sponge", this);
        context.container("minecraft:wet_sponge", this);
        context.container("minecraft:purple_dye", this);
    }

    @Override
    public Optional<Transfer<ItemStack>> fill(ItemStack source, String fluid, int amount) {
        if (!source.is(Items.SPONGE) || !MachineInput.standard(source) || amount < 250)
            return Optional.empty();
        if (fluid.equals("minecraft:water"))
            return Optional.of(new Transfer<>(new ItemStack(Items.WET_SPONGE), fluid, 250));
        if (fluid.equals("cvera:juice/cvera/grape"))
            return Optional.of(new Transfer<>(new ItemStack(Items.PURPLE_DYE), fluid, 250));
        return Optional.empty();
    }

    @Override
    public Optional<Transfer<ItemStack>> drain(ItemStack source, int free) {
        if (!MachineInput.standard(source) || free < 250) return Optional.empty();
        if (source.is(Items.WET_SPONGE))
            return Optional.of(new Transfer<>(new ItemStack(Items.SPONGE), "minecraft:water", 250));
        if (source.is(Items.PURPLE_DYE))
            return Optional.of(
                    new Transfer<>(new ItemStack(Items.SPONGE), "cvera:juice/cvera/grape", 250));
        return Optional.empty();
    }
}
