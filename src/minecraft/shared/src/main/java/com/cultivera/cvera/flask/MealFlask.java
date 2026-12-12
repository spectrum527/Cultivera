package com.cultivera.cvera.flask;

import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.food.Meals;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/** A portable one-fluid tank. Manual and equipped use share the same server commit. */
public final class MealFlask extends FlaskBody {
    private static final Map<Player, Integer> LAST = new WeakHashMap<>();

    /** Creates a nonstackable, initially empty flask. */
    public MealFlask() {
        super(new Properties().stacksTo(1));
    }

    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return read(stack).getInt("amount") > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.min(
                13,
                Math.max(0, Math.round(read(stack).getInt("amount") * 13f / MealDose.CAPACITY)));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x4baa77;
    }

    static void setContents(ItemStack stack, String fluid, int amount) {
        var tag = read(stack);
        tag.putInt("schemaVersion", 1);
        tag.putString("fluid", amount > 0 ? fluid : "");
        tag.putInt("amount", amount);
        write(stack, tag);
    }

    private static int needed(Player player, ItemStack stack, boolean explain) {
        if (!player.isAlive()
                || player.isSpectator()
                || stack.getCount() != 1
                || !(stack.getItem() instanceof MealFlask)) return 0;
        var tag = read(stack);
        var p = Catalogs.active().liquids().get(tag.getString("fluid"));
        if (p == null || !Meals.canApply(player, p.effect())) return 0;
        var food = player.getFoodData();
        int need =
                MealDose.required(
                        food.getFoodLevel(),
                        food.getSaturationLevel(),
                        p.hunger(),
                        p.saturationTenths(),
                        !p.effect().equals("cvera:none"));
        if (tag.getInt("amount") < need) {
            if (explain && player instanceof ServerPlayer)
                player.displayClientMessage(
                        Component.translatable("message.cvera.short", need - tag.getInt("amount")),
                        true);
            return 0;
        }
        return tag.getInt("amount") > MealDose.CAPACITY ? 0 : need;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(
            Level world, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && Catalogs.modules().enabled("curios")) {
            if (world instanceof ServerLevel) {
                var tag = read(stack);
                tag.putBoolean("disabled", !tag.getBoolean("disabled"));
                write(stack, tag);
                player.displayClientMessage(
                        Component.translatable("message.cvera.auto." + !tag.getBoolean("disabled")),
                        true);
            }
            return InteractionResultHolder.sidedSuccess(stack, world.isClientSide);
        }
        if (needed(player, stack, true) <= 0) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer p && p.getItemInHand(p.getUsedItemHand()) == stack)
            consume(p, stack, true);
        return stack;
    }

    /** Called only on the verified functional head slot at player tick end. */
    public static boolean autoFeed(ServerPlayer player, ItemStack stack) {
        return Catalogs.modules().enabled("curios")
                && !player.isUsingItem()
                && stack.getItem() instanceof MealFlask
                && !read(stack).getBoolean("disabled")
                && consume(player, stack, false);
    }

    private static boolean consume(ServerPlayer player, ItemStack stack, boolean manual) {
        if (LAST.getOrDefault(player, -1) == player.tickCount) return false;
        int need = needed(player, stack, manual);
        if (need == 0) return false;
        var tag = read(stack);
        String id = tag.getString("fluid");
        var profile = Catalogs.active().liquids().get(id);
        if (profile == null) return false;
        LAST.put(player, player.tickCount);
        setContents(stack, id, tag.getInt("amount") - need);
        var food = player.getFoodData();
        food.setFoodLevel(20);
        food.setSaturation(20);
        Meals.apply(
                (ServerLevel) player.getCommandSenderWorld(),
                player,
                profile.effect(),
                (need + 249) / 250);
        Meals.sync(player);
        return true;
    }
}
