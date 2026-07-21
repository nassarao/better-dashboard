package com.gielinorbriefing;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.config.ConfigManager;

@Singleton
class MarketHistoryStore
{
    private static final String KEY = "marketHistory";
    private static final int MAX_POINTS = 144;

    private final ConfigManager configManager;

    @Inject
    MarketHistoryStore(ConfigManager configManager)
    {
        this.configManager = configManager;
    }

    synchronized List<Double> record(double value, Instant timestamp)
    {
        List<Point> points = loadPoints();
        long minute = timestamp.getEpochSecond() / 60;
        if (points.isEmpty() || points.get(points.size() - 1).minute != minute)
        {
            points.add(new Point(minute, value));
        }
        else
        {
            points.set(points.size() - 1, new Point(minute, value));
        }

        if (points.size() > MAX_POINTS)
        {
            points = new ArrayList<>(points.subList(points.size() - MAX_POINTS, points.size()));
        }

        StringBuilder encoded = new StringBuilder();
        for (Point point : points)
        {
            if (encoded.length() > 0)
            {
                encoded.append(',');
            }
            encoded.append(point.minute).append(':')
                .append(String.format(Locale.ROOT, "%.4f", point.value));
        }
        configManager.setConfiguration(GielinorBriefingConfig.GROUP, KEY, encoded.toString());

        List<Double> values = new ArrayList<>();
        for (Point point : points)
        {
            values.add(point.value);
        }
        return Collections.unmodifiableList(values);
    }

    private List<Point> loadPoints()
    {
        String encoded = configManager.getConfiguration(GielinorBriefingConfig.GROUP, KEY);
        List<Point> points = new ArrayList<>();
        if (encoded == null || encoded.isEmpty())
        {
            return points;
        }

        for (String entry : encoded.split(","))
        {
            String[] parts = entry.split(":", 2);
            if (parts.length != 2)
            {
                continue;
            }
            try
            {
                points.add(new Point(Long.parseLong(parts[0]), Double.parseDouble(parts[1])));
            }
            catch (NumberFormatException ignored)
            {
                // Retain valid history points if one cache entry is malformed.
            }
        }
        return points;
    }

    private static final class Point
    {
        private final long minute;
        private final double value;

        private Point(long minute, double value)
        {
            this.minute = minute;
            this.value = value;
        }
    }
}
