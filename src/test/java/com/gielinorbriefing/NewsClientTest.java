package com.gielinorbriefing;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class NewsClientTest
{
    @Test
    public void stripsMarkupAndLimitsSummaryLength()
    {
        String summary = NewsClient.summarize("<p>Hello <strong>Gielinor</strong></p> "
            + "This is a deliberately long update description that should be shortened cleanly "
            + "without leaving HTML tags in the text. It has enough additional words to exceed "
            + "the configured summary limit by a comfortable margin.");

        assertTrue(summary.startsWith("Hello Gielinor"));
        assertFalse(summary.contains("<"));
        assertTrue(summary.endsWith("…"));
    }
}
