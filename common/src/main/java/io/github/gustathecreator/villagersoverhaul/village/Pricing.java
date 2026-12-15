package io.github.gustathecreator.villagersoverhaul.village;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.trading.MerchantOffer;

/** Trade prices follow the village: a reputation discount, and food costs more while the village is short of food. */
public final class Pricing {
    public static final int DONATED_PER_REPUTATION = 8;
    public static final int MAX_DISCOUNT_PERCENT = 25;

    private Pricing() {}

    public static final int HIT_PENALTY = 1;
    public static final int KILL_PENALTY = 10;

    /** Donations raise reputation, harming villagers lowers it; it can go negative. */
    public static int reputation(long donatedItems, long penalty) {
        return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, donatedItems / DONATED_PER_REPUTATION - penalty));
    }

    /** Change to the first cost of an offer: negative is cheaper. Good reputation discounts, bad reputation surcharges. Pure. */
    public static int diff(int baseCost, int reputation, boolean scarceFoodSale) {
        int percent = Math.max(-MAX_DISCOUNT_PERCENT, Math.min(reputation / 10, MAX_DISCOUNT_PERCENT)); // negative = surcharge
        int discount = baseCost * percent / 100;
        int surcharge = scarceFoodSale ? Math.max(1, baseCost / 4) : 0;
        return surcharge - discount;
    }

    /** Called when a player starts trading; vanilla resets special prices when the trade ends. */
    public static void apply(Villager v) {
        if (!(v.level() instanceof ServerLevel level)) {
            return;
        }
        var reg = VillageRegistry.get(level);
        var village = reg.villageAt(v.blockPosition(), VillageRegistry.VILLAGE_RADIUS);
        if (village == null) {
            return;
        }
        int rep = reputation(reg.donated(village), reg.penalty(village));
        var stock = io.github.gustathecreator.villagersoverhaul.board.BoardStock.view(level, reg, village);
        boolean short_ = VillageNeeds.of(VillageStats.compute(level, village), stock).stream().anyMatch(n -> n.what().equals("food"));
        for (MerchantOffer offer : v.getOffers()) {
            boolean food = offer.getResult().has(net.minecraft.core.component.DataComponents.FOOD);
            int d = diff(offer.getBaseCostA().getCount(), rep, short_ && food);
            if (d != 0) {
                offer.addToSpecialPriceDiff(d);
            }
        }
    }
}
