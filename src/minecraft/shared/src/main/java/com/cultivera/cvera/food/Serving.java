package com.cultivera.cvera.food;

import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.catalog.Profiles;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/** A fixed serving is deliberately not a native food input for other machines. */
public final class Serving extends ServingItem {
    /** Packaging determines hunger gating, animation and the exact returned container. */
    public enum Kind {
        CAN,
        BOTTLE,
        BOWL,
        NOODLES,
        WINE
    }

    private final String key;
    private final Kind kind;

    /** Constructs a registered serving. Nutrition is looked up again at the time of consumption. */
    public Serving(String key, Kind kind) {
        super(new Item.Properties().stacksTo(kind == Kind.NOODLES ? 1 : 16));
        this.key = key;
        this.kind = kind;
    }

    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return kind == Kind.BOTTLE || kind == Kind.WINE ? UseAnim.DRINK : UseAnim.EAT;
    }

    private record Portion(
            int hunger,
            int tenths,
            String effect,
            String shell,
            String extra,
            Profiles.Wine wine) {}

    private Portion lookup() {
        var data = Catalogs.active();
        if (kind == Kind.NOODLES)
            return new Portion(8, 60, "cvera:none", "minecraft:bowl", "", null);
        if (kind == Kind.CAN) {
            var p = data.cans().get(key);
            return p == null
                    ? null
                    : new Portion(
                            p.hunger(),
                            p.saturationTenths(),
                            p.effect(),
                            "cvera:empty_can",
                            p.remainder(),
                            null);
        }
        var mapping = data.containers().get(key);
        if (kind == Kind.WINE) {
            var wine = mapping == null ? null : data.wines().get(mapping.fluid());
            return wine == null
                    ? null
                    : new Portion(0, 0, wine.buff(), "minecraft:glass_bottle", "", wine);
        }
        var liquid =
                kind == Kind.BOWL
                        ? data.liquids().values().stream()
                                .filter(l -> l.filled().equals(key))
                                .findFirst()
                                .orElse(null)
                        : mapping == null ? null : data.liquids().get(mapping.fluid());
        return liquid == null
                ? null
                : new Portion(
                        liquid.hunger(),
                        liquid.saturationTenths(),
                        liquid.effect(),
                        kind == Kind.BOWL ? "minecraft:bowl" : "minecraft:glass_bottle",
                        "",
                        null);
    }

    void describe(List<Component> lines) {
        var p = lookup();
        if (p == null) {
            lines.add(Component.translatable("tooltip.cvera.unavailable", key));
            return;
        }
        if (p.wine != null) {
            var effect =
                    Component.translatable(
                            "effect." + p.wine.buff().replace(':', '.').replace('/', '.'));
            lines.add(Component.translatable("tooltip.cvera.wine", effect, p.wine.duration() / 20));
        } else {
            lines.add(Component.translatable("tooltip.cvera.recovery", p.hunger, p.tenths / 10f));
            Meals.describe(p.effect, lines);
        }
        if (kind == Kind.WINE || kind == Kind.BOTTLE)
            lines.add(Component.translatable("tooltip.cvera.drink"));
    }

    private boolean eligible(Player player, Portion p) {
        return p != null
                && player.isAlive()
                && !player.isSpectator()
                && player.canEat(kind == Kind.CAN || kind == Kind.WINE)
                && !player.getCooldowns().isOnCooldown(this)
                && Meals.canApply(player, p.effect);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(
            Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!eligible(player, lookup())) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        if (!(level instanceof ServerLevel world)
                || !(eater instanceof Player player)
                || !stack.is(this)) return stack;
        var p = lookup();
        if (!eligible(player, p)) return stack;
        if (p.wine != null) {
            if (!MealPlatform.drink(player, p.wine)) return stack;
            for (var wine : Catalogs.active().wines().values()) {
                var bottle = WorkshopPlatform.itemStack(wine.bottle(), 1);
                if (!bottle.isEmpty()) player.getCooldowns().addCooldown(bottle.getItem(), 100);
            }
        } else {
            var food = player.getFoodData();
            food.setFoodLevel(Math.min(20, food.getFoodLevel() + p.hunger));
            food.setSaturation(
                    Math.min(food.getFoodLevel(), food.getSaturationLevel() + p.tenths / 10f));
            Meals.apply(world, player, p.effect, 1);
            Meals.sync(player);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        if (player.getAbilities().instabuild) return stack;
        stack.shrink(1);
        if (!p.extra.isEmpty()) give(player, WorkshopPlatform.itemStack(p.extra, 1));
        var shell = WorkshopPlatform.itemStack(p.shell, 1);
        if (stack.isEmpty()) return shell;
        give(player, shell);
        return stack;
    }

    private static void give(Player player, ItemStack item) {
        if (!player.getInventory().add(item) && !item.isEmpty()) player.drop(item, false);
    }
}
