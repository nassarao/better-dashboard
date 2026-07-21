package com.gielinorbriefing;

import java.util.Arrays;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class DashboardWidgetTypeTest
{
    @Test
    public void shipsFifteenWidgetsWithEightVisibleByDefault()
    {
        assertEquals(15, DashboardWidgetType.values().length);
        assertEquals(8, Arrays.stream(DashboardWidgetType.values())
            .filter(DashboardWidgetType::isDefaultVisible)
            .count());
    }

    @Test
    public void formatsDashboardGpValues()
    {
        assertEquals("999", DashboardDataService.formatGp(999));
        assertEquals("1.5k", DashboardDataService.formatGp(1_500));
        assertEquals("2.5m", DashboardDataService.formatGp(2_500_000));
        assertEquals("1.25b", DashboardDataService.formatGp(1_250_000_000L));
    }

    @Test
    public void createsNonPersistentDemoBankHistory()
    {
        BankHistoryStore.BankHistory demo = DashboardDataService.demoBankHistory(2_000_000L);
        assertEquals(21, demo.getSamples().size());
        assertEquals(382_200_000L, demo.getSamples().get(0).getValue());
        assertEquals(428_600_000L, demo.getSamples().get(20).getValue());
        assertEquals(2_000_000L, demo.getHoldingsSyncedAt());
    }

    @Test
    public void combinesCoinsAndPlatinumTokens()
    {
        assertEquals(12_500_000L, DashboardDataService.liquidTotal(2_500_000L, 10_000L));
    }
}
