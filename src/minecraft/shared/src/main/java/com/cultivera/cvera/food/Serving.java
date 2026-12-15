package com.cultivera.cvera.food;

import com.cultivera.cvera.Content;
import com.cultivera.cvera.GameBindings;
import com.cultivera.cvera.catalog.CatalogSnapshot;
import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.catalog.Profiles;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.List;
import java.util.Objects;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/**
 * Fixed portions expose native nutrition and containers. The catalog owns effects and availability.
 */
public final class Serving extends ServingUse {
    /** Packaging determines hunger gating, animation and the exact returned container. */
    public enum Kind {
        CAN,
        BOTTLE,
        BOWL,
        NOODLES,
        WINE;

        Item shell() {
            return switch (this) {
                case CAN -> Content.item("empty_can");
                case BOWL, NOODLES -> Items.BOWL;
                case BOTTLE, WINE -> Items.GLASS_BOTTLE;
            };
        }
    }

    private final String key;
    private final Kind kind;
    private final Portion initial;

    /** The launch plan supplies immutable item defaults before the server catalog is bound. */
    public Serving(String key, Kind kind) {
        this(key, kind, Objects.requireNonNull(lookup(Catalogs.plan(), key, kind), key));
    }

    private Serving(String key, Kind kind, Portion initial) {
        super(properties(key, kind, initial));
        this.key = key;
        this.kind = kind;
        this.initial = initial;
    }

    private static Properties properties(String key, Kind kind, Portion initial) {
        var props = GameBindings.item(key.substring(6)).stacksTo(kind == Kind.NOODLES ? 1 : 16);
        if (kind == Kind.WINE) return props;
        return packaged(props, food(initial, kind), kind);
    }

    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    record Portion(int hunger, int tenths, String effect, String extra, Profiles.Wine wine) {
        float saturation() {
            return tenths / 10f;
        }
    }

    private Portion lookup() {
        return lookup(Catalogs.active(), key, kind);
    }

    private static Portion lookup(CatalogSnapshot data, String key, Kind kind) {
        if (kind == Kind.NOODLES) return new Portion(8, 60, "cvera:none", "", null);
        if (kind == Kind.CAN) {
            var p = data.cans().get(key);
            return p == null
                    ? null
                    : new Portion(
                            p.hunger(), p.saturationTenths(), p.effect(), p.remainder(), null);
        }
        if (kind == Kind.WINE) {
            var mapping = data.containers().get(key);
            var wine = mapping == null ? null : data.wines().get(mapping.fluid());
            return wine == null ? null : new Portion(0, 0, wine.buff(), "", wine);
        }
        var liquid = data.serving(key);
        if (liquid == null || (kind == Kind.BOWL) != liquid.type().equals("porridge")) return null;
        return new Portion(liquid.hunger(), liquid.saturationTenths(), liquid.effect(), "", null);
    }

    // Preserve native stack overrides unless a pack has changed this serving's nutrition.
    FoodProperties activeFood(FoodProperties defaults) {
        var current = lookup();
        if (current == null || current.wine != null) return null;
        if (current.hunger == initial.hunger && current.tenths == initial.tenths) return defaults;
        return food(current, kind);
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
            lines.add(Component.translatable("tooltip.cvera.recovery", p.hunger, p.saturation()));
            Meals.describe(p.effect, lines);
        }
        if (kind == Kind.WINE || kind == Kind.BOTTLE)
            lines.add(Component.translatable("tooltip.cvera.drink"));
    }

    boolean drinkAnimation() {
        return kind == Kind.BOTTLE || kind == Kind.WINE;
    }

    boolean eligible(Player player) {
        return eligible(player, lookup());
    }

    private boolean eligible(Player player, Portion p) {
        return p != null
                && player.isAlive()
                && !player.isSpectator()
                && player.canEat(kind == Kind.CAN || kind == Kind.WINE)
                && !GameBindings.cooling(player, getDefaultInstance())
                && Meals.canApply(player, p.effect);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        if (!(level instanceof ServerLevel world)
                || !(eater instanceof Player player)
                || !stack.is(this)) return stack;
        var p = lookup();
        if (!eligible(player, p)) return stack;
        if (p.wine == null) {
            var result = consumeMeal(stack, world, player);
            Meals.apply(world, player, p.effect, 1);
            Meals.sync(player);
            if (!player.getAbilities().instabuild && !p.extra.isEmpty())
                give(player, WorkshopPlatform.itemStack(p.extra, 1));
            return result;
        }
        if (!MealPlatform.drink(player, p.wine)) return stack;
        for (var wine : Catalogs.active().wines().values()) {
            var bottle = WorkshopPlatform.itemStack(wine.bottle(), 1);
            if (!bottle.isEmpty()) GameBindings.cooldown(player, bottle, 100);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        if (player.getAbilities().instabuild) return stack;
        stack.shrink(1);
        return returnShell(stack, player);
    }

    ItemStack returnShell(ItemStack stack, Player player) {
        var shell = new ItemStack(kind.shell());
        if (stack.isEmpty()) return shell;
        give(player, shell);
        return stack;
    }

    private static void give(Player player, ItemStack item) {
        if (!player.getInventory().add(item) && !item.isEmpty()) player.drop(item, false);
    }
}
