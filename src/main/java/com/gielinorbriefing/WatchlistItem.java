package com.gielinorbriefing;

import lombok.Value;

@Value
public class WatchlistItem
{
    int itemId;
    String name;
    long currentPrice;
    long gpChange;
    double percentChange;
}

