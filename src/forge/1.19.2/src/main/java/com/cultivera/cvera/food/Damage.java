package com.cultivera.cvera.food;

import net.minecraft.world.entity.player.Player;

final class Damage {
    private Damage() {}

    static void magic(Player p, int hp) {
        p.hurt(net.minecraft.world.damagesource.DamageSource.MAGIC, hp);
    }
}
