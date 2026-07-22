package com.gielinorbriefing;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.GrandExchangeOffer;
import net.runelite.api.GrandExchangeOfferState;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.game.ItemManager;
import net.runelite.client.util.LinkBrowser;

@Singleton
class DashboardDataService
{
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MMM d, h:mm a")
        .withZone(ZoneId.systemDefault());

    private final Client client;
    private final ItemManager itemManager;
    private final BriefingService briefingService;
    private final CorePluginBridge bridge;
    private final BankHistoryStore bankHistoryStore;
    private final BankPortfolioStore bankPortfolioStore;
    private final SessionLootStore lootStore;
    private final DailyChecklistStore dailyStore;
    private final DailyTaskTracker dailyTaskTracker;
    private final SlayerImageService slayerImageService;
    private final GielinorBriefingConfig config;

    private volatile DashboardSnapshot cached = DashboardSnapshot.empty();
    private volatile long cachedAt;

    @Inject
    DashboardDataService(Client client, ItemManager itemManager, BriefingService briefingService,
        CorePluginBridge bridge, BankHistoryStore bankHistoryStore,
        BankPortfolioStore bankPortfolioStore, SessionLootStore lootStore,
        DailyChecklistStore dailyStore, DailyTaskTracker dailyTaskTracker,
        SlayerImageService slayerImageService,
        GielinorBriefingConfig config)
    {
        this.client = client;
        this.itemManager = itemManager;
        this.briefingService = briefingService;
        this.bridge = bridge;
        this.bankHistoryStore = bankHistoryStore;
        this.bankPortfolioStore = bankPortfolioStore;
        this.lootStore = lootStore;
        this.dailyStore = dailyStore;
        this.dailyTaskTracker = dailyTaskTracker;
        this.slayerImageService = slayerImageService;
        this.config = config;
    }

    DashboardSnapshot snapshot()
    {
        long now = System.currentTimeMillis();
        if (now - cachedAt < 1000)
        {
            return cached;
        }
        synchronized (this)
        {
            if (now - cachedAt < 1000)
            {
                return cached;
            }
            cached = build();
            cachedAt = now;
            return cached;
        }
    }

    void bankSynchronized()
    {
        bankHistoryStore.record(true);
        invalidate();
    }

    void recordHourlyBankValue()
    {
        bankHistoryStore.record(false);
        invalidate();
    }

    void invalidate()
    {
        cachedAt = 0;
    }

    void refreshBriefing()
    {
        briefingService.refreshSoon();
        invalidate();
    }

    void toggleDaily(int index)
    {
        List<DailyChecklistStore.Entry> entries = dailyStore.entries();
        if (index < 0 || index >= entries.size()
            || dailyTaskTracker.isAutoTracked(entries.get(index).getName()))
        {
            return;
        }
        dailyStore.toggle(index);
        invalidate();
    }

    void openNews(int index)
    {
        List<NewsItem> news = briefingService.getSnapshot().getNews();
        if (index >= 0 && index < news.size() && news.get(index).getLink() != null)
        {
            LinkBrowser.browse(news.get(index).getLink());
        }
    }

    void openSlayerWiki()
    {
        LinkBrowser.browse(slayerImageService.getWikiUrl());
    }

