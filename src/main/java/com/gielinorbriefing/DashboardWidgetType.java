package com.gielinorbriefing;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum DashboardWidgetType
{
    BANK_HISTORY("Bank Value History", true, 1),
    BANK_MOVERS("Bank Portfolio Movers", false, 1),
    GE_MARKET("GE Market & Watchlist", true, 1),
    GE_OFFERS("Active GE Offers", false, 1),
    NEWS("Old School News", true, 1),
    SLAYER("Slayer Task & Wiki Guide", true, 1),
    FARM_RUNS("Farm Runs · Patch Status", true, 1),
    BIRD_HOUSES("Bird Houses", true, 1),
    XP_GOALS("XP & Skill Goals", true, 1),
    RECENT_LOOT("Recent Loot", false, 1),
    BOSS_PROGRESS("Boss & Raid Progress", false, 1),
    QUEST_DIARY("Quest & Diary Progress", false, 1),
    COLLECTION_CLUES("Collection Log & Clues", false, 1),
    TIMERS("Timers & Cooldowns", false, 1),
    DAILIES("Dailies & Weeklies", true, 1);

    private final String title;
    private final boolean defaultVisible;
    private final int defaultSpan;
}
