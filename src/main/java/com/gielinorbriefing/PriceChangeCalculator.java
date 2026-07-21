package com.gielinorbriefing;

final class PriceChangeCalculator
{
    private PriceChangeCalculator()
    {
    }

    static double percentChange(long current, long reference)
    {
        if (reference <= 0)
        {
            return 0;
        }

        return ((double) current - reference) * 100.0 / reference;
    }

    static long representativePrice(Long averageHigh, Long averageLow)
    {
        if (averageHigh == null || averageHigh <= 0)
        {
            return averageLow == null ? 0 : Math.max(0, averageLow);
        }
        if (averageLow == null || averageLow <= 0)
        {
            return averageHigh;
        }
        return Math.round((averageHigh + averageLow) / 2.0);
    }
}
