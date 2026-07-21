package com.gielinorbriefing;

import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.config.ConfigManager;

@Singleton
class DailyChecklistStore
{
    private static final String KEY = "dailyChecklist";
    private final ConfigManager configManager;
    private final GielinorBriefingConfig config;

    @Inject
    DailyChecklistStore(ConfigManager configManager, GielinorBriefingConfig config)
    {
        this.configManager = configManager;
        this.config = config;
    }

    List<Entry> entries()
    {
        Map<String, String> completed = load();
        List<Entry> result = new ArrayList<>();
        for (String configured : config.dailyActivities().split(","))
        {
            String name = configured.trim();
            if (name.isEmpty())
            {
                continue;
            }
            String period = period(name);
            result.add(new Entry(name, period.equals(completed.get(id(name)))));
        }
        return result;
    }

    void toggle(int index)
    {
        List<Entry> entries = entries();
        if (index < 0 || index >= entries.size())
        {
            return;
        }
        Entry entry = entries.get(index);
        Map<String, String> completed = load();
        String key = id(entry.name);
        if (entry.complete)
        {
            completed.remove(key);
        }
        else
        {
            completed.put(key, period(entry.name));
        }
        String encoded = completed.entrySet().stream()
            .map(value -> value.getKey() + ":" + value.getValue())
            .collect(Collectors.joining(","));
        configManager.setRSProfileConfiguration(GielinorBriefingConfig.GROUP, KEY, encoded);
    }

    private Map<String, String> load()
    {
        String encoded = configManager.getRSProfileConfiguration(GielinorBriefingConfig.GROUP, KEY);
        Map<String, String> result = new HashMap<>();
        if (encoded == null)
        {
            return result;
        }
        for (String token : encoded.split(","))
        {
            String[] parts = token.split(":", 2);
            if (parts.length == 2)
            {
                result.put(parts[0], parts[1]);
            }
        }
        return result;
    }

    private static String id(String name)
    {
        return Integer.toHexString(name.toLowerCase(Locale.ENGLISH).hashCode());
    }

    private static String period(String name)
    {
        LocalDate today = LocalDate.now();
        if (name.toLowerCase(Locale.ENGLISH).contains("tears"))
        {
            WeekFields weeks = WeekFields.ISO;
            return today.getYear() + "w" + today.get(weeks.weekOfWeekBasedYear());
        }
        return today.toString();
    }

    static final class Entry
    {
        private final String name;
        private final boolean complete;

        Entry(String name, boolean complete)
        {
            this.name = name;
            this.complete = complete;
        }

        String getName()
        {
            return name;
        }

        boolean isComplete()
        {
            return complete;
        }
    }
}
