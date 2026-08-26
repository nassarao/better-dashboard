package com.gielinorbriefing;

import com.google.inject.Provides;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.PlayerLootReceived;
import net.runelite.client.events.ServerNpcLoot;
import net.runelite.client.input.KeyManager;
import net.runelite.client.input.MouseManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.loottracker.PluginLootReceived;
import net.runelite.client.ui.overlay.OverlayManager;

@PluginDescriptor(
    name = "Better Dashboard",
    description = "Bank value, GE movers, Slayer guides, farm runs, dailies, progress, and news in one configurable dashboard",
    tags = {"account", "overview", "dashboard", "bank", "ge", "prices", "market",
        "slayer", "farming", "farm", "birdhouse", "dailies", "tracker", "news",
        "xp", "loot", "goals", "timers"}
)
@Slf4j
public class GielinorBriefingPlugin extends Plugin
{
    @Inject private OverlayManager overlayManager;
    @Inject private GielinorDashboardOverlay overlay;
    @Inject private DashboardButtonOverlay buttonOverlay;
    @Inject private DashboardInput dashboardInput;
    @Inject private MouseManager mouseManager;
    @Inject private KeyManager keyManager;
    @Inject private BriefingService briefingService;
    @Inject private DashboardDataService dashboardDataService;
    @Inject private BankPortfolioStore bankPortfolioStore;
    @Inject private BankHistoryStore bankHistoryStore;
    @Inject private SessionLootStore lootStore;
    @Inject private ScheduledExecutorService executor;
    @Inject private ClientThread clientThread;
    @Inject private ConfigManager configManager;

    private ScheduledFuture<?> bankValuationTask;
    private ScheduledFuture<?> bankSyncTask;

    @Override
    protected void startUp()
    {
        overlayManager.add(overlay);
        overlayManager.add(buttonOverlay);
        mouseManager.registerMouseListener(dashboardInput);
        mouseManager.registerMouseWheelListener(dashboardInput);
        keyManager.registerKeyListener(dashboardInput);
        briefingService.start();
        bankValuationTask = executor.scheduleWithFixedDelay(
            () -> queueBankRecording(false), 5, 60, TimeUnit.MINUTES);
    }

    @Override
    protected void shutDown()
    {
        if (bankValuationTask != null)
        {
            bankValuationTask.cancel(false);
            bankValuationTask = null;
        }
        if (bankSyncTask != null)
        {
            bankSyncTask.cancel(false);
            bankSyncTask = null;
        }
        briefingService.stop();
        keyManager.unregisterKeyListener(dashboardInput);
        mouseManager.unregisterMouseWheelListener(dashboardInput);
        mouseManager.unregisterMouseListener(dashboardInput);
        overlayManager.remove(overlay);
        overlayManager.remove(buttonOverlay);
        overlay.close();
    }

    @Subscribe
    public void onConfigChanged(ConfigChanged event)
    {
        if (!GielinorBriefingConfig.GROUP.equals(event.getGroup()))
        {
            return;
        }
        if (DashboardLayoutStore.isVisibilityKey(event.getKey()))
        {
            overlay.reloadLayout();
        }
        if ("clearBankHistory".equals(event.getKey())
            && Boolean.parseBoolean(event.getNewValue()))
        {
            bankHistoryStore.clear();
            configManager.setConfiguration(GielinorBriefingConfig.GROUP,
                "clearBankHistory", false);
        }
        if (!DashboardLayoutStore.ORDER_KEY.equals(event.getKey())
            && !DashboardLayoutStore.VISIBLE_KEY.equals(event.getKey())
            && !DashboardLayoutStore.SPANS_KEY.equals(event.getKey()))
        {
            briefingService.refreshSoon();
        }
        dashboardDataService.invalidate();
    }

    @Subscribe
    public void onItemContainerChanged(ItemContainerChanged event)
    {
        if (event.getContainerId() == InventoryID.BANK)
        {
            bankPortfolioStore.capture(event.getItemContainer());
            if (bankSyncTask != null)
            {
                bankSyncTask.cancel(false);
            }
            bankSyncTask = executor.schedule(() -> queueBankRecording(true),
                1, TimeUnit.SECONDS);
        }
    }

    void queueBankRecording(boolean synchronizedBank)
    {
        clientThread.invoke(() ->
        {
            try
            {
                if (synchronizedBank)
                {
                    dashboardDataService.bankSynchronized();
                }
                else
                {
                    dashboardDataService.recordHourlyBankValue();
                }
            }
            catch (RuntimeException ex)
            {
                log.warn("Unable to record {} bank value",
                    synchronizedBank ? "synchronized" : "hourly", ex);
            }
        });
    }

    @Subscribe
    public void onServerNpcLoot(ServerNpcLoot event)
    {
        lootStore.add(event.getComposition().getName(), event.getItems());
        dashboardDataService.invalidate();
    }

    @Subscribe
    public void onVarbitChanged(VarbitChanged event)
    {
        dashboardDataService.invalidate();
    }

    @Subscribe
    public void onPlayerLootReceived(PlayerLootReceived event)
    {
        lootStore.add(event.getPlayer().getName(), event.getItems());
        dashboardDataService.invalidate();
    }

    @Subscribe
    public void onPluginLootReceived(PluginLootReceived event)
    {
        lootStore.add(event.getName(), event.getItems());
        dashboardDataService.invalidate();
    }

    @Provides
    GielinorBriefingConfig provideConfig(ConfigManager configManager)
    {
        return configManager.getConfig(GielinorBriefingConfig.class);
    }
}
