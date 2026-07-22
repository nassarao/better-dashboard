package com.gielinorbriefing;

import net.runelite.api.Skill;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;

@ConfigGroup(GielinorBriefingConfig.GROUP)
public interface GielinorBriefingConfig extends Config
{
    String GROUP = "gielinordashboard";

    @ConfigSection(name = "Dashboard", description = "Dashboard appearance and behavior", position = 0)
    String dashboardSection = "dashboard";

    @ConfigSection(name = "Market", description = "Grand Exchange filters and watchlist", position = 2)
    String marketSection = "market";

    @ConfigSection(name = "Cards", description = "Choose which cards appear on the dashboard",
        position = 1)
    String cardsSection = "cards";

    @ConfigSection(name = "Goals", description = "Pinned goals and recurring activities", position = 3)
    String goalsSection = "goals";

    @ConfigSection(name = "Farm runs", description = "Patch categories shown by the Farm Runs card",
        position = 4)
    String farmRunsSection = "farmRuns";

    @ConfigSection(name = "Data", description = "Refresh and local history controls", position = 5,
        closedByDefault = true)
    String dataSection = "data";

    @ConfigItem(keyName = "dashboardTheme", name = "Color scheme",
        description = "Color palette used by the dashboard and launcher",
        section = dashboardSection, position = 0)
    default DashboardTheme dashboardTheme()
    {
        return DashboardTheme.GIELINOR;
    }

    @Range(min = 65, max = 95)
    @ConfigItem(keyName = "dashboardScale", name = "Dashboard size",
        description = "Percentage of the game canvas used by the dashboard",
        section = dashboardSection, position = 1)
    default int dashboardScale()
    {
        return 82;
    }

    @Range(min = 60, max = 100)
    @ConfigItem(keyName = "dashboardOpacity", name = "Dashboard opacity",
        description = "Opacity of the dashboard and all card surfaces",
        section = dashboardSection, position = 2)
    default int dashboardOpacity()
    {
        return 94;
    }

    @Range(min = 1, max = 3)
    @ConfigItem(keyName = "dashboardColumns", name = "Cards per row",
        description = "Maximum number of separate dashboard cards shown on each row",
        section = dashboardSection, position = 3)
    default int dashboardColumns()
    {
        return 3;
    }

    @ConfigItem(keyName = "demoBankHistory", name = "Demo bank history",
        description = "Show a simulated value trend until real bank samples are recorded",
        section = dashboardSection, position = 4)
    default boolean demoBankHistory()
    {
        return true;
    }

    @ConfigItem(keyName = "showCardBankHistory", name = "Bank value history",
        description = "Show the Bank Value History card", section = cardsSection, position = 0)
    default boolean showCardBankHistory() { return true; }

    @ConfigItem(keyName = "showCardBankMovers", name = "Bank portfolio movers",
        description = "Show the Bank Portfolio Movers card", section = cardsSection, position = 1)
    default boolean showCardBankMovers() { return false; }

    @ConfigItem(keyName = "showCardGeMarket", name = "GE market and watchlist",
        description = "Show the GE Market and Watchlist card", section = cardsSection, position = 2)
    default boolean showCardGeMarket() { return true; }

    @ConfigItem(keyName = "showCardGeOffers", name = "Active GE offers",
        description = "Show the Active GE Offers card", section = cardsSection, position = 3)
    default boolean showCardGeOffers() { return false; }

    @ConfigItem(keyName = "showCardNews", name = "Old School news",
        description = "Show the Old School News card", section = cardsSection, position = 4)
    default boolean showCardNews() { return true; }

    @ConfigItem(keyName = "showCardSlayer", name = "Slayer task and guide",
        description = "Show the Slayer Task and Wiki Guide card", section = cardsSection, position = 5)
    default boolean showCardSlayer() { return true; }

    @ConfigItem(keyName = "showCardFarmRuns", name = "Farm runs",
        description = "Show the Farm Runs card", section = cardsSection, position = 6)
    default boolean showCardFarmRuns() { return true; }

    @ConfigItem(keyName = "showCardBirdHouses", name = "Bird houses",
        description = "Show the Bird Houses card", section = cardsSection, position = 7)
    default boolean showCardBirdHouses() { return true; }

