package com.gielinorbriefing;

import java.awt.BasicStroke;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

@Singleton
class GielinorDashboardOverlay extends Overlay
{
    private static final int CARD_HEIGHT = 260;
    private static final int GAP = 12;
    private static final int GE_ITEMS_PER_PAGE = 4;
    private static final int RECOMMENDATION_ROWS_PER_PAGE = 3;
    private static final DateTimeFormatter UPDATED = DateTimeFormatter.ofPattern("h:mm a")
        .withZone(ZoneId.systemDefault());

    private final Client client;
    private final ItemManager itemManager;
    private final SlayerImageService slayerImageService;
    private final DashboardDataService dataService;
    private final DashboardLayoutStore layoutStore;
    private final GielinorBriefingConfig config;
    private final Map<DashboardWidgetType, Rectangle> cardBounds =
        new EnumMap<>(DashboardWidgetType.class);

    private DashboardLayoutStore.Layout layout;
    private boolean open;
    private boolean editing;
    private DashboardWidgetType draggingWidget;
    private DashboardWidgetType dragTargetWidget;
    private boolean dragTargetAfter;
    private int farmPage;
    private int farmPageCount = 1;
    private int gePage;
    private int gePageCount = 1;
    private int slayerView;
    private int slayerRecommendationPage;
    private int scroll;
    private Rectangle panelBounds = new Rectangle();
    private Rectangle closeBounds = new Rectangle();
    private Rectangle editBounds = new Rectangle();
    private Rectangle bossButtonBounds = new Rectangle();
    private Rectangle wikiButtonBounds = new Rectangle();

