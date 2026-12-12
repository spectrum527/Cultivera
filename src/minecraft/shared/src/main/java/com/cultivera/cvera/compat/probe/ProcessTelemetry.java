package com.cultivera.cvera.compat.probe;

import com.cultivera.cvera.SaveTags;
import com.cultivera.cvera.machine.MachineNode;
import com.cultivera.cvera.machine.MachineStatus;
import java.util.List;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Only status, progress and grade are exposed. Machinera already provides energy and tanks. */
public final class ProcessTelemetry {
    private static final String KEY = "cvera_process";

    private ProcessTelemetry() {}

    /** Copies numeric, read-only process fields into a probe's own payload. */
    public static void write(CompoundTag payload, BlockEntity entity) {
        if (!(entity instanceof MachineNode node) || node.isRemoved()) return;
        var tag = new CompoundTag();
        tag.putInt("state", node.status().ordinal());
        if (node.isolated()) tag.putBoolean("isolated", true);
        else {
            tag.putInt("elapsed", node.progress());
            tag.putInt("duration", node.duration());
            tag.putInt("grade", node.grade());
        }
        payload.put(KEY, tag);
    }

    /** Converts a bounded telemetry payload into client-translated lines. */
    public static List<Component> lines(CompoundTag payload) {
        var tag = SaveTags.getCompound(payload, KEY);
        if (!tag.contains("state")) return List.of();
        if (SaveTags.getBoolean(tag, "isolated"))
            return List.of(Component.translatable("gui.cvera.machine.quarantined"));
        int state = SaveTags.getInt(tag, "state"), grade = SaveTags.getInt(tag, "grade");
        if (state < 0 || state >= MachineStatus.values().length) return List.of();
        var status = MachineStatus.values()[state];
        var label =
                Component.translatable(
                        "gui.cvera.machine." + status.name().toLowerCase(Locale.ROOT));
        int duration = SaveTags.getInt(tag, "duration");
        if (duration > 0 && status != MachineStatus.READY) {
            int percent =
                    (int)
                            Math.min(
                                    100,
                                    Math.max(0, 100L * SaveTags.getInt(tag, "elapsed") / duration));
            label.append(" " + percent + "%");
        }
        return grade > 0 && grade <= 3
                ? List.of(
                        label,
                        Component.translatable(
                                "gui.cvera.machine.current_grade",
                                Component.translatable("grade.cvera." + grade)))
                : List.of(label);
    }
}
