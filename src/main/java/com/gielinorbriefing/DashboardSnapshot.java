package com.gielinorbriefing;

import java.time.Instant;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.Value;

@Value
class DashboardSnapshot
{
    Map<DashboardWidgetType, List<String>> lines;
    Map<DashboardWidgetType, List<Integer>> itemIds;
    BankHistoryStore.BankHistory bankHistory;
    Instant updatedAt;
    boolean loading;

    static DashboardSnapshot empty()
    {
        return new DashboardSnapshot(Collections.unmodifiableMap(
            new EnumMap<>(DashboardWidgetType.class)), Collections.unmodifiableMap(
            new EnumMap<>(DashboardWidgetType.class)), BankHistoryStore.BankHistory.empty(),
            null, true);
    }
}
