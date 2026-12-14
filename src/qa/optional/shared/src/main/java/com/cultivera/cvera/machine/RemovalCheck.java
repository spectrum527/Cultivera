package com.cultivera.cvera.machine;

import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.compat.probe.ProcessTelemetry;
import com.cultivera.cvera.flask.FlaskProbe;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.Blocks;

/** Writes and checks actual block entities in a throwaway world copied between mod combinations. */
public final class RemovalCheck {
    private RemovalCheck() {}

    /**
     * Ensures probe data is server-authored and contains no inventory, energy or tank duplication.
     */
    public static void probe(ServerLevel level) {
        var origin = new BlockPos(20, 184, 20);
        level.getChunkAt(origin);
        level.removeBlock(origin, false);
        var machine = FarmChecks.machine(level, origin, "juicer");
        machine.put(0, WorkshopPlatform.itemStack("cvera:grape", 2));
        FarmChecks.charge(machine, 1280);
        FarmChecks.run(level, machine, 1, 40);
        var payload = new net.minecraft.nbt.CompoundTag();
        ProcessTelemetry.write(payload, machine);
        var lines = ProcessTelemetry.lines(payload);
        FarmChecks.test(
                lines.size() == 1 && lines.get(0).getString().contains("50%"),
                "processor telemetry");
        FarmChecks.test(
                payload.getCompound("cvera_process")
                        .getAllKeys()
                        .equals(java.util.Set.of("state", "grade", "elapsed", "duration")),
                "redundant probe data");
        LogUtils.getLogger()
                .info(
                        "CVERA PROBE PASS processing 40/80 ticks, one translated line, no duplicate tanks or FE");
        level.removeBlock(origin, false);
    }

    /** Checks only the synthetic world configured by tools/test_migration.py. */
    public static void verify(ServerLevel level) {
        String phase = System.getProperty("cvera.migration", "");
        if (phase.isBlank()) return;
        for (boolean kitchen : new boolean[] {true, false}) {
            var pos = new BlockPos(24, 180, kitchen ? 24 : 28);
            var mod = kitchen ? "kaleidoscope_cookery" : "kaleidoscope_tavern";
            var source = mod + (kitchen ? ":tomato" : ":grape");
            var fluid =
                    kitchen
                            ? "cvera:juice/kaleidoscope_cookery/tomato"
                            : "kaleidoscope_tavern:grape_juice";
            var brew = kitchen ? "cvera:wine/tea_rice_wine" : "cvera:wine/ice_wine";
            var name = kitchen ? "tomato" : "grape";
            level.getChunkAt(pos);
            if (phase.equals("seed")) {
                var juicer = FarmChecks.machine(level, pos, "juicer");
                juicer.inventory.setItem(0, WorkshopPlatform.itemStack(source, 2));
                juicer.tanks[1].fill(fluid, 333, false);
                juicer.setChanged();
                var barrel = FarmChecks.machine(level, pos.east(), "barrel");
                var recipe = Catalogs.server().brews().get(brew);
                FarmChecks.test(recipe != null, "missing recipe " + brew);
                int slot = 0;
                for (var ingredient : recipe.ingredients()) {
                    var stack = WorkshopPlatform.itemStack(ingredient.key(), ingredient.count());
                    FarmChecks.test(
                            !stack.isEmpty() && barrel.put(slot++, stack).isEmpty(),
                            "failed to prime barrel");
                }
                barrel.fill(0, "minecraft:water", 1000, false);
                barrel.mode = 2;
                FarmChecks.run(level, barrel, 10000, 6005);
                barrel.redstone = 2;
                barrel.setChanged();
                level.setBlockAndUpdate(pos.east(2), Blocks.BARREL.defaultBlockState());
                var external = (Container) level.getBlockEntity(pos.east(2));
                external.setItem(0, FlaskProbe.filled(fluid, 777));
                external.setItem(1, WorkshopPlatform.itemStack("cvera:can/" + mod + "/" + name, 3));
                external.setChanged();
            }
            FarmChecks.test(
                    level.getBlockEntity(pos) instanceof MachineNode,
                    "world copy lost juicer at " + pos);
            var juicer = (MachineNode) level.getBlockEntity(pos);
            var barrel = (MachineNode) level.getBlockEntity(pos.east());
            var external = (Container) level.getBlockEntity(pos.east(2));
            boolean enabled = Catalogs.modules().enabled(mod);
            FarmChecks.test(
                    juicer.isolated() != enabled && barrel.isolated() != enabled,
                    "wrong isolation " + phase + " " + mod);
            var stock = juicer.saveMachine(juicer::encode);
            var batch = barrel.saveMachine(barrel::encode);
            FarmChecks.test(
                    stock.getInt("amount1") == 333 && fluid.equals(stock.getString("fluid1")),
                    "liquid changed");
            var raw = stock.getCompound("inventory").getCompound("0");
            FarmChecks.test(
                    raw.getString("id").equals(source)
                            && raw.getInt(raw.contains("count") ? "count" : "Count") == 2,
                    "raw stack changed");
            FarmChecks.test(
                    batch.getInt("grade") == 1
                            && batch.getString("fluid1").equals(brew + "/young")
                            && batch.getInt("amount1") == 1000
                            && batch.getInt("paid") == 5,
                    "grade or progress changed " + batch);
            FarmChecks.test(
                    FlaskProbe.amount(external.getItem(0)) == 777
                            && FlaskProbe.fluid(external.getItem(0)).equals(fluid),
                    "flask content changed");
            if (!enabled) {
                FarmChecks.test(
                        juicer.item(0).isEmpty()
                                && !juicer.allowsItems(Direction.UP)
                                && !juicer.allowsFluids(Direction.EAST),
                        "quarantine exposed items or fluids");
                FarmChecks.run(level, barrel, 20000, 30);
                FarmChecks.test(
                        batch.equals(barrel.saveMachine(barrel::encode)),
                        "quarantined batch advanced");
            } else {
                FarmChecks.test(
                        juicer.item(0).getCount() == 2 && juicer.amount(1) == 333,
                        "duplicate restoration");
                FarmChecks.test(
                        barrel.batch.sealed()
                                && barrel.batch.grade() == 1
                                && barrel.amount(1) == 1000,
                        "restored grade");
                if (phase.equals("restore")) {
                    barrel.redstone = 1;
                    FarmChecks.run(level, barrel, 20000, 5995);
                    FarmChecks.test(
                            barrel.batch.grade() == 2
                                    && barrel.amount(1) == 1000
                                    && barrel.fluid(1).equals(brew + "/aged"),
                            "resuming restored batch");
                }
            }
            LogUtils.getLogger()
                    .info(
                            "CVERA MIGRATION PASS {} {} isolated={} raw=2 juice=333 sealed=1000 flask=777 externalCans={}",
                            phase,
                            mod,
                            juicer.isolated(),
                            external.getItem(1).getCount());
        }
    }
}
