package com.cultivera.cvera.agriculture;

import com.cultivera.cvera.Content;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;

/** Appends five deterministic offers after vanilla has sampled its own apprentice trade pool. */
public final class FarmTrades {
    private static final List<String> SEEDS =
            List.of("grape_seeds", "hops_rhizome", "flax_seeds", "sorghum", "corn_kernels");

    private FarmTrades() {}

    /** Called before the trading screen opens. Existing higher-level villagers remain untouched. */
    public static void visit(Villager farmer) {
        if (!(farmer.level() instanceof ServerLevel)
                || farmer.isBaby()
                || !farmer.getVillagerData().profession().is(VillagerProfession.FARMER)
                || farmer.getVillagerData().level() != 2
                || farmer.getPersistentData().getBooleanOr("cvera_seed_offers", false)
                || !TradePlatform.enabled()) return;
        var offers = farmer.getOffers();
        for (String seed : SEEDS) {
            var item = Content.item(seed);
            if (offers.stream().noneMatch(o -> o.getResult().is(item)))
                offers.add(TradePlatform.offer(new ItemStack(item, 2)));
        }
        farmer.getPersistentData().putBoolean("cvera_seed_offers", true);
    }
}
