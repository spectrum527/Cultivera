package com.cultivera.cvera;

import net.minecraft.resources.Identifier;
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
    public static Identifier parse(String key) {
        return Identifier.tryParse(key);
    }

    /** Bind the final registry name before constructing an item. */
    public static Item.Properties item(String path) {
        return new Item.Properties()
                .setId(
                        net.minecraft.resources.ResourceKey.create(
                                net.minecraft.core.registries.Registries.ITEM,
                                parse("cvera:" + path)));
    }

    /** Bind the final registry name before constructing a block. */
    public static BlockBehaviour.Properties block(String path, BlockBehaviour.Properties props) {
        return props.setId(
                net.minecraft.resources.ResourceKey.create(
                        net.minecraft.core.registries.Registries.BLOCK, parse("cvera:" + path)));
    }

    /** Seeds display their own translated name. */
    public static Item seed(String path, Block crop) {
        return new BlockItem(crop, item(path));
    }

    /** Query the matching cooldown group. */
    public static boolean cooling(Player player, ItemStack item) {
        return player.getCooldowns().isOnCooldown(item);
    }

    /** Apply the cooldown to the corresponding group. */
    public static void cooldown(Player player, ItemStack item, int ticks) {
        player.getCooldowns().addCooldown(item, ticks);
    }

    /** Logical world for an eating player. */
    public static Level world(Player player) {
        return player.level();
    }

    /** Successful sided field interaction. */
    public static InteractionResult success(Level level) {
        return InteractionResult.SUCCESS;
    }

    /** Send a short status to the action bar. */
    public static void overlay(Player player, net.minecraft.network.chat.Component text) {
        player.sendOverlayMessage(text);
    }
}
