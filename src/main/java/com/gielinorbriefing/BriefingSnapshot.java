package com.gielinorbriefing;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import lombok.Value;

@Value
public class BriefingSnapshot
{
    public static final BriefingSnapshot EMPTY = new BriefingSnapshot(
        Collections.emptyList(), Collections.emptyList(), Collections.emptyList(),
        Collections.emptyList(), MarketPulse.EMPTY, Collections.emptyList(), null, true);

    List<NewsItem> news;
    List<MarketMover> gainers;
    List<MarketMover> losers;
    List<BankMover> bankMovers;
    MarketPulse marketPulse;
    List<WatchlistItem> watchlist;
    Instant updatedAt;
    boolean loading;
}
