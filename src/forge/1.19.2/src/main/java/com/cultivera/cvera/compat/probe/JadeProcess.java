package com.cultivera.cvera.compat.probe;

import com.cultivera.cvera.machine.MachineNode;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import snownee.jade.api.*;

/** Legacy server-side Jade block-entity callback. */
@WailaPlugin
public final class JadeProcess extends JadeDisplay implements IServerDataProvider<BlockEntity> {
    @Override
    public void register(IWailaCommonRegistration registrar) {
        registrar.registerBlockDataProvider(this, MachineNode.class);
    }

    @Override
    public void appendServerData(
            CompoundTag tag,
            ServerPlayer player,
            Level level,
            BlockEntity entity,
            boolean details) {
        ProcessTelemetry.write(tag, entity);
    }
}
