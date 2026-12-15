package com.cultivera.cvera.machine;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

/** Temporary listener controlling one test crop's natural growth. */
final class CropGrowthProbe implements AutoCloseable {
    private final Consumer<CropGrowEvent.Pre> before;
    private final Consumer<CropGrowEvent.Post> after;
    boolean allow;
    int pre, post;
    BlockState previous;

    CropGrowthProbe(ServerLevel level, BlockPos root) {
        before =
                event -> {
                    if (event.getLevel() != level || !event.getPos().equals(root)) return;
                    pre++;
                    event.setResult(
                            allow
                                    ? CropGrowEvent.Pre.Result.GROW
                                    : CropGrowEvent.Pre.Result.DO_NOT_GROW);
                };
        after =
                event -> {
                    if (event.getLevel() != level || !event.getPos().equals(root)) return;
                    post++;
                    previous = event.getOriginalState();
                };
        NeoForge.EVENT_BUS.addListener(CropGrowEvent.Pre.class, before);
        NeoForge.EVENT_BUS.addListener(CropGrowEvent.Post.class, after);
    }

    @Override
    public void close() {
        NeoForge.EVENT_BUS.unregister(before);
        NeoForge.EVENT_BUS.unregister(after);
    }
}
