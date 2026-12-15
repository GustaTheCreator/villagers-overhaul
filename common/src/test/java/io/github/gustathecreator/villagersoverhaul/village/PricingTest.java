package io.github.gustathecreator.villagersoverhaul.village;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PricingTest {
    @Test
    void reputationFromDonations() {
        assertEquals(0, Pricing.reputation(7, 0));
        assertEquals(3, Pricing.reputation(24, 0));
    }

    @Test
    void discountGrowsAndCaps() {
        assertEquals(0, Pricing.diff(20, 5, false));
        assertEquals(-2, Pricing.diff(20, 100, false)); // 10 %
        assertEquals(-5, Pricing.diff(20, 100000, false)); // capped at 25 %
    }

    @Test
    void harmingVillagersLowersReputationAndRaisesPrices() {
        assertEquals(-7, Pricing.reputation(24, 10));
        assertEquals(2, Pricing.diff(20, -100, false)); // 10 % surcharge
    }

    @Test
    void scarceFoodCostsMore() {
        assertEquals(1, Pricing.diff(2, 0, true));
        assertEquals(5, Pricing.diff(20, 0, true));
        assertEquals(0, Pricing.diff(20, 0, false));
    }
}
