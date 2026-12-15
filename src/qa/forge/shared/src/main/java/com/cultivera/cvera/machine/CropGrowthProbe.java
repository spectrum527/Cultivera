package com.cultivera.cvera.machine;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent.CropGrowEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;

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
                    event.setResult(allow ? Event.Result.ALLOW : Event.Result.DENY);
                };
        after =
                event -> {
                    if (event.getLevel() != level || !event.getPos().equals(root)) return;
                    post++;
                    previous = event.getOriginalState();
                };
        MinecraftForge.EVENT_BUS.addListener(
                EventPriority.NORMAL, false, CropGrowEvent.Pre.class, before);
        MinecraftForge.EVENT_BUS.addListener(
                EventPriority.NORMAL, false, CropGrowEvent.Post.class, after);
    }

    @Override
    public void close() {
        MinecraftForge.EVENT_BUS.unregister(before);
        MinecraftForge.EVENT_BUS.unregister(after);
    }
}
