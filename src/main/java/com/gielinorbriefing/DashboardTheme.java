package com.gielinorbriefing;

import java.awt.Color;

public enum DashboardTheme
{
    GIELINOR("Gielinor", new Color(7, 11, 8), new Color(17, 24, 18),
        new Color(25, 35, 27), new Color(130, 108, 67), new Color(255, 220, 118),
        new Color(244, 242, 231), new Color(180, 182, 169),
        new Color(104, 225, 118), new Color(245, 111, 98)),

    RUNESCAPE("RuneScape Classic", new Color(31, 25, 18), new Color(64, 52, 36),
        new Color(86, 69, 45), new Color(153, 126, 76), new Color(255, 199, 55),
        new Color(255, 255, 255), new Color(205, 190, 157),
        new Color(80, 255, 80), new Color(255, 72, 62)),

    RUNELITE("RuneLite", new Color(18, 18, 18), new Color(37, 37, 37),
        new Color(48, 48, 48), new Color(94, 94, 94), new Color(255, 152, 31),
        new Color(238, 238, 238), new Color(172, 172, 172),
        new Color(95, 210, 112), new Color(235, 85, 78)),

    MIDNIGHT("Midnight", new Color(8, 12, 23), new Color(16, 24, 40),
        new Color(24, 35, 57), new Color(70, 96, 139), new Color(121, 193, 255),
        new Color(236, 243, 255), new Color(157, 174, 202),
        new Color(86, 221, 166), new Color(255, 103, 119));

    private final String label;
    private final Color background;
    private final Color card;
    private final Color cardTop;
    private final Color border;
    private final Color primary;
    private final Color text;
    private final Color muted;
    private final Color positive;
    private final Color negative;

    DashboardTheme(String label, Color background, Color card, Color cardTop, Color border,
        Color primary, Color text, Color muted, Color positive, Color negative)
    {
        this.label = label;
        this.background = background;
        this.card = card;
        this.cardTop = cardTop;
        this.border = border;
        this.primary = primary;
        this.text = text;
        this.muted = muted;
        this.positive = positive;
        this.negative = negative;
    }

    Color background() { return background; }
    Color card() { return card; }
    Color cardTop() { return cardTop; }
    Color border() { return border; }
    Color primary() { return primary; }
    Color text() { return text; }
    Color muted() { return muted; }
    Color positive() { return positive; }
    Color negative() { return negative; }

    @Override
    public String toString()
    {
        return label;
    }
}
