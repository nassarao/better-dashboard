# Better Dashboard

A large, configurable RuneLite dashboard for account progress, wealth, market activity,
recurring activities, and Old School RuneScape news.

The dashboard is opened with the gold grid button beside the minimap. Hold **Alt** and drag
the button to reposition it using RuneLite's native overlay controls; RuneLite remembers the
position. Press **Escape**, the button again, or the dashboard's **×** control to close it.

## Widgets

The first release includes 15 widgets:

1. Bank Value History
2. Bank Portfolio Movers
3. GE Market Watch
4. Active GE Offers
5. Old School News
6. Slayer Task
7. Farm Runs
8. Bird Houses
9. XP & Skill Goals
10. Recent Loot
11. Boss & Raid Progress
12. Quest & Diary Progress
13. Collection Log & Clues
14. Timers & Cooldowns
15. Dailies & Weeklies

Eight widgets are visible by default. Select **Edit** to see the complete widget tray. In edit
mode, click a widget to show or hide it, right-click to switch between one- and two-column
width, and drag it onto another widget to reorder the grid. The mouse wheel scrolls longer
layouts. The recurring checklist is clickable outside edit mode.

## RuneLite integrations

Slayer, farm runs, bird houses, XP rates, timers, and Farming Guild contracts reuse public
services from RuneLite's core plugins. They are soft integrations: Better Dashboard still
runs if a source plugin is disabled and explains how to make its data available.

Recent Loot consumes RuneLite's public loot events and covers the current client session. It
does not read, modify, or duplicate the core Loot Tracker's private synchronized history.

## Privacy and storage

- Bank contents and dashboard history are never transmitted.
- Bank history is stored per RuneScape profile under RuneLite's local
  `gielinor-dashboard` data directory.
- History files use atomic replacement and are retained until the user selects
  **Clear bank history** in plugin settings.
- Dashboard layout follows the current RuneLite configuration profile.

Open the bank to synchronize holdings. The plugin then stores a settled bank sample and
revalues the last observed holdings hourly using RuneLite item prices.

## Development

Run tests:

```powershell
.\gradlew.bat test
```

Launch a development client:

```powershell
.\gradlew.bat run
```

The project targets Java 11 and resolves the current RuneLite client from RuneLite's Maven
repository.

## Plugin Hub metadata

- Display name: **Better Dashboard**
- Author: **Hamoodka**
- Search tags: account, overview, dashboard, bank, GE, prices, market, Slayer, farming,
  farm, birdhouse, dailies, tracker, news, XP, loot, goals, and timers
- License: BSD 2-Clause