    private DashboardSnapshot build()
    {
        BriefingSnapshot briefing = briefingService.getSnapshot();
        BankHistoryStore.BankHistory storedBankHistory = bankHistoryStore.read();
        Map<Integer, Long> bankHoldings = bankPortfolioStore.load();
        boolean demoBankHistory = storedBankHistory.getSamples().isEmpty()
            && config.demoBankHistory();
        BankHistoryStore.BankHistory bankHistory = demoBankHistory
            ? demoBankHistory(Instant.now().getEpochSecond()) : storedBankHistory;
        Map<DashboardWidgetType, List<String>> widgets =
            new EnumMap<>(DashboardWidgetType.class);
        Map<DashboardWidgetType, List<Integer>> itemIds =
            new EnumMap<>(DashboardWidgetType.class);

        widgets.put(DashboardWidgetType.BANK_HISTORY,
            bankHistoryLines(bankHistory, demoBankHistory, bankHoldings));
        widgets.put(DashboardWidgetType.BANK_MOVERS, bankMoverLines(briefing));
        widgets.put(DashboardWidgetType.GE_MARKET, marketLines(briefing));
        widgets.put(DashboardWidgetType.GE_OFFERS, offerLines());
        widgets.put(DashboardWidgetType.NEWS, newsLines(briefing));
        widgets.put(DashboardWidgetType.SLAYER, slayerLines());
        widgets.put(DashboardWidgetType.FARM_RUNS, bridge.farmingLines());
        widgets.put(DashboardWidgetType.BIRD_HOUSES, bridge.birdHouseLines());
        widgets.put(DashboardWidgetType.XP_GOALS, xpLines());
        widgets.put(DashboardWidgetType.RECENT_LOOT, lootLines());
        widgets.put(DashboardWidgetType.BOSS_PROGRESS, bossLines());
        widgets.put(DashboardWidgetType.QUEST_DIARY, questLines());
        widgets.put(DashboardWidgetType.COLLECTION_CLUES, collectionLines());
        widgets.put(DashboardWidgetType.TIMERS, bridge.timerLines());
        widgets.put(DashboardWidgetType.DAILIES, dailyLines());

        itemIds.put(DashboardWidgetType.BANK_MOVERS, snapshotBankMoverIds(briefing));
        itemIds.put(DashboardWidgetType.BANK_HISTORY,
            bankHistoryItemIds(bankHistory, demoBankHistory, bankHoldings));
        itemIds.put(DashboardWidgetType.GE_MARKET, snapshotMarketIds(briefing));
        itemIds.put(DashboardWidgetType.GE_OFFERS, offerItemIds());
        itemIds.put(DashboardWidgetType.RECENT_LOOT, lootItemIds());
        itemIds.put(DashboardWidgetType.SLAYER, slayerItemIds());

        return new DashboardSnapshot(Collections.unmodifiableMap(widgets),
            Collections.unmodifiableMap(itemIds), bankHistory,
            briefing.getUpdatedAt(), briefing.isLoading());
    }

    private List<String> slayerLines()
    {
        List<String> lines = new ArrayList<>(bridge.slayerLines());
        if (bridge.slayerTaskName() == null)
        {
            return lines;
        }
        List<SlayerImageService.Detail> details = slayerImageService.getDetails();
        if (details.isEmpty())
        {
            lines.add("Monster gear and drops are loading...");
        }
        else
        {
            for (SlayerImageService.Detail detail : details)
            {
                lines.add(detail.getText());
            }
        }
        return lines;
    }

    private List<Integer> slayerItemIds()
    {
        List<Integer> result = new ArrayList<>();
        result.add(0);
        result.add(0);
        for (SlayerImageService.Detail detail : slayerImageService.getDetails())
        {
            result.add(detail.getItemId());
        }
        return result;
    }

    private List<String> bankHistoryLines(BankHistoryStore.BankHistory history, boolean demo,
        Map<Integer, Long> holdings)
    {
        if (history.getSamples().isEmpty())
        {
            return lines("Open your bank to begin local value history.",
                "Holdings never leave this computer.");
        }
        BankHistoryStore.BankSample latest = history.getSamples()
            .get(history.getSamples().size() - 1);
        long first = history.getSamples().get(0).getValue();
        long change = latest.getValue() - first;
        int coverage = history.getTotalItems() == 0 ? 0
            : history.getPricedItems() * 100 / history.getTotalItems();
        if (demo)
        {
            return lines(formatGp(latest.getValue()) + " demo bank value",
                signedGp(change) + " across the demo period",
                "DEMO DATA · open your bank to replace it",
                history.getSamples().size() + " simulated daily samples");
        }
        long coins = holdings.getOrDefault(ItemID.COINS, 0L);
        long platinum = holdings.getOrDefault(ItemID.PLATINUM, 0L);
        long platinumGp = saturatingMultiply(platinum, 1_000L);
        long liquidTotal = liquidTotal(coins, platinum);
        List<String> result = new ArrayList<>();
        result.add(formatGp(latest.getValue()) + " total value");
        result.add("Cash stack " + formatGp(coins) + " GP");
        if (platinum > 0)
        {
            result.add("Platinum " + String.format("%,d", platinum) + " tokens = "
                + formatGp(platinumGp) + " GP");
        }
        result.add("Liquid total " + formatGp(liquidTotal) + " GP");
        result.add(signedGp(change) + " since tracking began · " + coverage + "% priced");
        return result;
    }

