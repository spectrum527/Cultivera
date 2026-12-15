package com.cultivera.cvera.machine;

import com.cultivera.cvera.catalog.Catalogs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/** The base installation must remain usable without Ecolera on the classpath. */
final class FermenterChecks {
    private FermenterChecks() {}

    static void run(ServerLevel world, BlockPos pos, Player player) {
        FarmChecks.test(!Catalogs.modules().enabled("ecera"), "Unexpected Ecolera dependency");
    }
}
