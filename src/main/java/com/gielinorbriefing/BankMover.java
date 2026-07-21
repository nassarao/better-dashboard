package com.gielinorbriefing;

import lombok.Value;

@Value
public class BankMover
{
    int itemId;
    String name;
    long quantity;
    long currentPrice;
    long unitGpChange;
    long totalGpChange;
    double percentChange;
}