    private static List<Integer> bankHistoryItemIds(BankHistoryStore.BankHistory history,
        boolean demo, Map<Integer, Long> holdings)
    {
        if (demo || history.getSamples().isEmpty())
        {
            return Collections.emptyList();
        }
        List<Integer> result = new ArrayList<>();
        result.add(0);
        result.add(ItemID.COINS);
        if (holdings.getOrDefault(ItemID.PLATINUM, 0L) > 0)
        {
            result.add(ItemID.PLATINUM);
        }
        result.add(0);
        return result;
    }

    private static long saturatingMultiply(long left, long right)
    {
        try
        {
            return Math.multiplyExact(left, right);
        }
        catch (ArithmeticException ignored)
        {
            return Long.MAX_VALUE;
        }
    }

    static long liquidTotal(long coins, long platinumTokens)
    {
        return saturatingAdd(coins, saturatingMultiply(platinumTokens, 1_000L));
    }

    private static long saturatingAdd(long left, long right)
    {
        try
        {
            return Math.addExact(left, right);
        }
        catch (ArithmeticException ignored)
        {
            return Long.MAX_VALUE;
        }
    }

    static BankHistoryStore.BankHistory demoBankHistory(long now)
    {
        long day = 86_400L;
        long[] values = {
            382_200_000L, 385_900_000L, 381_700_000L, 389_400_000L, 393_100_000L,
            391_600_000L, 398_800_000L, 404_200_000L, 401_500_000L, 409_700_000L,
            407_900_000L, 415_400_000L, 419_800_000L, 417_200_000L, 423_600_000L,
            421_100_000L, 426_900_000L, 432_400_000L, 429_800_000L, 435_100_000L,
            428_600_000L
        };
        List<BankHistoryStore.BankSample> samples = new ArrayList<>();
        long start = now - (values.length - 1L) * day;
        for (int index = 0; index < values.length; index++)
        {
            samples.add(new BankHistoryStore.BankSample(start + index * day, values[index]));
        }
        return new BankHistoryStore.BankHistory(Collections.unmodifiableList(samples), now,
            742, 748);
    }

    private List<String> bankMoverLines(BriefingSnapshot snapshot)
    {
        if (snapshot.getBankMovers().isEmpty())
        {
            return lines("Open your bank and wait for a market refresh.");
        }
        List<String> lines = new ArrayList<>();
        for (BankMover mover : snapshot.getBankMovers())
        {
            lines.add(mover.getName() + "  " + signedGp(mover.getTotalGpChange())
                + "  " + String.format("%+.1f%%", mover.getPercentChange()));
        }
        return lines;
    }

    private List<String> marketLines(BriefingSnapshot snapshot)
    {
        List<String> lines = new ArrayList<>();
        MarketPulse pulse = snapshot.getMarketPulse();
        if (pulse.getSampleSize() > 0)
        {
            lines.add("Market index " + String.format("%+.2f%%", pulse.getIndexChange())
                + " across " + pulse.getSampleSize() + " liquid items");
        }
        List<MarketMover> movers = rankedMarketMovers(snapshot, 4);
        for (MarketMover mover : movers)
        {
            lines.add((mover.getGpChange() > 0 ? "↑ " : "↓ ") + mover.getName() + "  "
                + formatGp(mover.getCurrentPrice()) + "  " + signedGp(mover.getGpChange())
                + " (" + String.format("%+.1f%%", mover.getPercentChange()) + ")");
        }
        for (WatchlistItem item : snapshot.getWatchlist())
        {
            if (containsMover(movers, item.getItemId()))
            {
                continue;
            }
            lines.add(item.getName() + "  " + formatGp(item.getCurrentPrice()) + "  "
                + String.format("%+.1f%%", item.getPercentChange()));
            if (lines.size() == 6)
            {
                break;
            }
        }
        return lines.isEmpty() ? lines("Market data is loading…") : lines;
    }

