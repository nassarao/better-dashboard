package com.gielinorbriefing;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class MarketMoverRankingTest
{
    @Test
    public void ranksValuableMoversByAbsoluteGpSwing()
    {
        MarketMover smallPercentBigGp = new MarketMover(
            1, "Expensive armour", 110_000_000L, 100_000_000L, 10, 10_000_000L, 10.0);
        MarketMover bigPercentSmallGp = new MarketMover(
            2, "Cheaper item", 3_000_000L, 2_000_000L, 1000, 1_000_000L, 50.0);
        MarketMover falling = new MarketMover(
            3, "Falling weapon", 40_000_000L, 46_000_000L, 12, -6_000_000L, -13.0);
        BriefingSnapshot snapshot = new BriefingSnapshot(Collections.emptyList(),
            Arrays.asList(smallPercentBigGp, bigPercentSmallGp),
            Collections.singletonList(falling), Collections.emptyList(), MarketPulse.EMPTY,
            Collections.emptyList(), Instant.now(), false);

        List<MarketMover> ranked = DashboardDataService.rankedMarketMovers(snapshot, 3);

        assertEquals("Expensive armour", ranked.get(0).getName());
        assertEquals("Falling weapon", ranked.get(1).getName());
        assertEquals("Cheaper item", ranked.get(2).getName());
    }
}
