package com.gielinorbriefing;

import java.util.Locale;
import java.util.function.IntUnaryOperator;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameState;

/** Reads the same game values as RuneLite's built-in Daily Task Indicators plugin. */
@Singleton
class DailyTaskTracker
{
    private final Client client;

    @Inject
    DailyTaskTracker(Client client)
    {
        this.client = client;
    }

    Status status(String activity)
    {
        return evaluate(activity, client.getGameState() == GameState.LOGGED_IN,
            client::getVarbitValue, client::getVarpValue);
    }

    boolean isAutoTracked(String activity)
    {
        return rule(activity) != Rule.MANUAL;
    }

    static Status evaluate(String activity, boolean loggedIn, IntUnaryOperator varbit,
        IntUnaryOperator varp)
    {
        Rule rule = rule(activity);
        if (rule == Rule.MANUAL)
        {
            return Status.MANUAL;
        }
        if (!loggedIn)
        {
            return Status.UNKNOWN;
        }

        switch (rule)
        {
            case BATTLESTAVES:
                return claimed(varbit, 4479, 4539);
            case ESSENCE:
                return claimed(varbit, 4459, 4547);
            case RUNES:
                return claimed(varbit, 4466, 4540);
            case FLAX:
                return claimed(varbit, 4475, 4559);
            case ARROWS:
                return claimed(varbit, 4471, 4563);
            case DYNAMITE:
                return claimed(varbit, 7926, 7939);
            case HERB_BOXES:
                if (varbit.applyAsInt(1777) != 0 || varp.applyAsInt(1060) < 9_500)
                {
                    return Status.UNAVAILABLE;
                }
                return varbit.applyAsInt(3961) < 15 ? Status.READY : Status.COMPLETE;
            case SAND:
                if (varbit.applyAsInt(1777) == 2 || varbit.applyAsInt(1527) < 160)
                {
                    return Status.UNAVAILABLE;
                }
                return varbit.applyAsInt(4549) == 0 ? Status.READY : Status.COMPLETE;
            case BONEMEAL:
                if (varbit.applyAsInt(4488) != 1)
                {
                    return Status.UNAVAILABLE;
                }
                int allowance = 13;
                if (varbit.applyAsInt(4489) == 1)
                {
                    allowance += 13;
                    if (varbit.applyAsInt(4490) == 1)
                    {
                        allowance += 13;
                    }
                }
                return varbit.applyAsInt(4543) < allowance ? Status.READY : Status.COMPLETE;
            default:
                return Status.MANUAL;
        }
    }

    private static Status claimed(IntUnaryOperator varbit, int unlockVarbit, int claimVarbit)
    {
        if (varbit.applyAsInt(unlockVarbit) != 1)
        {
            return Status.UNAVAILABLE;
        }
        return varbit.applyAsInt(claimVarbit) == 0 ? Status.READY : Status.COMPLETE;
    }

    private static Rule rule(String activity)
    {
        String name = activity == null ? "" : activity.toLowerCase(Locale.ENGLISH);
        if (name.contains("battlestaff") || name.contains("battlestav") || name.contains("zaff"))
        {
            return Rule.BATTLESTAVES;
        }
        if (name.contains("herb box") || name.contains("nmz"))
        {
            return Rule.HERB_BOXES;
        }
        if (name.contains("essence") || name.contains("cromperty"))
        {
            return Rule.ESSENCE;
        }
        if (name.contains("rune") || name.contains("lundail"))
        {
            return Rule.RUNES;
        }
        if (name.contains("sand") || name.contains("bert"))
        {
            return Rule.SAND;
        }
        if (name.contains("flax") || name.contains("bowstring"))
        {
            return Rule.FLAX;
        }
        if (name.contains("arrow") || name.contains("rantz"))
        {
            return Rule.ARROWS;
        }
        if (name.contains("bonemeal") || name.contains("slime") || name.contains("robin"))
        {
            return Rule.BONEMEAL;
        }
        if (name.contains("dynamite") || name.contains("thirus"))
        {
            return Rule.DYNAMITE;
        }
        return Rule.MANUAL;
    }

    enum Status
    {
        READY,
        COMPLETE,
        UNAVAILABLE,
        UNKNOWN,
        MANUAL
    }

    private enum Rule
    {
        BATTLESTAVES,
        HERB_BOXES,
        ESSENCE,
        RUNES,
        SAND,
        FLAX,
        ARROWS,
        BONEMEAL,
        DYNAMITE,
        MANUAL
    }
}
