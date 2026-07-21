package com.gielinorbriefing;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum DashboardCard
{
    NEWS("Latest News"),
    GE_MOVERS("GE Movers"),
    BANK_IMPACT("My Bank Impact"),
    MARKET_INDEX("Market Index"),
    ECONOMY_BREADTH("Economy Breadth"),
    WATCHLIST("Watchlist"),
    EMPTY("Empty");

    private final String label;

    @Override
    public String toString()
    {
        return label;
    }
}

