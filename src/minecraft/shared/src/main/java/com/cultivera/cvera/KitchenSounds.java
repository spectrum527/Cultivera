package com.cultivera.cvera;

import com.machinera.mhera.audio.IndustrialSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/**
 * Registers Cultivera one-shot action cues and client-side continuous operating loops via
 * Machinera's {@link IndustrialSounds}.
 */
public final class KitchenSounds {
    private static final List<String> EVENTS_LIST =
            List.of(
                    "harvest",
                    "seal",
                    "seal_iron",
                    "unseal",
                    "chop",
                    "press",
                    "simmer",
                    "machine.cultivate",
                    "machine.churn",
                    "machine.simmer",
                    "machine.sizzle",
                    "machine.chop",
                    "machine.press",
                    "machine.juice",
                    "machine.blend",
                    "machine.distill",
                    "machine.rectify");

    private static final Map<String, String> MACHINE_LOOPS =
            Map.ofEntries(
                    Map.entry("cvera:organic_chamber", "cvera:machine.cultivate"),
                    Map.entry("cvera:soil_enricher", "cvera:machine.churn"),
                    Map.entry("cvera:electric_pot", "cvera:machine.simmer"),
                    Map.entry("cvera:porridge_cooker", "cvera:machine.simmer"),
                    Map.entry("cvera:electric_skillet", "cvera:machine.sizzle"),
                    Map.entry("cvera:electric_board", "cvera:machine.chop"),
                    Map.entry("cvera:can_shaper", "cvera:machine.press"),
                    Map.entry("cvera:juicer", "cvera:machine.juice"),
                    Map.entry("cvera:food_processor", "cvera:machine.blend"),
                    Map.entry("cvera:distiller", "cvera:machine.distill"),
                    Map.entry("cvera:rectifier", "cvera:machine.rectify"));

    private static final Map<String, Supplier<? extends SoundEvent>> EVENTS = new HashMap<>();

    private KitchenSounds() {}

    static void register(Function<String, Supplier<? extends SoundEvent>> registrant) {
        for (var id : EVENTS_LIST) EVENTS.put(id, registrant.apply(id));
        MACHINE_LOOPS.forEach(IndustrialSounds::registerLoop);
    }

    /** Plays a short one-shot cue on the server after a committed action. */
    public static void play(Level level, BlockPos pos, String key) {
        var supplier = EVENTS.get(key);
        if (level instanceof net.minecraft.server.level.ServerLevel && supplier != null) {
            float pitch = 0.95f + level.getRandom().nextFloat() * 0.10f;
            level.playSound(null, pos, supplier.get(), SoundSource.BLOCKS, 0.55f, pitch);
        }
    }
}
