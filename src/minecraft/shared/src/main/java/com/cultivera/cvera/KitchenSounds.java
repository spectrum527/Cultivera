package com.cultivera.cvera;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/** Short, local action sounds. The caller owns the rate limit for overclocked batches. */
public final class KitchenSounds {
    private static final Map<String, Supplier<? extends SoundEvent>> EVENTS = new HashMap<>();

    private KitchenSounds() {}

    static void register(Function<String, Supplier<? extends SoundEvent>> registrant) {
        for (var id : List.of("harvest", "seal", "press", "chop", "simmer"))
            EVENTS.put(id, registrant.apply(id));
    }

    /** Plays a short cue on the server after a committed operation. */
    public static void play(Level level, BlockPos pos, String key) {
        var supplier = EVENTS.get(key);
        if (level instanceof net.minecraft.server.level.ServerLevel && supplier != null)
            level.playSound(null, pos, supplier.get(), SoundSource.BLOCKS, .26f, 1.0f);
    }
}
