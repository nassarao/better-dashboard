package com.gielinorbriefing;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
class BriefingService
{
    private final NewsClient newsClient;
    private final MarketClient marketClient;
    private final GielinorBriefingConfig config;
    private final BankPortfolioStore bankPortfolioStore;
    private final MarketHistoryStore marketHistoryStore;
    private final ScheduledExecutorService executor;
    private final AtomicReference<BriefingSnapshot> snapshot =
        new AtomicReference<>(BriefingSnapshot.EMPTY);
    private final AtomicBoolean refreshing = new AtomicBoolean();

    private volatile boolean running;
    private volatile Instant lastAttempt = Instant.EPOCH;
    private ScheduledFuture<?> pollTask;

    @Inject
    BriefingService(
        NewsClient newsClient,
        MarketClient marketClient,
        GielinorBriefingConfig config,
        BankPortfolioStore bankPortfolioStore,
        MarketHistoryStore marketHistoryStore,
        ScheduledExecutorService executor)
    {
        this.newsClient = newsClient;
        this.marketClient = marketClient;
        this.config = config;
        this.bankPortfolioStore = bankPortfolioStore;
        this.marketHistoryStore = marketHistoryStore;
        this.executor = executor;
    }

    void start()
    {
        running = true;
        pollTask = executor.scheduleWithFixedDelay(this::refreshIfDue, 0, 1, TimeUnit.MINUTES);
    }

    void stop()
    {
        running = false;
        if (pollTask != null)
        {
            pollTask.cancel(false);
            pollTask = null;
        }
    }

    BriefingSnapshot getSnapshot()
    {
        return snapshot.get();
    }

    void refreshSoon()
    {
        lastAttempt = Instant.EPOCH;
        if (running)
        {
            executor.execute(this::refreshIfDue);
        }
    }

    private void refreshIfDue()
    {
        if (!running || Duration.between(lastAttempt, Instant.now()).toMinutes() < config.refreshMinutes()
            || !refreshing.compareAndSet(false, true))
        {
            return;
        }

        lastAttempt = Instant.now();
        BriefingSnapshot before = snapshot.get();
        snapshot.set(new BriefingSnapshot(before.getNews(), before.getGainers(), before.getLosers(),
            before.getBankMovers(), before.getMarketPulse(), before.getWatchlist(),
            before.getUpdatedAt(), true));

        List<NewsItem> news = before.getNews();
        List<MarketMover> gainers = before.getGainers();
        List<MarketMover> losers = before.getLosers();
        List<BankMover> bankMovers = before.getBankMovers();
        MarketPulse marketPulse = before.getMarketPulse();
        List<WatchlistItem> watchlist = before.getWatchlist();
        boolean updated = false;

        try
        {
            news = newsClient.fetch();
            updated = true;
        }
        catch (Exception ex)
        {
            log.warn("Unable to refresh OSRS news", ex);
        }

        try
        {
            MarketClient.MoverLists movers = marketClient.fetchMovers(
                config.minimumPercent(), config.minimumGpChange(), config.minimumDailyVolume(),
                config.minimumValuableItemPrice(), config.minimumValuableSwing(),
                config.minimumValuableVolume(), config.marketMoverCount(),
                bankPortfolioStore.load(), 6,
                config.watchlist());
            gainers = movers.getGainers();
            losers = movers.getLosers();
            bankMovers = movers.getBankMovers();
            marketPulse = movers.getMarketPulse();
            if (marketPulse.getSampleSize() > 0)
            {
                marketPulse = marketPulse.withHistory(
                    marketHistoryStore.record(marketPulse.getIndexChange(), Instant.now()));
            }
            watchlist = movers.getWatchlist();
            updated = true;
        }
        catch (Exception ex)
        {
            log.warn("Unable to refresh GE movers", ex);
        }
        finally
        {
            if (running)
            {
                snapshot.set(new BriefingSnapshot(news, gainers, losers, bankMovers,
                    marketPulse, watchlist,
                    updated ? Instant.now() : before.getUpdatedAt(), false));
            }
            refreshing.set(false);
        }
    }
}
