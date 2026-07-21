package com.gielinorbriefing;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PriceChangeCalculatorTest
{
    @Test
    public void calculatesPositiveAndNegativeChanges()
    {
        assertEquals(25.0, PriceChangeCalculator.percentChange(125, 100), 0.001);
        assertEquals(-25.0, PriceChangeCalculator.percentChange(75, 100), 0.001);
        assertEquals(0.0, PriceChangeCalculator.percentChange(100, 0), 0.001);
    }

    @Test
    public void choosesRepresentativePricesWithMissingSides()
    {
        assertEquals(105, PriceChangeCalculator.representativePrice(110L, 100L));
        assertEquals(110, PriceChangeCalculator.representativePrice(110L, null));
        assertEquals(100, PriceChangeCalculator.representativePrice(null, 100L));
        assertEquals(0, PriceChangeCalculator.representativePrice(null, null));
    }
}

