package com.gielinorbriefing;

import lombok.Value;

@Value
public class MarketMover
{
    int itemId;
    String name;
    long currentPrice;
    long referencePrice;
    long volume;
    long gpChange;
    double percentChange;
}