    @Inject
    GielinorDashboardOverlay(Client client, ItemManager itemManager,
        SlayerImageService slayerImageService,
        DashboardDataService dataService,
        DashboardLayoutStore layoutStore, GielinorBriefingConfig config)
    {
        this.client = client;
        this.itemManager = itemManager;
        this.slayerImageService = slayerImageService;
        this.dataService = dataService;
        this.layoutStore = layoutStore;
        this.config = config;
        this.layout = layoutStore.load();
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ALWAYS_ON_TOP);
        setMovable(false);
        setSnappable(false);
        setResettable(false);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (client.getGameState() != GameState.LOGGED_IN)
        {
            clearBounds();
            return null;
        }
        if (!open)
        {
            panelBounds = new Rectangle();
            cardBounds.clear();
            return null;
        }
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
            RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
            RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        drawDashboard(graphics, dataService.snapshot());
        return new Dimension(client.getCanvasWidth(), client.getCanvasHeight());
    }

    private void drawDashboard(Graphics2D g, DashboardSnapshot snapshot)
    {
        int width = Math.max(560, client.getCanvasWidth() * config.dashboardScale() / 100);
        int height = Math.max(390, client.getCanvasHeight() * config.dashboardScale() / 100);
        width = Math.min(width, client.getCanvasWidth() - 24);
        height = Math.min(height, client.getCanvasHeight() - 24);
        int x = (client.getCanvasWidth() - width) / 2;
        int y = (client.getCanvasHeight() - height) / 2;
        panelBounds = new Rectangle(x, y, width, height);

        int alpha = config.dashboardOpacity() * 255 / 100;
        g.setColor(new Color(0, 0, 0, Math.min(230, alpha)));
        g.fillRoundRect(x + 5, y + 6, width, height, 12, 12);
        g.setColor(alpha(theme().background(), alpha));
        g.fillRoundRect(x, y, width, height, 12, 12);
        g.setColor(theme().border());
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, y, width, height, 12, 12);

        drawHeader(g, snapshot, x, y, width);
        Rectangle viewport = new Rectangle(x + 14, y + 56, width - 28, height - 70);
        Graphics2D content = (Graphics2D) g.create();
        content.clip(viewport);
        List<DashboardWidgetType> widgets = displayedWidgets();
        int responsiveMaximum = viewport.width >= 510 ? 3 : viewport.width >= 340 ? 2 : 1;
        int columns = Math.min(config.dashboardColumns(), responsiveMaximum);
        int contentHeight = layoutCards(widgets, viewport, columns);
        int maxScroll = Math.max(0, contentHeight - viewport.height);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        cardBounds.replaceAll((type, bounds) -> new Rectangle(bounds.x, bounds.y - scroll,
            bounds.width, bounds.height));
        bossButtonBounds = new Rectangle();
        wikiButtonBounds = new Rectangle();
        for (DashboardWidgetType type : widgets)
        {
            drawCard(content, snapshot, type, cardBounds.get(type), layout.isVisible(type));
        }
        content.dispose();

        if (maxScroll > 0)
        {
            int trackHeight = viewport.height;
            int thumbHeight = Math.max(28, trackHeight * viewport.height / contentHeight);
            int thumbY = viewport.y + scroll * (trackHeight - thumbHeight) / maxScroll;
            g.setColor(new Color(255, 255, 255, 35));
            g.fillRoundRect(viewport.x + viewport.width - 5, viewport.y, 4, trackHeight, 4, 4);
            g.setColor(alpha(theme().primary(), 125));
            g.fillRoundRect(viewport.x + viewport.width - 5, thumbY, 4, thumbHeight, 4, 4);
        }
    }

    private void drawHeader(Graphics2D g, DashboardSnapshot snapshot, int x, int y, int width)
    {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 21));
        g.setColor(theme().primary());
        String playerName = client.getLocalPlayer() == null
            || client.getLocalPlayer().getName() == null
                ? "BETTER DASHBOARD" : client.getLocalPlayer().getName();
        g.drawString(playerName, x + 18, y + 33);

        closeBounds = new Rectangle(x + width - 43, y + 12, 28, 28);
        editBounds = new Rectangle(x + width - 112, y + 12, 60, 28);
        drawControl(g, editBounds, editing ? "Done" : "Edit");
        drawControl(g, closeBounds, "×");

        String status = editing
            ? "Drag cards to reorder | Click show/hide | Right-click resize"
            : snapshot.isLoading() ? "Refreshing…"
            : snapshot.getUpdatedAt() == null ? "Waiting for data"
            : "Updated " + UPDATED.format(snapshot.getUpdatedAt());
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        g.setColor(theme().muted());
        FontMetrics fm = g.getFontMetrics();
        int right = editBounds.x - 12;
        status = ellipsize(status, fm, Math.max(80, right - (x + 245)));
        g.drawString(status, right - fm.stringWidth(status), y + 31);
    }

    private void drawControl(Graphics2D g, Rectangle bounds, String label)
    {
        g.setColor(new Color(255, 255, 255, 18));
        g.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 7, 7);
        g.setColor(theme().border());
        g.drawRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 7, 7);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(theme().primary());
        g.drawString(label, bounds.x + (bounds.width - fm.stringWidth(label)) / 2,
            bounds.y + 19);
    }

    private int layoutCards(List<DashboardWidgetType> widgets, Rectangle viewport, int columns)
    {
        cardBounds.clear();
        int columnWidth = (viewport.width - GAP * (columns - 1)) / columns;
        int row = 0;
        int column = 0;
        for (DashboardWidgetType type : widgets)
        {
            int span = Math.min(columns, layout.span(type));
            if (column + span > columns)
            {
                row++;
                column = 0;
            }
            int cardWidth = columnWidth * span + GAP * (span - 1);
            int cardX = viewport.x + column * (columnWidth + GAP);
            int cardY = viewport.y + row * (CARD_HEIGHT + GAP);
            cardBounds.put(type, new Rectangle(cardX, cardY, cardWidth, CARD_HEIGHT));
            column += span;
            if (column >= columns)
            {
                row++;
                column = 0;
            }
        }
        if (column > 0)
        {
            row++;
        }
        return Math.max(0, row * (CARD_HEIGHT + GAP) - GAP);
    }

    private void drawCard(Graphics2D g, DashboardSnapshot snapshot, DashboardWidgetType type,
        Rectangle bounds, boolean visible)
    {
        if (bounds == null || !panelBounds.intersects(bounds))
        {
            return;
        }
        List<String> lines = snapshot.getLines().getOrDefault(type, Collections.emptyList());
        List<FarmPage> farmPages = type == DashboardWidgetType.FARM_RUNS
            ? farmPages(lines, farmPageCapacity(bounds)) : Collections.emptyList();
        if (type == DashboardWidgetType.FARM_RUNS)
        {
            farmPageCount = Math.max(1, farmPages.size());
            farmPage = Math.max(0, Math.min(farmPage, farmPageCount - 1));
        }
        if (type == DashboardWidgetType.GE_MARKET)
        {
            gePageCount = Math.max(1,
                (lines.size() + GE_ITEMS_PER_PAGE - 1) / GE_ITEMS_PER_PAGE);
            gePage = Math.max(0, Math.min(gePage, gePageCount - 1));
        }
        int configuredAlpha = config.dashboardOpacity() * 255 / 100;
        int alpha = editing && !visible ? Math.min(65, configuredAlpha)
            : configuredAlpha;
        Color accent = accent(type);
        g.setPaint(new GradientPaint(bounds.x, bounds.y,
            alpha(theme().cardTop(), alpha), bounds.x, bounds.y + bounds.height,
            alpha(theme().card(), alpha)));
        g.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 9, 9);
        g.setColor(editing && !visible ? theme().muted() : theme().border());
        g.drawRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 9, 9);

        g.setColor(accent);
        g.fillRoundRect(bounds.x, bounds.y, 5, bounds.height, 9, 9);

        BufferedImage icon = type == DashboardWidgetType.SLAYER
            ? slayerImageService.getImage() : null;
        if (icon == null)
        {
            icon = itemManager.getImage(widgetIconId(type));
        }
        g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 42));
        g.fillOval(bounds.x + 14, bounds.y + 14, 48, 48);
        g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 125));
        g.drawOval(bounds.x + 14, bounds.y + 14, 48, 48);
        if (icon != null)
        {
            g.drawImage(icon, bounds.x + 18, bounds.y + 18, 40, 40, null);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                editing && !visible ? 0.04f : 0.10f));
            g.drawImage(icon, bounds.x + bounds.width - 92, bounds.y + bounds.height - 88,
                76, 76, null);
            g.setComposite(AlphaComposite.SrcOver);
        }

        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        g.setColor(editing && !visible ? theme().muted() : theme().primary());
        String cardTitle = type == DashboardWidgetType.SLAYER
            && slayerImageService.isShowingBoss()
            && slayerImageService.getDisplayName() != null
                ? slayerImageService.getDisplayName() + " Boss Guide" : type.getTitle();
        if (type == DashboardWidgetType.FARM_RUNS && !farmPages.isEmpty())
        {
            cardTitle = "Farm Runs \u00b7 " + farmPages.get(farmPage).title;
        }
        g.drawString(ellipsize(cardTitle, g.getFontMetrics(), bounds.width - 86),
            bounds.x + 72, bounds.y + 31);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
        g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(),
            editing && !visible ? 100 : 220));
        String category = category(type);
        if (type == DashboardWidgetType.GE_MARKET && !editing)
        {
            category = "BIGGEST 24H MOVES" + (gePageCount > 1
                ? " · PAGE " + (gePage + 1) + "/" + gePageCount : "");
        }
        if (type == DashboardWidgetType.SLAYER && !editing)
        {
            boolean bossAvailable = slayerImageService.getBossVariantName() != null;
            if (bossAvailable)
            {
                category = slayerImageService.isShowingBoss()
                    ? "BOSS VARIANT · USE TASK BUTTON TO RETURN"
                    : "BOSS AVAILABLE · USE BOSS BUTTON";
            }
            if (slayerView == 0)
            {
                category += " · CARD FOR LOADOUT";
            }
            else if (slayerView == 1)
            {
                category += " · CLICK FOR BEST TO WORST";
            }
            else
            {
                int pages = recommendationPageCount(slayerImageService.getLoadout());
                category += slayerRecommendationPage + 1 < pages
                    ? " · CLICK FOR NEXT PAGE" : " · CLICK FOR GUIDE";
            }
        }
        boolean showBossButton = type == DashboardWidgetType.SLAYER && !editing
            && slayerImageService.getBossVariantName() != null;
        if (showBossButton)
        {
            bossButtonBounds = new Rectangle(bounds.x + bounds.width - 94,
                bounds.y + 43, 80, 23);
        }
        if (type == DashboardWidgetType.SLAYER && !editing)
        {
            int right = showBossButton ? bossButtonBounds.x - 7 : bounds.x + bounds.width - 14;
            wikiButtonBounds = new Rectangle(right - 80, bounds.y + 43, 80, 23);
        }
        int categoryWidth = type == DashboardWidgetType.SLAYER && !editing
            ? Math.max(40, wikiButtonBounds.x - (bounds.x + 72) - 7) : bounds.width - 86;
        g.drawString(ellipsize(category, g.getFontMetrics(), categoryWidth),
            bounds.x + 72, bounds.y + 50);
        if (showBossButton)
        {
            g.setColor(alpha(theme().cardTop(), 235));
            g.fillRoundRect(bossButtonBounds.x, bossButtonBounds.y,
                bossButtonBounds.width, bossButtonBounds.height, 7, 7);
            g.setColor(theme().primary());
            g.drawRoundRect(bossButtonBounds.x, bossButtonBounds.y,
                bossButtonBounds.width, bossButtonBounds.height, 7, 7);
            String label = slayerImageService.isShowingBoss() ? "‹ TASK" : "BOSS ›";
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
            FontMetrics buttonMetrics = g.getFontMetrics();
            g.setColor(theme().primary());
            g.drawString(label, bossButtonBounds.x
                    + (bossButtonBounds.width - buttonMetrics.stringWidth(label)) / 2,
                bossButtonBounds.y + 15);
        }
        if (type == DashboardWidgetType.SLAYER && !editing)
        {
            g.setColor(alpha(theme().cardTop(), 215));
            g.fillRoundRect(wikiButtonBounds.x, wikiButtonBounds.y,
                wikiButtonBounds.width, wikiButtonBounds.height, 7, 7);
            g.setColor(theme().border());
            g.drawRoundRect(wikiButtonBounds.x, wikiButtonBounds.y,
                wikiButtonBounds.width, wikiButtonBounds.height, 7, 7);
            String label = "WIKI ↗";
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
            FontMetrics wikiMetrics = g.getFontMetrics();
            g.setColor(theme().text());
            g.drawString(label, wikiButtonBounds.x
                    + (wikiButtonBounds.width - wikiMetrics.stringWidth(label)) / 2,
                wikiButtonBounds.y + 15);
        }
        if (editing)
        {
            String state = (visible ? "VISIBLE" : "HIDDEN") + " · "
                + layout.span(type) + " COL";
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
            FontMetrics fm = g.getFontMetrics();
            g.setColor(visible ? theme().positive() : theme().muted());
            g.drawString(state, bounds.x + 12, bounds.y + bounds.height - 12);
            g.setColor(alpha(theme().primary(), 185));
            for (int handleY = 0; handleY < 3; handleY++)
            {
                for (int handleX = 0; handleX < 2; handleX++)
                {
                    g.fillOval(bounds.x + bounds.width - 25 + handleX * 7,
                        bounds.y + 20 + handleY * 7, 3, 3);
                }
            }
        }
        g.setColor(new Color(255, 255, 255, 18));
        g.drawLine(bounds.x + 12, bounds.y + 74, bounds.x + bounds.width - 12, bounds.y + 74);

        List<Integer> rowItemIds = snapshot.getItemIds().getOrDefault(type,
            Collections.emptyList());
        if (type == DashboardWidgetType.GE_MARKET)
        {
            int first = gePage * GE_ITEMS_PER_PAGE;
            int end = Math.min(lines.size(), first + GE_ITEMS_PER_PAGE);
            lines = first < end ? new ArrayList<>(lines.subList(first, end))
                : Collections.emptyList();
            int itemEnd = Math.min(rowItemIds.size(), first + GE_ITEMS_PER_PAGE);
            rowItemIds = first < itemEnd
                ? new ArrayList<>(rowItemIds.subList(first, itemEnd))
                : Collections.emptyList();
        }
        if (type == DashboardWidgetType.FARM_RUNS)
        {
            drawFarmPatchLines(g, farmPages, bounds);
            lines = Collections.emptyList();
        }
        else if (type == DashboardWidgetType.SLAYER && slayerView == 1)
        {
            drawSlayerLoadout(g, bounds, slayerImageService.getLoadout());
            lines = Collections.emptyList();
        }
        else if (type == DashboardWidgetType.SLAYER && slayerView == 2)
        {
            drawSlayerRecommendations(g, bounds, slayerImageService.getLoadout());
            lines = Collections.emptyList();
        }
        int lineY = bounds.y + 99;
        int bottom = bounds.y + bounds.height - (editing ? 31 : 13);
        if (type == DashboardWidgetType.BANK_HISTORY)
        {
            bottom -= 77;
        }
        else if (type == DashboardWidgetType.SLAYER)
        {
            bottom = bounds.y + bounds.height - 27;
        }
        else if (type == DashboardWidgetType.GE_MARKET && gePageCount > 1)
        {
            bottom -= 15;
        }
        for (int index = 0; index < lines.size(); index++)
        {
            String line = lines.get(index);
            if (lineY > bottom)
            {
                break;
            }
            boolean headline = index == 0 && (type == DashboardWidgetType.BANK_HISTORY
                || type == DashboardWidgetType.RECENT_LOOT);
            g.setFont(new Font(Font.SANS_SERIF, headline ? Font.BOLD : Font.PLAIN,
                headline ? 16 : 11));
            boolean positive = line.startsWith("+") || line.startsWith("↑")
                || line.contains("ready")
                || line.startsWith("✓");
            boolean negative = line.contains(" -") || line.startsWith("-")
                || line.startsWith("↓");
            g.setColor(positive ? theme().positive() : negative ? theme().negative()
                : headline ? theme().primary() : theme().text());
            int textX = bounds.x + 14;
            if (index < rowItemIds.size() && rowItemIds.get(index) > 0)
            {
                BufferedImage rowIcon = itemManager.getImage(rowItemIds.get(index));
                if (rowIcon != null)
                {
                    g.drawImage(rowIcon, bounds.x + 12, lineY - 15, 20, 18, null);
                    textX += 25;
                }
            }
            if (line.startsWith("○ ") || line.startsWith("✓ "))
            {
                g.setColor(line.startsWith("✓") ? theme().positive() : theme().muted());
                g.fillOval(bounds.x + 14, lineY - 9, 8, 8);
                textX += 16;
                line = line.substring(2);
                g.setColor(line.startsWith("✓") ? theme().positive() : theme().text());
            }
            int textWidth = bounds.width - (textX - bounds.x) - 14;
            int wrappedLineHeight = headline ? 18 : 14;
            int maxWrappedLines = Math.max(1, (bottom - lineY) / wrappedLineHeight + 1);
            List<String> wrapped = wrapText(line, g.getFontMetrics(), textWidth,
                maxWrappedLines);
            for (String wrappedLine : wrapped)
            {
                if (lineY > bottom)
                {
                    break;
                }
                g.drawString(wrappedLine, textX, lineY);
                lineY += wrappedLineHeight;
            }
            lineY += headline ? 7 : type == DashboardWidgetType.SLAYER ? 4 : 7;
        }
        if (type == DashboardWidgetType.GE_MARKET && gePageCount > 1 && !editing)
        {
            String pageHint = "Click for next page";
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
            FontMetrics pageMetrics = g.getFontMetrics();
            g.setColor(theme().muted());
            g.drawString(pageHint, bounds.x + bounds.width - 14
                    - pageMetrics.stringWidth(pageHint),
                bounds.y + bounds.height - 13);
        }
        if (type == DashboardWidgetType.BANK_HISTORY)
        {
            drawBankChart(g, snapshot.getBankHistory(), bounds.x + 14,
                bounds.y + bounds.height - 75, bounds.width - 28, 56);
        }
        else if (type == DashboardWidgetType.SLAYER && slayerView == 0)
        {
            drawSlayerProgress(g, lines, bounds);
        }

        if (editing && type == dragTargetWidget && type != draggingWidget)
        {
            g.setStroke(new BasicStroke(3f));
            g.setColor(theme().positive());
            g.drawRoundRect(bounds.x + 2, bounds.y + 2, bounds.width - 4,
                bounds.height - 4, 9, 9);
            String placement = dragTargetAfter ? "PLACE AFTER" : "PLACE BEFORE";
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
            FontMetrics placementMetrics = g.getFontMetrics();
            int placementWidth = placementMetrics.stringWidth(placement) + 14;
            int placementY = dragTargetAfter ? bounds.y + bounds.height - 29 : bounds.y + 7;
            g.setColor(alpha(theme().cardTop(), 235));
            g.fillRoundRect(bounds.x + (bounds.width - placementWidth) / 2, placementY,
                placementWidth, 19, 7, 7);
            g.setColor(theme().positive());
            g.drawString(placement, bounds.x + (bounds.width
                - placementMetrics.stringWidth(placement)) / 2, placementY + 13);
        }
        else if (editing && type == draggingWidget)
        {
            g.setColor(alpha(theme().primary(), 60));
            g.fillRoundRect(bounds.x + 2, bounds.y + 2, bounds.width - 4,
                bounds.height - 4, 9, 9);
            g.setStroke(new BasicStroke(2f));
            g.setColor(theme().primary());
            g.drawRoundRect(bounds.x + 2, bounds.y + 2, bounds.width - 4,
                bounds.height - 4, 9, 9);
        }
    }

    private void drawFarmPatchLines(Graphics2D g, List<FarmPage> pages, Rectangle bounds)
    {
        if (pages.isEmpty())
        {
            return;
        }
        List<String> lines = pages.get(farmPage).lines;
        int columns = bounds.width >= 760 ? 3 : bounds.width >= 520 ? 2 : 1;
        int cellHeight = 30;
        int rows = Math.max(1, (bounds.height - 104) / cellHeight);
        int columnWidth = (bounds.width - 28 - (columns - 1) * 14) / columns;

        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
        for (int index = 0; index < lines.size(); index++)
        {
            int column = index / rows;
            int row = index % rows;
            int x = bounds.x + 14 + column * (columnWidth + 14);
            int y = bounds.y + 94 + row * cellHeight;
            String line = lines.get(index);
            String lower = line.toLowerCase();
            g.setColor(lower.endsWith("done") ? theme().positive()
                : lower.endsWith("diseased") || lower.endsWith("dead")
                    ? theme().negative() : theme().text());
            for (String wrapped : wrapText(line, g.getFontMetrics(), columnWidth, 2))
            {
                g.drawString(wrapped, x, y);
                y += 13;
            }
        }

        if (farmPageCount > 1)
        {
            String page = "Page " + (farmPage + 1) + "/" + farmPageCount
                + " · click for next patch type";
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
            FontMetrics metrics = g.getFontMetrics();
            g.setColor(theme().muted());
            g.drawString(page, bounds.x + bounds.width - 14 - metrics.stringWidth(page),
                bounds.y + bounds.height - 13);
        }
    }

    private static int farmPageCapacity(Rectangle bounds)
    {
        int columns = bounds.width >= 760 ? 3 : bounds.width >= 520 ? 2 : 1;
        int rows = Math.max(1, (bounds.height - 104) / 30);
        return Math.max(1, rows * columns);
    }

    static List<FarmPage> farmPages(List<String> lines, int capacity)
    {
        Map<String, List<String>> categories = new LinkedHashMap<>();
        for (String line : lines)
        {
            int separator = line.indexOf('\u00b7');
            String category = separator > 0 ? line.substring(0, separator).trim()
                : "Patch Status";
            String detail = separator > 0 ? line.substring(separator + 1).trim() : line;
            categories.computeIfAbsent(farmCategoryTitle(category), ignored -> new ArrayList<>())
                .add(detail);
        }

        List<FarmPage> pages = new ArrayList<>();
        int pageCapacity = Math.max(1, capacity);
        for (Map.Entry<String, List<String>> entry : categories.entrySet())
        {
            List<String> categoryLines = entry.getValue();
            for (int first = 0; first < categoryLines.size(); first += pageCapacity)
            {
                pages.add(new FarmPage(entry.getKey(), new ArrayList<>(categoryLines.subList(
                    first, Math.min(categoryLines.size(), first + pageCapacity)))));
            }
        }
        return pages;
    }

    private static String farmCategoryTitle(String category)
    {
        switch (category.toLowerCase())
        {
            case "herb": return "Herbs";
            case "tree": return "Trees";
            case "fruit tree": return "Fruit Trees";
            case "flower": return "Flowers";
            case "bush": return "Bushes";
            case "grape": return "Grapes";
            case "allotment": return "Allotments";
            default: return category;
        }
    }

    static final class FarmPage
    {
        private final String title;
        private final List<String> lines;

        private FarmPage(String title, List<String> lines)
        {
            this.title = title;
            this.lines = lines;
        }

        String getTitle()
        {
            return title;
        }

        List<String> getLines()
        {
            return lines;
        }
    }

    private void drawSlayerLoadout(Graphics2D g, Rectangle bounds,
        SlayerImageService.Loadout loadout)
    {
        int left = bounds.x + 14;
        int width = bounds.width - 28;
        if (loadout.isEmpty())
        {
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
            g.setColor(theme().muted());
            g.drawString("Recommended loadout is loading from the Wiki…", left,
                bounds.y + 100);
            return;
        }

        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        g.setColor(theme().primary());
        g.drawString(ellipsize(loadout.getLabel(), g.getFontMetrics(), width), left,
            bounds.y + 92);

        int columns = Math.max(4, Math.min(8, width / 88));
        int gearRows = Math.min(2, Math.max(1,
            (Math.min(loadout.getGear().size(), columns * 2) + columns - 1) / columns));
        int gearY = bounds.y + 112;
        drawLoadoutLabel(g, "GEAR", left, bounds.y + 106);
        drawLoadoutItems(g, loadout.getGear(), left, gearY, width, columns, 2);

        int inventoryLabelY = gearY + gearRows * 44 + 8;
        drawLoadoutLabel(g, "INVENTORY", left, inventoryLabelY);
        drawLoadoutItems(g, loadout.getInventory(), left, inventoryLabelY + 6,
            width, columns, 2);
    }

    private void drawLoadoutLabel(Graphics2D g, String label, int x, int y)
    {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        g.setColor(theme().muted());
        g.drawString(label, x, y);
    }

    private void drawLoadoutItems(Graphics2D g, List<SlayerImageService.Detail> items,
        int x, int y, int width, int columns, int rows)
    {
        int cellWidth = width / columns;
        int count = Math.min(items.size(), columns * rows);
        for (int index = 0; index < count; index++)
        {
            SlayerImageService.Detail item = items.get(index);
            int column = index % columns;
            int row = index / columns;
            int cellX = x + column * cellWidth;
            int cellY = y + row * 44;
            BufferedImage icon = item.getImage();
            if (icon == null && item.getItemId() > 0)
            {
                icon = itemManager.getImage(item.getItemId());
            }
            if (icon != null)
            {
                g.drawImage(icon, cellX + (cellWidth - 28) / 2, cellY, 28, 25, null);
            }
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, cellWidth >= 90 ? 10 : 9));
            g.setColor(theme().text());
            FontMetrics metrics = g.getFontMetrics();
            List<String> labels = wrapText(item.getText(), metrics, cellWidth - 6, 2);
            int labelY = cellY + 33;
            for (String label : labels)
            {
                g.drawString(label, cellX + (cellWidth - metrics.stringWidth(label)) / 2,
                    labelY);
                labelY += 10;
            }
        }
    }

    private void drawSlayerRecommendations(Graphics2D g, Rectangle bounds,
        SlayerImageService.Loadout loadout)
    {
        int left = bounds.x + 14;
        int width = bounds.width - 28;
        List<SlayerImageService.RecommendationRow> rows = loadout.getRecommendations();
        if (rows.isEmpty())
        {
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
            g.setColor(theme().muted());
            g.drawString("This Wiki guide has no ranked equipment table.", left,
                bounds.y + 100);
            return;
        }

        int pages = recommendationPageCount(loadout);
        slayerRecommendationPage = Math.max(0,
            Math.min(slayerRecommendationPage, pages - 1));
        String title = loadout.getStyle() + " · BEST → WORST · "
            + (slayerRecommendationPage + 1) + "/" + pages;
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        g.setColor(theme().primary());
        g.drawString(ellipsize(title, g.getFontMetrics(), width), left, bounds.y + 93);

        int first = slayerRecommendationPage * RECOMMENDATION_ROWS_PER_PAGE;
        int end = Math.min(rows.size(), first + RECOMMENDATION_ROWS_PER_PAGE);
        for (int index = first; index < end; index++)
        {
            int row = index - first;
            int y = bounds.y + 103 + row * 47;
            drawRecommendationRow(g, rows.get(index), left, y, width);
        }
    }

    private void drawRecommendationRow(Graphics2D g,
        SlayerImageService.RecommendationRow row, int x, int y, int width)
    {
        int slotWidth = width >= 500 ? 70 : 50;
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        g.setColor(theme().muted());
        g.drawString(row.getSlot().toUpperCase(java.util.Locale.ENGLISH), x, y + 27);

        List<SlayerImageService.Detail> items = row.getAlternatives();
        int itemCount = Math.min(5, items.size());
        int choicesWidth = width - slotWidth;
        int cellWidth = Math.max(1, choicesWidth / Math.max(1, itemCount));
        for (int rank = 0; rank < itemCount; rank++)
        {
            SlayerImageService.Detail item = items.get(rank);
            int cellX = x + slotWidth + rank * cellWidth;
            g.setColor(rank == 0 ? alpha(theme().positive(), 28)
                : new Color(255, 255, 255, 10));
            g.fillRoundRect(cellX + 2, y, Math.max(1, cellWidth - 5), 44, 6, 6);
            g.setColor(rank == 0 ? alpha(theme().positive(), 115)
                : new Color(255, 255, 255, 22));
            g.drawRoundRect(cellX + 2, y, Math.max(1, cellWidth - 5), 44, 6, 6);
            BufferedImage icon = item.getImage();
            if (icon == null && item.getItemId() > 0)
            {
                icon = itemManager.getImage(item.getItemId());
            }
            if (icon != null)
            {
                g.drawImage(icon, cellX + (cellWidth - 26) / 2, y + 1, 26, 23, null);
            }
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 8));
            g.setColor(rank == 0 ? theme().positive() : theme().muted());
            g.drawString(Integer.toString(rank + 1), cellX + 5, y + 10);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, cellWidth >= 70 ? 10 : 9));
            g.setColor(rank == 0 ? theme().positive() : theme().text());
            FontMetrics metrics = g.getFontMetrics();
            List<String> labels = wrapText(item.getText(), metrics, cellWidth - 7, 2);
            int labelY = y + 31;
            for (String label : labels)
            {
                g.drawString(label, cellX + (cellWidth - metrics.stringWidth(label)) / 2,
                    labelY);
                labelY += 10;
            }
        }
        g.setColor(new Color(255, 255, 255, 12));
        g.drawLine(x, y + 45, x + width, y + 45);
    }

    private static int recommendationPageCount(SlayerImageService.Loadout loadout)
    {
        return Math.max(1, (loadout.getRecommendations().size()
            + RECOMMENDATION_ROWS_PER_PAGE - 1) / RECOMMENDATION_ROWS_PER_PAGE);
    }

    static List<String> wrapText(String value, FontMetrics metrics, int width, int maxLines)
    {
        if (value == null || value.isEmpty() || width <= 0 || maxLines <= 0)
        {
            return Collections.singletonList("");
        }
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        String[] words = value.trim().split("\\s+");
        int index = 0;
        while (index < words.length && result.size() < maxLines)
        {
            String candidate = current.length() == 0 ? words[index]
                : current + " " + words[index];
            if (metrics.stringWidth(candidate) <= width)
            {
                current.setLength(0);
                current.append(candidate);
                index++;
                continue;
            }
            if (current.length() == 0)
            {
                current.append(ellipsize(words[index], metrics, width));
                index++;
            }
            result.add(current.toString());
            current.setLength(0);
        }
        if (result.size() < maxLines && current.length() > 0)
        {
            result.add(current.toString());
        }
        if (index < words.length && !result.isEmpty())
        {
            String remaining = result.remove(result.size() - 1) + " "
                + String.join(" ", java.util.Arrays.copyOfRange(words, index, words.length));
            result.add(ellipsize(remaining, metrics, width));
        }
        return result.isEmpty() ? Collections.singletonList(ellipsize(value, metrics, width)) : result;
    }

    private void drawSlayerProgress(Graphics2D g, List<String> lines, Rectangle bounds)
    {
        int percent = 0;
        for (String line : lines)
        {
            if (line.endsWith("% complete"))
            {
                try
                {
                    int marker = line.indexOf("% complete");
                    int start = marker;
                    while (start > 0 && Character.isDigit(line.charAt(start - 1)))
                    {
                        start--;
                    }
                    percent = Integer.parseInt(line.substring(start, marker));
                }
                catch (NumberFormatException ignored)
                {
                    percent = 0;
                }
            }
        }
        int x = bounds.x + 14;
        int y = bounds.y + bounds.height - 17;
        int width = bounds.width - 28;
        g.setColor(new Color(255, 255, 255, 22));
        g.fillRoundRect(x, y, width, 8, 8, 8);
        g.setColor(theme().positive());
        g.fillRoundRect(x, y, width * Math.max(0, Math.min(100, percent)) / 100, 8, 8, 8);
    }

    private static Color accent(DashboardWidgetType type)
    {
        switch (type)
        {
            case BANK_HISTORY:
            case BANK_MOVERS:
            case GE_MARKET:
            case GE_OFFERS:
                return new Color(230, 185, 75);
            case SLAYER:
            case BOSS_PROGRESS:
                return new Color(220, 91, 78);
            case FARM_RUNS:
            case BIRD_HOUSES:
            case DAILIES:
                return new Color(102, 199, 112);
            case XP_GOALS:
            case QUEST_DIARY:
            case COLLECTION_CLUES:
                return new Color(106, 169, 232);
            case NEWS:
                return new Color(210, 143, 91);
            default:
                return new Color(174, 148, 205);
        }
    }

    private static String category(DashboardWidgetType type)
    {
        switch (type)
        {
            case BANK_HISTORY:
            case BANK_MOVERS:
            case GE_MARKET:
            case GE_OFFERS:
                return "WEALTH";
            case FARM_RUNS:
            case BIRD_HOUSES:
            case DAILIES:
            case TIMERS:
                return "ACTIVITIES";
            case NEWS:
                return "GIELINOR";
            case RECENT_LOOT:
            case SLAYER:
            case BOSS_PROGRESS:
                return "ADVENTURE";
            default:
                return "PROGRESS";
        }
    }

    private static int widgetIconId(DashboardWidgetType type)
    {
        switch (type)
        {
            case BANK_HISTORY: return 995;
            case BANK_MOVERS: return 13204;
            case GE_MARKET: return 13190;
            case GE_OFFERS: return 995;
            case NEWS: return 11169;
            case SLAYER: return 4155;
            case FARM_RUNS: return 5295;
            case BIRD_HOUSES: return 21515;
            case XP_GOALS: return 13282;
            case RECENT_LOOT: return 11941;
            case BOSS_PROGRESS: return 21295;
            case QUEST_DIARY: return 9813;
            case COLLECTION_CLUES: return 22711;
            case TIMERS: return 2575;
            case DAILIES: return 22711;
            default: return 995;
        }
    }

    private void drawBankChart(Graphics2D g, BankHistoryStore.BankHistory history,
        int x, int y, int width, int height)
    {
        List<BankHistoryStore.BankSample> values = history.getSamples();
        if (values.size() < 2 || width < 20 || height < 20)
        {
            return;
        }
        long min = Long.MAX_VALUE;
        long max = Long.MIN_VALUE;
        for (BankHistoryStore.BankSample value : values)
        {
            min = Math.min(min, value.getValue());
            max = Math.max(max, value.getValue());
        }
        if (min == max)
        {
            min--;
            max++;
        }
        Path2D path = new Path2D.Double();
        for (int i = 0; i < values.size(); i++)
        {
            double px = x + i * (width - 1.0) / (values.size() - 1.0);
            double py = y + (max - values.get(i).getValue()) * (height - 1.0) / (max - min);
            if (i == 0)
            {
                path.moveTo(px, py);
            }
            else
            {
                path.lineTo(px, py);
            }
        }
        g.setColor(new Color(255, 255, 255, 12));
        g.fillRoundRect(x, y, width, height, 6, 6);
        g.setColor(values.get(values.size() - 1).getValue() >= values.get(0).getValue()
            ? theme().positive() : theme().negative());
        g.setStroke(new BasicStroke(2f));
        g.draw(path);
    }

    private List<DashboardWidgetType> displayedWidgets()
    {
        List<DashboardWidgetType> result = new ArrayList<>();
        for (DashboardWidgetType type : layout.getOrder())
        {
            if (editing || layout.isVisible(type))
            {
                result.add(type);
            }
        }
        return result;
    }

    void toggleOpen()
    {
        open = !open;
        if (open)
        {
            dataService.refreshBriefing();
        }
        else
        {
            editing = false;
            clearReorder();
        }
    }

    void close()
    {
        open = false;
        editing = false;
        slayerView = 0;
        slayerRecommendationPage = 0;
        clearReorder();
    }

    void toggleEditing()
    {
        editing = !editing;
        clearReorder();
        scroll = 0;
    }

    void toggleWidget(DashboardWidgetType type)
    {
        layout.toggle(type);
        layoutStore.save(layout);
    }

    void reloadLayout()
    {
        layout = layoutStore.load();
        scroll = 0;
        clearReorder();
    }

    void toggleSpan(DashboardWidgetType type)
    {
        layout.toggleSpan(type);
        layoutStore.save(layout);
    }

    void beginReorder(DashboardWidgetType moving)
    {
        draggingWidget = moving;
        dragTargetWidget = null;
    }

    void updateReorder(int x, int y)
    {
        DashboardWidgetType target = widgetAt(x, y);
        if (target == draggingWidget)
        {
            target = null;
        }
        dragTargetWidget = target;
        Rectangle bounds = target == null ? null : cardBounds.get(target);
        dragTargetAfter = bounds != null && y >= bounds.y + bounds.height / 2;
    }

    void commitReorder()
    {
        if (draggingWidget != null && dragTargetWidget != null)
        {
            layout.move(draggingWidget, dragTargetWidget, dragTargetAfter);
            layoutStore.save(layout);
        }
        clearReorder();
    }

    void clearReorder()
    {
        draggingWidget = null;
        dragTargetWidget = null;
        dragTargetAfter = false;
    }

    void scroll(int amount)
    {
        scroll = Math.max(0, scroll + amount);
    }

    DashboardWidgetType widgetAt(int x, int y)
    {
        for (Map.Entry<DashboardWidgetType, Rectangle> entry : cardBounds.entrySet())
        {
            if (entry.getValue().contains(x, y))
            {
                return entry.getKey();
            }
        }
        return null;
    }

    void activateWidget(DashboardWidgetType type, int mouseX, int mouseY)
    {
        Rectangle bounds = cardBounds.get(type);
        if (type == DashboardWidgetType.SLAYER && wikiButtonBounds.contains(mouseX, mouseY))
        {
            dataService.openSlayerWiki();
            return;
        }
        if (type == DashboardWidgetType.SLAYER && bossButtonBounds.contains(mouseX, mouseY))
        {
            if (slayerImageService.toggleBossVariant())
            {
                slayerView = 0;
                slayerRecommendationPage = 0;
                dataService.invalidate();
            }
            return;
        }
        if (type == DashboardWidgetType.DAILIES && bounds != null)
        {
            int line = (mouseY - bounds.y - 42) / 17;
            if (line >= 1)
            {
                dataService.toggleDaily(line - 1);
            }
        }
        else if (type == DashboardWidgetType.NEWS && bounds != null)
        {
            int line = (mouseY - bounds.y - 42) / 17;
            if (line >= 0)
            {
                dataService.openNews(line);
            }
        }
        else if (type == DashboardWidgetType.FARM_RUNS)
        {
            farmPage = (farmPage + 1) % Math.max(1, farmPageCount);
        }
        else if (type == DashboardWidgetType.GE_MARKET)
        {
            gePage = (gePage + 1) % Math.max(1, gePageCount);
        }
        else if (type == DashboardWidgetType.SLAYER)
        {
            if (slayerView == 0)
            {
                slayerView = 1;
            }
            else if (slayerView == 1)
            {
                slayerView = 2;
                slayerRecommendationPage = 0;
            }
            else
            {
                int pages = recommendationPageCount(slayerImageService.getLoadout());
                if (++slayerRecommendationPage >= pages)
                {
                    slayerView = 0;
                    slayerRecommendationPage = 0;
                }
            }
        }
    }

    boolean isOpen()
    {
        return open;
    }

    boolean isEditing()
    {
        return editing;
    }

    Rectangle getPanelBounds()
    {
        return new Rectangle(panelBounds);
    }

    Rectangle getCloseBounds()
    {
        return new Rectangle(closeBounds);
    }

    Rectangle getEditBounds()
    {
        return new Rectangle(editBounds);
    }

    private void clearBounds()
    {
        panelBounds = new Rectangle();
        cardBounds.clear();
    }

    private DashboardTheme theme()
    {
        DashboardTheme configured = config.dashboardTheme();
        return configured == null ? DashboardTheme.GIELINOR : configured;
    }

    private static Color alpha(Color color, int alpha)
    {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    private static String ellipsize(String value, FontMetrics metrics, int width)
    {
        if (metrics.stringWidth(value) <= width)
        {
            return value;
        }
        String suffix = "…";
        int end = value.length();
        while (end > 0 && metrics.stringWidth(value.substring(0, end) + suffix) > width)
        {
            end--;
        }
        return value.substring(0, end) + suffix;
    }
}