    @ConfigItem(keyName = "showCardXpGoals", name = "XP and skill goals",
        description = "Show the XP and Skill Goals card", section = cardsSection, position = 8)
    default boolean showCardXpGoals() { return true; }

    @ConfigItem(keyName = "showCardRecentLoot", name = "Recent loot",
        description = "Show the Recent Loot card", section = cardsSection, position = 9)
    default boolean showCardRecentLoot() { return false; }

    @ConfigItem(keyName = "showCardBossProgress", name = "Boss and raid progress",
        description = "Show the Boss and Raid Progress card", section = cardsSection, position = 10)
    default boolean showCardBossProgress() { return false; }

    @ConfigItem(keyName = "showCardQuestDiary", name = "Quest and diary progress",
        description = "Show the Quest and Diary Progress card", section = cardsSection, position = 11)
    default boolean showCardQuestDiary() { return false; }

    @ConfigItem(keyName = "showCardCollectionClues", name = "Collection log and clues",
        description = "Show the Collection Log and Clues card", section = cardsSection, position = 12)
    default boolean showCardCollectionClues() { return false; }

    @ConfigItem(keyName = "showCardTimers", name = "Timers and cooldowns",
        description = "Show the Timers and Cooldowns card", section = cardsSection, position = 13)
    default boolean showCardTimers() { return false; }

    @ConfigItem(keyName = "showCardDailies", name = "Dailies and weeklies",
        description = "Show the Dailies and Weeklies card", section = cardsSection, position = 14)
    default boolean showCardDailies() { return true; }

    @ConfigItem(keyName = "watchlist", name = "Watchlist",
        description = "Comma-separated item names or IDs", section = marketSection, position = 0)
    default String watchlist()
    {
        return "Old school bond, Twisted bow, Dragon claws";
    }

    @Range(min = 1, max = 50)
    @ConfigItem(keyName = "minimumPercent", name = "Minimum change %",
        description = "Minimum absolute movement against the 24-hour price",
        section = marketSection, position = 1)
    default int minimumPercent()
    {
        return 5;
    }

    @Range(min = 0, max = 10_000_000)
    @ConfigItem(keyName = "minimumGpChange", name = "Minimum GP change",
        description = "Minimum absolute unit-price movement",
        section = marketSection, position = 2)
    default int minimumGpChange()
    {
        return 10_000;
    }

    @Range(min = 0, max = 1_000_000)
    @ConfigItem(keyName = "minimumDailyVolume", name = "Minimum daily volume",
        description = "Liquidity filter for the broad market index",
        section = marketSection, position = 3)
    default int minimumDailyVolume()
    {
        return 100;
    }

    @Range(min = 0, max = 1_000_000_000)
    @ConfigItem(keyName = "minimumValuableItemPrice", name = "Minimum valuable item price",
        description = "Only show automatic GE swings for items worth at least this much",
        section = marketSection, position = 4)
    default int minimumValuableItemPrice()
    {
        return 5_000_000;
    }

    @Range(min = 0, max = 100_000_000)
    @ConfigItem(keyName = "minimumValuableSwing", name = "Minimum valuable-item swing",
        description = "Show expensive items moving by at least this much even below the percent threshold",
        section = marketSection, position = 5)
    default int minimumValuableSwing()
    {
        return 500_000;
    }

    @Range(min = 0, max = 10_000)
    @ConfigItem(keyName = "minimumValuableVolume", name = "Minimum valuable-item volume",
        description = "Daily trades required for automatic expensive-item swings",
        section = marketSection, position = 6)
    default int minimumValuableVolume()
    {
        return 3;
    }

    @Range(min = 4, max = 50)
    @ConfigItem(keyName = "marketMoverCount", name = "Number of valuable movers",
        description = "Total expensive-item swings loaded across GE Market Watch pages",
        section = marketSection, position = 7)
    default int marketMoverCount()
    {
        return 20;
    }

    @ConfigItem(keyName = "pinnedSkill", name = "Pinned skill",
        description = "Skill summarized by the XP widget", section = goalsSection, position = 0)
    default Skill pinnedSkill()
    {
        return Skill.SLAYER;
    }

