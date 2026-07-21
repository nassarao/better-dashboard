package com.gielinorbriefing;

import java.time.Instant;
import lombok.Value;

@Value
public class NewsItem
{
    String title;
    String summary;
    String link;
    Instant publishedAt;
}