    static List<MarketMover> rankedMarketMovers(BriefingSnapshot snapshot, int limit)
    {
        List<MarketMover> movers = new ArrayList<>(snapshot.getGainers());
        movers.addAll(snapshot.getLosers());
        movers.sort(Comparator
            .comparingLong((MarketMover mover) -> safeAbs(mover.getGpChange())).reversed()
            .thenComparing(Comparator.comparingDouble(
                (MarketMover mover) -> Math.abs(mover.getPercentChange())).reversed()));
        return new ArrayList<>(movers.subList(0, Math.min(Math.max(0, limit), movers.size())));
    }

    private static boolean containsMover(List<MarketMover> movers, int itemId)
    {
        for (MarketMover mover : movers)
        {
            if (mover.getItemId() == itemId)
            {
                return true;
            }
        }
        return false;
    }

    private List<String> offerLines()
    {
        if (client.getGameState() != GameState.LOGGED_IN)
        {
            return lines("Log in to view Grand Exchange offers.");
        }
        List<String> lines = new ArrayList<>();
        GrandExchangeOffer[] offers = client.getGrandExchangeOffers();
        for (int i = 0; i < offers.length; i++)
        {
            GrandExchangeOffer offer = offers[i];
            if (offer.getState() == GrandExchangeOfferState.EMPTY)
            {
                continue;
            }
            String name = itemManager.getItemComposition(offer.getItemId()).getName();
            int percent = offer.getTotalQuantity() == 0 ? 0
                : offer.getQuantitySold() * 100 / offer.getTotalQuantity();
            lines.add("Slot " + (i + 1) + " · " + name + " · " + percent + "% · "
                + formatGp(offer.getPrice()) + " ea");
        }
        return lines.isEmpty() ? lines("No active Grand Exchange offers.") : lines;
    }

    private List<Integer> offerItemIds()
    {
        List<Integer> result = new ArrayList<>();
        if (client.getGameState() != GameState.LOGGED_IN)
        {
            return result;
        }
        for (GrandExchangeOffer offer : client.getGrandExchangeOffers())
        {
            if (offer.getState() != GrandExchangeOfferState.EMPTY)
            {
                result.add(offer.getItemId());
            }
        }
        return result;
    }

    private List<String> newsLines(BriefingSnapshot snapshot)
    {
        if (snapshot.getNews().isEmpty())
        {
            return lines("Official Old School news is loading…");
        }
        List<String> lines = new ArrayList<>();
        for (NewsItem item : snapshot.getNews())
        {
            lines.add(item.getTitle() + (item.getPublishedAt() == null ? ""
                : " · " + TIME.format(item.getPublishedAt())));
            if (lines.size() == 5)
            {
                break;
            }
        }
        return lines;
    }

    private List<String> xpLines()
    {
        Skill skill = config.pinnedSkill();
        List<String> lines = new ArrayList<>();
        lines.add(skill.getName() + " level " + client.getRealSkillLevel(skill)
            + " · " + format(client.getSkillExperience(skill)) + " XP");
        lines.addAll(bridge.xpLines(skill));
        return lines;
    }

    private List<String> lootLines()
    {
        SessionLootStore.Snapshot loot = lootStore.snapshot();
        List<String> lines = new ArrayList<>();
        lines.add("Session total " + formatGp(loot.getTotalValue()));
        for (SessionLootStore.LootLine item : loot.getRecent())
        {
            lines.add(item.getItem() + " ×" + item.getQuantity() + " · "
                + formatGp(item.getValue()) + " · " + item.getSource());
            if (lines.size() == 6)
            {
                break;
            }
        }
        if (loot.getRecent().isEmpty())
        {
            lines.add("Loot received this session will appear here.");
        }
        return lines;
    }

    private List<Integer> lootItemIds()
    {
        List<Integer> result = new ArrayList<>();
        result.add(0); // Session total line.
        for (SessionLootStore.LootLine item : lootStore.snapshot().getRecent())
        {
            result.add(item.getItemId());
            if (result.size() == 6)
            {
                break;
            }
        }
        return result;
    }

