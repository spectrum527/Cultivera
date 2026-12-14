package com.cultivera.cvera.machine;

import static com.cultivera.cvera.machine.FarmChecks.*;

import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.compat.viewer.RecipePages;
import com.cultivera.cvera.integration.machinera.ContainerTransfers;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Checks addon discovery and the whole transfer path without loading any optional viewer. */
public final class WorkshopAdapterChecks {
    private WorkshopAdapterChecks() {}

    /** Test-only fixture with a physical juicer and an addon-defined handheld container. */
    public static void check(ServerLevel level, BlockPos pos, ServerPlayer player) {
        var hand = InteractionHand.MAIN_HAND;
        var empty = new ItemStack(Items.SPONGE, 2);
        var fluid = "cvera:juice/cvera/grape";
        test(ContainerTransfers.fill(empty, fluid, 249).isEmpty(), "Custom adapter underfilled");
        var spi = com.cultivera.cvera.api.CultiveraExtensionProvider.class;
        test(
                Catalogs.extensions().containers().containsKey("minecraft:sponge"),
                "Custom container provider missing. Resource "
                        + spi.getClassLoader().getResource("META-INF/services/" + spi.getName())
                        + ", module providers "
                        + spi.getModule().getDescriptor().provides()
                        + ", discovered "
                        + java.util.ServiceLoader.load(spi.getModule().getLayer(), spi).stream()
                                .map(p -> p.type().getName())
                                .toList());
        test(Catalogs.registry().fluid(fluid), "Grape juice registry query failed");
        var full =
                ContainerTransfers.fill(empty, fluid, 250)
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "Adapter refused a valid empty sponge"))
                        .replacement();
        test(full.is(Items.PURPLE_DYE) && empty.getCount() == 2, "Custom adapter simulation");
        test(
                ContainerTransfers.drain(full, 249).isEmpty()
                        && ContainerTransfers.drain(full, 250).orElseThrow().fluid().equals(fluid),
                "Custom adapter free capacity");
        test(
                ContainerTransfers.fill(new ItemStack(Items.GLASS_BOTTLE), fluid, 250).isEmpty(),
                "Fixed bottle claimed");
        var press = machine(level, pos, "juicer");
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() - 1);
        player.setItemInHand(hand, new ItemStack(Items.WET_SPONGE));
        test(
                !press.exchangeHeldFluid(player, hand, Direction.UP) && press.amount(0) == 0,
                "Custom adapter bypassed disallowed face");
        test(
                press.exchangeHeldFluid(player, hand, Direction.EAST)
                        && press.amount(0) == 250
                        && player.getItemInHand(hand).is(Items.SPONGE),
                "Custom adapter water input");
        test(press.put(0, WorkshopPlatform.itemStack("cvera:grape", 2)).isEmpty(), "Juicer input");
        charge(press, 1280);
        run(level, press, 1, 80);
        test(
                press.amount(1) == 250
                        && press.exchangeHeldFluid(player, hand, Direction.WEST)
                        && press.amount(1) == 0
                        && player.getItemInHand(hand).is(Items.PURPLE_DYE),
                "Custom adapter grape output");
        var pages = RecipePages.active();
        var catalog = Catalogs.active();
        test(
                pages.stream().filter(p -> p.machine().equals("rectifier")).count()
                        == catalog.wines().size(),
                "Missing rectification recipes");
        test(
                pages.stream()
                        .filter(p -> p.machine().equals("can_shaper"))
                        .anyMatch(p -> p.inputs().get(0).ids().contains("mhera:tin_casing")),
                "Missing casing tag");
        test(
                pages.stream()
                        .filter(p -> p.key().equals("food/" + fluid))
                        .anyMatch(
                                p ->
                                        p.inputs().get(0).count() == 2
                                                && p.fills().get(0).amountMb() == 250),
                "Invalid grape viewer cost");
        test(
                pages.stream().map(p -> p.machine() + "/" + p.key()).distinct().count()
                        == pages.size(),
                "Duplicate recipe index keys");
        LogUtils.getLogger()
                .info(
                        "CVERA ADAPTER OK custom fill and drain, blocked face, {} indexed recipes",
                        pages.size());
    }
}
