package com.gielinorbriefing;

import java.util.Collections;
import java.util.List;
import lombok.Value;

@Value
public class MarketPulse
{
    public static final MarketPulse EMPTY = new MarketPulse(0, 0, 0, 0, 0,
        Collections.emptyList());

    double indexChange;
    int rising;
    int falling;
    int flat;
    int sampleSize;
    List<Double> history;

    MarketPulse withHistory(List<Double> values)
    {
        return new MarketPulse(indexChange, rising, falling, flat, sampleSize, values);
    }
}

