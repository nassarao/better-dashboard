package com.gielinorbriefing;

import static org.junit.Assert.assertEquals;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import org.junit.Test;

public class DailyTaskTrackerTest
{
    @Test
    public void tracksBattlestavesFromRuneLiteVarbits()
    {
        Values values = new Values().varbit(4479, 1).varbit(4539, 0);
        assertEquals(DailyTaskTracker.Status.READY, values.status("Battlestaves"));
        values.varbit(4539, 1);
        assertEquals(DailyTaskTracker.Status.COMPLETE, values.status("Zaff battlestaves"));
    }

    @Test
    public void identifiesLockedAndManualActivities()
    {
        Values values = new Values();
        assertEquals(DailyTaskTracker.Status.UNAVAILABLE, values.status("Battlestaves"));
        assertEquals(DailyTaskTracker.Status.MANUAL, values.status("Kingdom approval"));
    }

    @Test
    public void tracksHerbBoxAllowance()
    {
        Values values = new Values().varp(1060, 10_000).varbit(3961, 14);
        assertEquals(DailyTaskTracker.Status.READY, values.status("Herb boxes"));
        values.varbit(3961, 15);
        assertEquals(DailyTaskTracker.Status.COMPLETE, values.status("Herb boxes"));
    }

    @Test
    public void requiresLoginForAutomaticActivities()
    {
        IntUnaryOperator zero = ignored -> 0;
        assertEquals(DailyTaskTracker.Status.UNKNOWN,
            DailyTaskTracker.evaluate("Sand", false, zero, zero));
    }

    private static final class Values
    {
        private final Map<Integer, Integer> varbits = new HashMap<>();
        private final Map<Integer, Integer> varps = new HashMap<>();

        Values varbit(int id, int value)
        {
            varbits.put(id, value);
            return this;
        }

        Values varp(int id, int value)
        {
            varps.put(id, value);
            return this;
        }

        DailyTaskTracker.Status status(String activity)
        {
            return DailyTaskTracker.evaluate(activity, true,
                id -> varbits.getOrDefault(id, 0), id -> varps.getOrDefault(id, 0));
        }
    }
}
