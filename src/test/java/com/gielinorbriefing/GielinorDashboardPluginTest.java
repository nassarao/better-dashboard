package com.gielinorbriefing;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class GielinorDashboardPluginTest
{
    public static void main(String[] args) throws Exception
    {
        ExternalPluginManager.loadBuiltin(GielinorBriefingPlugin.class);
        RuneLite.main(args);
    }
}
