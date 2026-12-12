package com.cultivera.cvera.food;

import com.cultivera.cvera.api.FoodEffectHandler;
import com.cultivera.cvera.catalog.Catalogs;
import com.machinera.mhera.industrial.WorkshopPlatform;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Shared, server-authoritative effect handling for food, bottles and the meal flask. */
public final class Meals {
    private Meals() {}

    /** Short effect warnings shared by packaged portions and equipped flasks. */
    public static void describe(String id, java.util.List<Component> lines) {
        if (id.equals("cvera:none")) return;
        var list = Catalogs.active().effects(id);
        boolean harmful =
                list.stream()
                        .anyMatch(
                                e ->
                                        e.handler().equals("cvera:magic_damage")
                                                || e.id().equals("minecraft:poison")
                                                || e.id().equals("minecraft:hunger"));
        boolean teleport = list.stream().anyMatch(e -> e.handler().equals("cvera:chorus_teleport"));
        String key = harmful ? "harm" : teleport ? "teleport" : "has_effect";
        lines.add(
                Component.translatable("tooltip.cvera." + key)
                        .withStyle(
                                harmful
                                        ? net.minecraft.ChatFormatting.RED
                                        : net.minecraft.ChatFormatting.GOLD));
    }

    /** Rechecks shared cooldowns and trusted handlers before any consumption. */
    public static boolean canApply(Player player, String id) {
        var actor = new Actor(player);
        var custom = Catalogs.extensions().effects().get(id);
        if (custom != null && !custom.canEat(actor)) return false;
        return Catalogs.active().effects(id).stream()
                .noneMatch(
                        e ->
                                !e.sharedCooldown().isEmpty()
                                        && actor.coolingDown(e.sharedCooldown()));
    }

    /** Applies benefits once and makes a separate roll for each harmful portion. */
    public static void apply(ServerLevel world, Player player, String id, int portions) {
        var actor = new Actor(player);
        var custom = Catalogs.extensions().effects().get(id);
        if (custom != null) custom.apply(actor, portions);
        for (var effect : Catalogs.active().effects(id)) {
            boolean harmful =
                    effect.handler().equals("cvera:magic_damage")
                            || effect.id().equals("minecraft:poison")
                            || effect.id().equals("minecraft:hunger");
            for (int i = 0; i < (harmful ? portions : 1); i++) {
                if (effect.percent() < 100 && world.getRandom().nextInt(100) >= effect.percent())
                    continue;
                if (!effect.id().isEmpty())
                    actor.status(effect.id(), effect.ticks(), effect.amplifier());
                else actor.action(effect.handler(), effect.amount());
            }
            if (!effect.sharedCooldown().isEmpty())
                actor.cooldown(effect.sharedCooldown(), effect.cooldownTicks());
        }
    }

    /** Sends saturation even when no integral hunger point changed. */
    public static void sync(Player player) {
        if (player instanceof ServerPlayer sp && sp.connection != null)
            sp.connection.send(
                    new ClientboundSetHealthPacket(
                            player.getHealth(),
                            player.getFoodData().getFoodLevel(),
                            player.getFoodData().getSaturationLevel()));
    }

    static record Actor(Player player) implements FoodEffectHandler.Eater {
        @Override
        public void status(String id, int ticks, int amplifier) {
            MealPlatform.effect(player, id, ticks, amplifier);
        }

        @Override
        public boolean coolingDown(String id) {
            return com.cultivera.cvera.GameBindings.cooling(
                    player, WorkshopPlatform.itemStack(id, 1));
        }

        @Override
        public void cooldown(String id, int ticks) {
            com.cultivera.cvera.GameBindings.cooldown(
                    player, WorkshopPlatform.itemStack(id, 1), ticks);
        }

        @Override
        public void action(String handler, int amount) {
            switch (handler) {
                case "cvera:magic_damage" -> Damage.magic(player, amount);
                case "cvera:extinguish" -> player.clearFire();
                case "cvera:chorus_teleport" -> {
                    if (player.isPassenger()) player.stopRiding();
                    var r = player.getRandom();
                    for (int attempt = 0; attempt < 16; attempt++) {
                        if (player.randomTeleport(
                                player.getX() + (r.nextDouble() - .5) * 16,
                                player.getY() + r.nextInt(16) - 8,
                                player.getZ() + (r.nextDouble() - .5) * 16,
                                true)) break;
                    }
                }
                default -> throw new IllegalArgumentException("Unknown eating action " + handler);
            }
        }
    }
}