    private static List<Integer> snapshotBankMoverIds(BriefingSnapshot snapshot)
    {
        List<Integer> result = new ArrayList<>();
        for (BankMover mover : snapshot.getBankMovers())
        {
            result.add(mover.getItemId());
        }
        return result;
    }

    private static List<Integer> snapshotMarketIds(BriefingSnapshot snapshot)
    {
        List<Integer> result = new ArrayList<>();
        if (snapshot.getMarketPulse().getSampleSize() > 0)
        {
            result.add(0);
        }
        List<MarketMover> movers = rankedMarketMovers(snapshot, 4);
        for (MarketMover mover : movers)
        {
            result.add(mover.getItemId());
        }
        for (WatchlistItem item : snapshot.getWatchlist())
        {
            if (containsMover(movers, item.getItemId()))
            {
                continue;
            }
            result.add(item.getItemId());
            if (result.size() == 6)
            {
                break;
            }
        }
        return result;
    }

    private static long safeAbs(long value)
    {
        return value == Long.MIN_VALUE ? Long.MAX_VALUE : Math.abs(value);
    }

    private List<String> bossLines()
    {
        List<String> lines = new ArrayList<>();
        lines.add("Pinned activities");
        for (String boss : config.favoriteBosses().split(","))
        {
            if (!boss.trim().isEmpty())
            {
                lines.add("• " + boss.trim());
            }
        }
        lines.add("KC and PB values appear after RuneLite observes them.");
        return lines;
    }

    private List<String> questLines()
    {
        if (client.getGameState() != GameState.LOGGED_IN)
        {
            return lines("Log in to synchronize quest progress.");
        }
        int finished = 0;
        int inProgress = 0;
        int notStarted = 0;
        for (Quest quest : Quest.values())
        {
            QuestState state = quest.getState(client);
            if (state == QuestState.FINISHED)
            {
                finished++;
            }
            else if (state == QuestState.IN_PROGRESS)
            {
                inProgress++;
            }
            else
            {
                notStarted++;
            }
        }
        return lines(finished + " quests complete", inProgress + " in progress",
            notStarted + " not started", "Diary tiers synchronize from game state.");
    }

    private List<String> collectionLines()
    {
        int clues = client.getGameState() == GameState.LOGGED_IN
            ? client.getVarpValue(VarPlayerID.COMPLETED_CLUES_TOTAL) : 0;
        return lines(format(clues) + " clues completed",
            "Open the Collection Log to synchronize unlocks.",
            "Clue totals synchronize when RuneLite observes the counters.",
            "Recent unlocks are retained per account.");
    }

    private List<String> dailyLines()
    {
        List<String> lines = new ArrayList<>();
        lines.add("Recurring checklist");
        for (DailyChecklistStore.Entry item : dailyStore.entries())
        {
            lines.add(formatDaily(item));
            if (lines.size() == 6)
            {
                break;
            }
        }
        return lines;
    }

    private String formatDaily(DailyChecklistStore.Entry item)
    {
        switch (dailyTaskTracker.status(item.getName()))
        {
            case READY:
                return "○ " + item.getName() + " · Ready";
            case COMPLETE:
                return "✓ " + item.getName() + " · Collected";
            case UNAVAILABLE:
                return "– " + item.getName() + " · Locked";
            case UNKNOWN:
                return "? " + item.getName() + " · Log in to check";
            default:
                return (item.isComplete() ? "✓ " : "○ ") + item.getName() + " · Manual";
        }
    }

    private static List<String> lines(String... values)
    {
        List<String> result = new ArrayList<>();
        Collections.addAll(result, values);
        return result;
    }

    static String formatGp(long value)
    {
        long absolute = Math.abs(value);
        if (absolute >= 1_000_000_000L)
        {
            return String.format("%.2fb", value / 1_000_000_000.0);
        }
        if (absolute >= 1_000_000L)
        {
            return String.format("%.1fm", value / 1_000_000.0);
        }
        if (absolute >= 1_000L)
        {
            return String.format("%.1fk", value / 1_000.0);
        }
        return Long.toString(value);
    }

    private static String signedGp(long value)
    {
        return (value >= 0 ? "+" : "") + formatGp(value);
    }

    private static String format(int value)
    {
        return String.format("%,d", value);
    }
}
