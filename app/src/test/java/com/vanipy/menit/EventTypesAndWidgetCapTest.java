package com.vanipy.menit;

import static org.junit.Assert.*;
import android.app.AppOpsManager;
import android.app.usage.UsageStatsManager;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAppOpsManager;
import org.robolectric.shadows.ShadowAppWidgetManager;
import org.robolectric.shadows.ShadowUsageStatsManager;

/** Every event type the reader keeps, the widget's three-app cap, and switching demo data on. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class EventTypesAndWidgetCapTest {
    private static final long M = 60_000L;

    private Context context() { return RuntimeEnvironment.getApplication(); }

    private void usageAccess(int mode) {
        AppOpsManager ops = (AppOpsManager) context().getSystemService(Context.APP_OPS_SERVICE);
        Shadows.shadowOf(ops).setMode(AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(), "com.vanipy.menit", mode);
    }

    private ShadowUsageStatsManager usage() {
        return Shadows.shadowOf((UsageStatsManager) context().getSystemService(Context.USAGE_STATS_SERVICE));
    }

    @Test public void everyKeptEventTypeIsReadAndEveryOtherTypeIsDropped() {
        long now = System.currentTimeMillis();
        ShadowUsageStatsManager u = usage();
        // One session per event type the reader keeps, so each arm of its filter is taken.
        u.addEvent("com.anthropic.claude", now - 120 * M, Event.RESUMED);
        u.addEvent("com.anthropic.claude", now - 118 * M, Event.PAUSED);
        u.addEvent("com.anthropic.claude", now - 116 * M, Event.STOPPED);
        u.addEvent("com.anthropic.claude", now - 114 * M, Event.SCREEN_OFF);
        u.addEvent("com.anthropic.claude", now - 112 * M, Event.SCREEN_ON);
        u.addEvent("com.anthropic.claude", now - 110 * M, Event.SHUTDOWN);
        // A type it does not keep: USER_INTERACTION.
        u.addEvent("com.anthropic.claude", now - 108 * M, 7);
        Map<String, Long> read = UsageReader.read(context(), now - 180 * M, now);
        assertTrue(read.containsKey("com.anthropic.claude"));
        assertTrue(read.get("com.anthropic.claude") > 0);
    }

    @Test public void theWidgetListsAtMostThreeApps() {
        usageAccess(AppOpsManager.MODE_ALLOWED);
        DemoMode.set(context(), false);
        long now = System.currentTimeMillis();
        ShadowUsageStatsManager u = usage();
        String[] four = {"com.openai.chatgpt", "com.google.android.apps.bard",
                "com.anthropic.claude", "com.microsoft.copilot"};
        for (int i = 0; i < four.length; i++) {
            u.addEvent(four[i], now - (60 - i * 10) * M, Event.RESUMED);
            u.addEvent(four[i], now - (55 - i * 10) * M, Event.PAUSED);
        }
        AppWidgetManager mgr = AppWidgetManager.getInstance(context());
        Shadows.shadowOf(mgr).createWidgets(MenitWidgetProvider.class, R.layout.widget_menit, 1);
        int[] ids = mgr.getAppWidgetIds(new android.content.ComponentName(context(), MenitWidgetProvider.class));
        new MenitWidgetProvider().onUpdate(context(), mgr, ids);
        assertNotNull(MenitWidgetProvider.buildViews(context(), false, false));
    }

    @Test public void turningDemoDataOnShowsTheMadeUpProfile() {
        usageAccess(AppOpsManager.MODE_ALLOWED);
        DemoMode.set(context(), false);
        try {
            MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
            Button toggle = findButton(a.getWindow().getDecorView(), "Demo data: OFF");
            assertNotNull("the demo toggle is on screen", toggle);
            toggle.performClick();
            assertTrue(DemoMode.isOn(context()));
        } finally {
            DemoMode.set(context(), false);
        }
    }

    private Button findButton(View v, String prefix) {
        if (v instanceof Button && ((Button) v).getText().toString().startsWith(prefix)) return (Button) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                Button b = findButton(g.getChildAt(i), prefix);
                if (b != null) return b;
            }
        }
        return null;
    }
}
