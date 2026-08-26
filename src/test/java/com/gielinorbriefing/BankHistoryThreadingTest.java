package com.gielinorbriefing;

import java.lang.reflect.Field;
import net.runelite.client.callback.ClientThread;
import org.junit.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

public class BankHistoryThreadingTest
{
    @Test
    public void dispatchesSynchronizedBankRecordingToClientThread() throws Exception
    {
        GielinorBriefingPlugin plugin = new GielinorBriefingPlugin();
        ClientThread clientThread = immediateClientThread();
        DashboardDataService dataService = mock(DashboardDataService.class);
        inject(plugin, "clientThread", clientThread);
        inject(plugin, "dashboardDataService", dataService);

        plugin.queueBankRecording(true);

        verify(clientThread).invoke(any(Runnable.class));
        verify(dataService).bankSynchronized();
        verify(dataService, never()).recordHourlyBankValue();
    }

    @Test
    public void dispatchesHourlyBankRecordingToClientThread() throws Exception
    {
        GielinorBriefingPlugin plugin = new GielinorBriefingPlugin();
        ClientThread clientThread = immediateClientThread();
        DashboardDataService dataService = mock(DashboardDataService.class);
        inject(plugin, "clientThread", clientThread);
        inject(plugin, "dashboardDataService", dataService);

        plugin.queueBankRecording(false);

        verify(clientThread).invoke(any(Runnable.class));
        verify(dataService).recordHourlyBankValue();
        verify(dataService, never()).bankSynchronized();
    }

    private static ClientThread immediateClientThread()
    {
        ClientThread clientThread = mock(ClientThread.class);
        org.mockito.Mockito.doAnswer(invocation ->
        {
            invocation.<Runnable>getArgument(0).run();
            return null;
        }).when(clientThread).invoke(any(Runnable.class));
        return clientThread;
    }

    private static void inject(Object target, String name, Object value) throws Exception
    {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
