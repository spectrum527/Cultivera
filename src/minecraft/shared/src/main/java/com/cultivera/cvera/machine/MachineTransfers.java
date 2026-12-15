package com.cultivera.cvera.machine;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.content.ProcessingUpgrades;
import com.machinera.mhera.content.UpgradeIds;
import com.machinera.mhera.world.MachineAutomation;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Resolves allowed groups for each actual face before invoking Machinera's filtered primitives. */
record MachineTransfers(MachineNode node) implements MachineAutomation.FluidTransferTarget {
    static void apply(MachineNode node, ServerLevel level, List<ItemStack> installed) {
        for (var upgrade : installed) {
            String id = MachineAutomation.id(upgrade);
            boolean eject = id.equals(UpgradeIds.EJECTOR) || id.equals(UpgradeIds.ADVANCED_EJECTOR);
            if (!eject && !id.equals(UpgradeIds.PULLING) && !id.equals(UpgradeIds.ADVANCED_PULLING))
                continue;
            int max = ProcessingUpgrades.transferLimit(upgrade.getCount());
            for (var face : MachineAutomation.faces(upgrade)) {
                if (!MachineAccess.allowsUpgrade(node, face, eject, false)) continue;
                var target = node.getBlockPos().relative(face);
                var job = node.work();
                for (int pass = 0; pass < (eject ? 1 : 2); pass++) {
                    boolean moved = false;
                    for (int i = 0; i < job.layout.materials(); i++) {
                        if (!node.itemPort(face, i, !eject)) continue;
                        var stack = job.inventory.getItem(i);
                        if (eject) {
                            if (stack.isEmpty() || !MachineAutomation.matchesFilter(upgrade, stack))
                                continue;
                            var offer = stack.copy();
                            offer.setCount(Math.min(max, stack.getCount()));
                            int accepted =
                                    MachineAutomation.pushItem(
                                            level, target, face.getOpposite(), offer);
                            if (accepted <= 0) continue;
                            job.extract(i, accepted, false);
                        } else {
                            if (stack.isEmpty() != (pass == 0)) continue;
                            int space = job.layout.slots().get(i).limit();
                            if (!stack.isEmpty())
                                space = Math.min(space, stack.getMaxStackSize()) - stack.getCount();
                            if (space <= 0) continue;
                            int slot = i;
                            var from =
                                    MachineAutomation.pullItem(
                                            level,
                                            target,
                                            face.getOpposite(),
                                            Math.min(max, space),
                                            candidate ->
                                                    MachineAutomation.matchesFilter(
                                                                    upgrade, candidate)
                                                            && job.accepts(slot, candidate)
                                                            && (stack.isEmpty()
                                                                    || MachineHost.same(
                                                                            stack, candidate)));
                            if (from.isEmpty()) continue;
                            var rest = job.insert(slot, from, false);
                            if (!rest.isEmpty()
                                    && !job.preset
                                    && job.holdingSlot >= 0
                                    && !job.filter.isEmpty()
                                    && job.ingredients.contains(slot)) {
                                for (int other : job.ingredients)
                                    if (!rest.isEmpty()
                                            && other != slot
                                            && node.itemPort(face, other, true))
                                        rest = job.insert(other, rest, false);
                            }
                            if (!rest.isEmpty()) {
                                rest.shrink(
                                        MachineAutomation.pushItem(
                                                level, target, face.getOpposite(), rest));
                                if (!rest.isEmpty()) Block.popResource(level, target, rest);
                            }
                        }
                        moved = true;
                        break;
                    }
                    if (moved) break;
                }
            }
        }
        if (node.tanks.length > 0)
            MachineAutomation.transferFluids(
                    level, node.getBlockPos(), installed, new MachineTransfers(node));
    }

    @Override
    public int pushFluid(
            ServerLevel level, Direction face, BlockPos neighbor, Direction receiving, int max) {
        for (int i = 0; i < node.tanks.length; i++) {
            if (!node.fluidPort(face, i) || !node.canDrain(i, false) || node.amount(i) <= 0)
                continue;
            int moved =
                    MachineAutomation.pushFluid(
                            level,
                            neighbor,
                            receiving,
                            node.fluid(i),
                            Math.min(max, node.amount(i)));
            if (moved > 0) return node.drain(i, moved, false);
        }
        return 0;
    }

    @Override
    public int pullFluid(
            ServerLevel level, Direction face, BlockPos neighbor, Direction sending, int max) {
        for (int i = 0; i < node.tanks.length; i++) {
            if (!node.fluidPort(face, i) || !node.layout.tanks().get(i).input()) continue;
            var probe =
                    MachineAutomation.pullFluid(level, neighbor, sending, node.fluid(i), max, true);
            int space = node.fill(i, probe.fluidId(), probe.amount(), true);
            if (space <= 0) continue;
            var actual =
                    MachineAutomation.pullFluid(
                            level, neighbor, sending, probe.fluidId(), space, false);
            return node.fill(i, actual.fluidId(), actual.amount(), false);
        }
        return 0;
    }
}