    @ConfigItem(keyName = "favoriteBosses", name = "Favorite bosses",
        description = "Bosses or raids to display, separated by commas",
        section = goalsSection, position = 1)
    default String favoriteBosses()
    {
        return "Vorkath, Corrupted Gauntlet, Tombs of Amascut";
    }

    @ConfigItem(keyName = "dailyActivities", name = "Recurring activities",
        description = "Dashboard checklist entries separated by commas",
        section = goalsSection, position = 2)
    default String dailyActivities()
    {
        return "Battlestaves, Herb boxes, Sand, Kingdom approval, Tears of Guthix";
    }

    @ConfigItem(keyName = "farmHerbs", name = "Herb patches",
        description = "Show individual herb patches", section = farmRunsSection, position = 0)
    default boolean farmHerbs()
    {
        return true;
    }

    @ConfigItem(keyName = "farmTrees", name = "Tree patches",
        description = "Show individual tree patches", section = farmRunsSection, position = 1)
    default boolean farmTrees()
    {
        return true;
    }

    @ConfigItem(keyName = "farmFruitTrees", name = "Fruit tree patches",
        description = "Show individual fruit tree patches", section = farmRunsSection, position = 2)
    default boolean farmFruitTrees()
    {
        return true;
    }

    @ConfigItem(keyName = "farmFlowers", name = "Flower patches",
        description = "Show individual flower patches", section = farmRunsSection, position = 3)
    default boolean farmFlowers()
    {
        return true;
    }

    @ConfigItem(keyName = "farmHops", name = "Hops patches",
        description = "Show individual hops patches", section = farmRunsSection, position = 4)
    default boolean farmHops()
    {
        return true;
    }

    @ConfigItem(keyName = "farmBushes", name = "Bush patches",
        description = "Show individual bush patches", section = farmRunsSection, position = 5)
    default boolean farmBushes()
    {
        return true;
    }

    @ConfigItem(keyName = "farmGrapes", name = "Grape patches",
        description = "Show individual grape patches", section = farmRunsSection, position = 6)
    default boolean farmGrapes()
    {
        return true;
    }

    @ConfigItem(keyName = "farmAllotments", name = "Allotment patches",
        description = "Show individual allotment patches", section = farmRunsSection, position = 7)
    default boolean farmAllotments()
    {
        return false;
    }

    @ConfigItem(keyName = "farmSpecial", name = "Special patches",
        description = "Show hardwood, seaweed, cactus, Hespori, and other special patches",
        section = farmRunsSection, position = 8)
    default boolean farmSpecial()
    {
        return false;
    }

    @ConfigItem(keyName = "farmUnknown", name = "Never-visited patches",
        description = "Include patches RuneLite has not observed yet",
        section = farmRunsSection, position = 9)
    default boolean farmUnknown()
    {
        return false;
    }

    @Range(min = 1, max = 60)
    @ConfigItem(keyName = "refreshMinutes", name = "Refresh interval",
        description = "Minutes between news and market refreshes", section = dataSection, position = 0)
    default int refreshMinutes()
    {
        return 10;
    }

    @ConfigItem(keyName = "clearBankHistory", name = "Clear bank history",
        description = "Permanently remove locally stored bank-value samples",
        section = dataSection, position = 1)
    default boolean clearBankHistory()
    {
        return false;
    }

    @ConfigItem(keyName = "widgetOrder", name = "Widget order", description = "Internal layout data",
        hidden = true, section = dataSection, position = 10)
    default String widgetOrder()
    {
        return "";
    }

    @ConfigItem(keyName = "visibleWidgets", name = "Visible widgets",
        description = "Internal layout data", hidden = true, section = dataSection, position = 11)
    default String visibleWidgets()
    {
        return "";
    }

    @ConfigItem(keyName = "widgetSpans", name = "Widget spans", description = "Internal layout data",
        hidden = true, section = dataSection, position = 12)
    default String widgetSpans()
    {
        return "";
    }

    @ConfigItem(keyName = "bankSnapshot", name = "Bank snapshot", description = "Internal holdings data",
        hidden = true, section = dataSection, position = 13)
    default String bankSnapshot()
    {
        return "";
    }

    @ConfigItem(keyName = "marketHistory", name = "Market history", description = "Internal market data",
        hidden = true, section = dataSection, position = 14)
    default String marketHistory()
    {
        return "";
    }
}
