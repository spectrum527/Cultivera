package com.cultivera.cvera;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Native identifiers, pre-registration property keys and consumption hooks. */
public final class GameBindings {
    private GameBindings() {}

    /** Parse an identifier without throwing for unknown save entries. */
    public static ResourceLocation parse(String key) {
        return ResourceLocation.tryParse(key);
    }

    /** Bind the final registry name before constructing an item. */
    public static Item.Properties item(String path) {
        return new Item.Properties();
    }

    /** Bind the final registry name before constructing a block. */
    public static BlockBehaviour.Properties block(String path, BlockBehaviour.Properties props) {
        return props;
    }

    /** Seeds display their own translated name. */
    public static Item seed(String path, Block crop) {
        return new ItemNameBlockItem(crop, item(path));
    }

    /** Query the matching cooldown group. */
    public static boolean cooling(Player player, ItemStack item) {
        return player.getCooldowns().isOnCooldown(item.getItem());
    }

    /** Apply the cooldown to the corresponding group. */
    public static void cooldown(Player player, ItemStack item, int ticks) {
        player.getCooldowns().addCooldown(item.getItem(), ticks);
    }

    /** Logical world for an eating player. */
    public static Level world(Player player) {
        return player.getCommandSenderWorld();
    }

    /** Successful sided field interaction. */
    public static InteractionResult success(Level level) {
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Send a short status to the action bar. */
    public static void overlay(Player player, net.minecraft.network.chat.Component text) {
        player.displayClientMessage(text, true);
    }
}
