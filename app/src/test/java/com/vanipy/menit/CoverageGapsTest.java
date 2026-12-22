package com.vanipy.menit;

import static org.junit.Assert.*;
import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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

/**
 * The paths the render tests do not take: the demo profile, the settings intent, the widget update
 * loop, and usage events that are not a change of foreground app.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class CoverageGapsTest {
    private static final long M = 60_000L;

    private Context context() { return RuntimeEnvironment.getApplication(); }

    private void usageAccess(int mode) {
        AppOpsManager ops = (AppOpsManager) context().getSystemService(Context.APP_OPS_SERVICE);
        ShadowAppOpsManager saom = Shadows.shadowOf(ops);
        saom.setMode(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), "com.vanipy.menit", mode);
    }

    private ShadowUsageStatsManager usage() {
        return Shadows.shadowOf((UsageStatsManager) context().getSystemService(Context.USAGE_STATS_SERVICE));
    }

    private Button findButton(View root, String text) {
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View c = g.getChildAt(i);
                if (c instanceof Button && text.equals(((Button) c).getText().toString())) return (Button) c;
                Button r = findButton(c, text);
                if (r != null) return r;
            }
        }
        return null;
    }

    @Test public void usageEventsThatAreNotAChangeOfAppAreIgnored() {
        long now = System.currentTimeMillis();
        ShadowUsageStatsManager susm = usage();
        susm.addEvent("com.openai.chatgpt", now - 30 * M, Event.RESUMED);
        susm.addEvent("com.openai.chatgpt", now - 20 * M, UsageEvents.Event.SCREEN_INTERACTIVE);
        susm.addEvent("com.openai.chatgpt", now - 10 * M, Event.PAUSED);
        Map<String, Long> read = UsageReader.read(context(), now - 60 * M, now);
        assertTrue(read.containsKey("com.openai.chatgpt"));
        assertEquals(Long.valueOf(20 * M), read.get("com.openai.chatgpt"));
    }

    @Test public void theWidgetUpdatesEveryIdItIsGiven() {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context());
        ShadowAppWidgetManager smgr = Shadows.shadowOf(mgr);
        smgr.createWidgets(MenitWidgetProvider.class, R.layout.widget_menit, 3);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(context(), MenitWidgetProvider.class));
        assertTrue(ids.length > 0);
        new MenitWidgetProvider().onUpdate(context(), mgr, ids);
        Bundle options = new Bundle();
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 200);
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 300);
        new MenitWidgetProvider().onAppWidgetOptionsChanged(context(), mgr, ids[0], options);
        assertNotNull(MenitWidgetProvider.buildViews(context(), options));
        assertNotNull(MenitWidgetProvider.buildViews(context(), true, true));
    }

    @Test public void demoProfileRendersAndTheToggleSwitchesBack() {
        usageAccess(AppOpsManager.MODE_ALLOWED);
        DemoMode.set(context(), true);
        try {
            MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
            Button toggle = findButton(a.getWindow().getDecorView(),
                "Demo data: ON (made-up profile) - tap to switch back to your usage");
            assertNotNull("the demo toggle is on screen", toggle);
            toggle.performClick();
            assertFalse(DemoMode.isOn(context()));
        } finally {
            DemoMode.set(context(), false);
        }
    }
}
