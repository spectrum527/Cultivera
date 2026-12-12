package com.cultivera.cvera.integration.machinera;

import com.cultivera.cvera.api.ContainerAdapter;
import com.cultivera.cvera.api.ContainerAdapter.Transfer;
import com.cultivera.cvera.api.RegistrationContext;
import com.cultivera.cvera.catalog.Catalogs;
import com.machinera.mhera.world.MachineAutomation;
import com.mojang.logging.LogUtils;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Stateful addon containers at Cultivera tank faces. Register an {@link ItemAdapter} via {@link
 * RegistrationContext#container} under each exact item ID that the adapter can read. Empty and
 * filled items with different IDs need two registrations. The handler receives a copy of one item
 * and returns a single replacement, including any retained data. It must not mutate game state.
 * Simulations can run more than once.
 *
 * <p>Ordinary glass bottles and catalog-defined packaging are handled by Machinera's fixed recipes.
 * This service does not grant a global fluid capability or a custom crafting route. Use the native
 * item fluid capability for a stateful container that also runs in Machinera.
 */
public final class ContainerTransfers {
    /**
     * Typed marker preventing adapters for other representations from being called with a stack.
     */
    public interface ItemAdapter extends ContainerAdapter<ItemStack> {}

    private ContainerTransfers() {}

    /** Simulates receiving a particular fluid. No inventory or tank is modified. */
    public static Optional<Transfer<ItemStack>> fill(
            ItemStack source, String fluid, int availableMb) {
        if (!knownFluid(fluid)) return Optional.empty();
        return plan(source, fluid, availableMb);
    }

    /** Simulates releasing liquid into a tank with the given free volume. */
    public static Optional<Transfer<ItemStack>> drain(ItemStack source, int freeMb) {
        return plan(source, null, freeMb);
    }

    private static boolean knownFluid(String key) {
        return key != null
                && !key.equals("minecraft:empty")
                && ResourceLocation.tryParse(key) != null
                && Catalogs.registry().fluid(key);
    }

    static boolean applicable(ItemStack stack) {
        if (stack.isEmpty() || Catalogs.extensions().containers().isEmpty()) return false;
        String id = MachineAutomation.id(stack);
        if (!(Catalogs.extensions().containers().get(id) instanceof ItemAdapter)) return false;
        var packaging = Catalogs.active().containers();
        return !id.equals("minecraft:glass_bottle")
                && !id.equals("minecraft:bowl")
                && !packaging.containsKey(id)
                && packaging.values().stream().noneMatch(c -> c.empty().equals(id));
    }

    private static Optional<Transfer<ItemStack>> plan(ItemStack source, String wanted, int limit) {
        if (limit <= 0 || !applicable(source)) return Optional.empty();
        String id = MachineAutomation.id(source);
        ItemAdapter adapter = (ItemAdapter) Catalogs.extensions().containers().get(id);
        var single = source.copy();
        single.setCount(1);
        try {
            var answer =
                    wanted == null
                            ? adapter.drain(single.copy(), limit)
                            : adapter.fill(single.copy(), wanted, limit);
            if (answer.isEmpty()) return Optional.empty();
            var result = answer.get();
            var replacement = result.replacement();
            if (replacement.isEmpty()
                    || replacement.getCount() != 1
                    || result.amountMb() > limit
                    || !knownFluid(result.fluid())
                    || wanted != null && !wanted.equals(result.fluid())
                    || ContainerBridge.same(single, replacement)
                    || !Catalogs.registry().item(MachineAutomation.id(replacement)))
                return Optional.empty();
            return Optional.of(
                    new Transfer<>(replacement.copy(), result.fluid(), result.amountMb()));
        } catch (RuntimeException | LinkageError error) {
            LogUtils.getLogger().warn("Ignored failed container adapter for {}", id, error);
            return Optional.empty();
        }
    }

    static void replaceHeld(Player player, InteractionHand hand, ItemStack next) {
        var held = player.getItemInHand(hand);
        if (held.getCount() == 1) player.setItemInHand(hand, next);
        else {
            held.shrink(1);
            if (!player.getInventory().add(next)) player.drop(next, false);
        }
    }
}
