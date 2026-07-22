package com.gielinorbriefing;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class NewsOrderingTest
{
    @Test
    public void sortsUnorderedFeedItemsNewestFirst() throws Exception
    {
        String rss = "<rss><channel>"
            + "<item><title>Older featured item</title>"
            + "<pubDate>Thu, 16 Jul 2026 00:00:00 GMT</pubDate></item>"
            + "<item><title>Today's game update</title>"
            + "<pubDate>Wed, 22 Jul 2026 00:00:00 GMT</pubDate></item>"
            + "</channel></rss>";
        List<NewsItem> items = NewsClient.parse(
            new ByteArrayInputStream(rss.getBytes(StandardCharsets.UTF_8)));

        assertEquals("Today's game update", items.get(0).getTitle());
        assertEquals("Older featured item", items.get(1).getTitle());
    }
}
