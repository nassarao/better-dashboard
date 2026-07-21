package com.gielinorbriefing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DashboardLayoutTest
{
    @Test
    public void supportsVisibilitySpanAndReordering()
    {
        Map<DashboardWidgetType, Integer> spans = new EnumMap<>(DashboardWidgetType.class);
        DashboardLayoutStore.Layout layout = new DashboardLayoutStore.Layout(
            new ArrayList<>(Arrays.asList(DashboardWidgetType.BANK_HISTORY,
                DashboardWidgetType.NEWS, DashboardWidgetType.SLAYER)),
            EnumSet.of(DashboardWidgetType.BANK_HISTORY, DashboardWidgetType.NEWS), spans);

        assertFalse(layout.isVisible(DashboardWidgetType.SLAYER));
        layout.toggle(DashboardWidgetType.SLAYER);
        assertTrue(layout.isVisible(DashboardWidgetType.SLAYER));

        assertEquals(1, layout.span(DashboardWidgetType.BANK_HISTORY));
        layout.toggleSpan(DashboardWidgetType.BANK_HISTORY);
        assertEquals(2, layout.span(DashboardWidgetType.BANK_HISTORY));
        layout.toggleSpan(DashboardWidgetType.BANK_HISTORY);
        assertEquals(3, layout.span(DashboardWidgetType.BANK_HISTORY));
        layout.toggleSpan(DashboardWidgetType.BANK_HISTORY);
        assertEquals(1, layout.span(DashboardWidgetType.BANK_HISTORY));

        layout.move(DashboardWidgetType.SLAYER, DashboardWidgetType.BANK_HISTORY, false);
        assertEquals(DashboardWidgetType.SLAYER, layout.getOrder().get(0));

        layout.move(DashboardWidgetType.SLAYER, DashboardWidgetType.NEWS, true);
        assertEquals(DashboardWidgetType.SLAYER, layout.getOrder().get(2));
    }
}
