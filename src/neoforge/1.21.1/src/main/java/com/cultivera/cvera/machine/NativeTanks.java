package com.cultivera.cvera.machine;

import com.machinera.mhera.industrial.WorkshopPlatform;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Authoritative state lives on the server node, including for simulation and cached handlers. */
record NativeTanks(MachineNode node, Direction side, boolean manual, boolean emptyBucket)
        implements IFluidHandler {
    NativeTanks(MachineNode node, Direction side) {
        this(node, side, false, false);
    }

    NativeTanks(MachineNode node, Direction side, ItemStack held) {
        this(node, side, true, held.is(Items.BUCKET));
    }

    private static String key(FluidStack stack) {
        if (stack.isEmpty() || !stack.getComponentsPatch().isEmpty()) return "";
        var key = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        return key == null ? "" : key.toString();
    }

    private boolean visible(int tank) {
        return tank >= 0
                && tank < getTanks()
                && !node.isRemoved()
                && (manual || node.fluidPort(side, tank));
    }

    @Override
    public int getTanks() {
        return node.tanks.length;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return visible(tank)
                ? WorkshopPlatform.fluid(node.fluid(tank), node.amount(tank))
                : FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        return visible(tank) ? node.tanks[tank].capacity : 0;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return visible(tank) && node.acceptsFluid(tank, key(stack));
    }

    @Override
    public int fill(FluidStack stack, FluidAction action) {
        for (int i = 0; i < getTanks(); i++)
            if (isFluidValid(i, stack)) {
                int moved = node.fill(i, key(stack), stack.getAmount(), action.simulate());
                if (moved > 0) return moved;
            }
        return 0;
    }

    @Override
    public FluidStack drain(FluidStack wanted, FluidAction action) {
        var id = key(wanted);
        return id.isEmpty() ? FluidStack.EMPTY : extract(id, wanted.getAmount(), action);
    }

    @Override
    public FluidStack drain(int amount, FluidAction action) {
        return extract("", amount, action);
    }

    private FluidStack extract(String expected, int amount, FluidAction action) {
        for (int t = 0; t < getTanks(); t++) {
            if (!visible(t) || node.amount(t) == 0 || !node.canDrain(t, manual)) continue;
            var fluid = node.fluid(t);
            if (!expected.isEmpty() && !expected.equals(fluid)) continue;
            var result = WorkshopPlatform.fluid(fluid, Math.min(node.amount(t), amount));
            if (result.isEmpty()) continue;
            // FluidUtil probes only the first drainable fluid. Wine must not hide ethanol.
            if (emptyBucket && result.getFluid().getBucket() == Items.AIR) continue;
            node.drain(t, result.getAmount(), action.simulate());
            return result;
        }
        return FluidStack.EMPTY;
    }
}
