package com.gielinorbriefing;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum DashboardLayout
{
    BALANCED("Balanced", 64),
    NEWS_FOCUSED("News focused", 72),
    MARKET_FOCUSED("Market focused", 48),
    PERSONAL_FOCUSED("Personal focused", 54);

    private final String label;
    private final int primaryColumnPercent;

    @Override
    public String toString()
    {
        return label;
    }
}
