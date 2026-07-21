package com.gielinorbriefing;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.StringJoiner;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.client.config.ConfigManager;

@Singleton
class BankPortfolioStore
{
    private static final String KEY = "bankSnapshot";

    private final ConfigManager configManager;

    @Inject
    BankPortfolioStore(ConfigManager configManager)
    {
        this.configManager = configManager;
    }

    void capture(ItemContainer bank)
    {
        Map<Integer, Long> quantities = new HashMap<>();
        for (Item item : bank.getItems())
        {
            if (item.getId() > 0 && item.getQuantity() > 0)
            {
                quantities.merge(item.getId(), (long) item.getQuantity(), Long::sum);
            }
        }

        StringJoiner encoded = new StringJoiner(",");
        quantities.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .forEach(entry -> encoded.add(entry.getKey() + ":" + entry.getValue()));
        configManager.setRSProfileConfiguration(GielinorBriefingConfig.GROUP, KEY,
            encoded.toString());
    }

    Map<Integer, Long> load()
    {
        String encoded = configManager.getRSProfileConfiguration(GielinorBriefingConfig.GROUP, KEY);
        if (encoded == null || encoded.isEmpty())
        {
            return Collections.emptyMap();
        }

        Map<Integer, Long> quantities = new HashMap<>();
        for (String entry : encoded.split(","))
        {
            String[] parts = entry.split(":", 2);
            if (parts.length != 2)
            {
                continue;
            }
            try
            {
                int itemId = Integer.parseInt(parts[0]);
                long quantity = Long.parseLong(parts[1]);
                if (itemId > 0 && quantity > 0)
                {
                    quantities.put(itemId, quantity);
                }
            }
            catch (NumberFormatException ignored)
            {
                // Ignore one malformed entry without discarding the remaining bank snapshot.
            }
        }
        return Collections.unmodifiableMap(quantities);
    }
}
