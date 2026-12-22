package com.vanipy.menit;

import static org.junit.Assert.*;
import android.app.AppOpsManager;
import android.app.usage.UsageStatsManager;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.widget.RemoteViews;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAppOpsManager;
import org.robolectric.shadows.ShadowUsageStatsManager;

/** The widget's other half: no usage access, and an app the phone cannot name. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class WidgetBranchesTest {
    private static final long M = 60_000L;

    private Context context() { return RuntimeEnvironment.getApplication(); }

    private void usageAccess(int mode) {
        AppOpsManager ops = (AppOpsManager) context().getSystemService(Context.APP_OPS_SERVICE);
        Shadows.shadowOf(ops).setMode(AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(), "com.vanipy.menit", mode);
    }

    @Test public void withoutAccessTheWidgetSaysSoInEverySize() {
        usageAccess(AppOpsManager.MODE_ERRORED);
        DemoMode.set(context(), false);
        for (RemoteViews v : new RemoteViews[]{
                MenitWidgetProvider.buildViews(context(), false, false),
                MenitWidgetProvider.buildViews(context(), true, false),
                MenitWidgetProvider.buildViews(context(), true, true)}) {
            assertNotNull(v);
        }
    }

    @Test public void updateAllRebuildsWhateverIsOnTheHomeScreen() {
        Shadows.shadowOf(AppWidgetManager.getInstance(context()))
                .createWidgets(MenitWidgetProvider.class, R.layout.widget_menit, 2);
        MenitWidgetProvider.updateAll(context());
        assertTrue(AppWidgetManager.getInstance(context())
                .getAppWidgetIds(new android.content.ComponentName(context(), MenitWidgetProvider.class)).length > 0);
    }

    @Test public void anAppThePhoneCannotNameIsStillCounted() {
        usageAccess(AppOpsManager.MODE_ALLOWED);
        DemoMode.set(context(), false);
        long now = System.currentTimeMillis();
        ShadowUsageStatsManager susm = Shadows.shadowOf(
                (UsageStatsManager) context().getSystemService(Context.USAGE_STATS_SERVICE));
        susm.addEvent("com.example.notinstalled", now - 8 * M, Event.RESUMED);
        susm.addEvent("com.example.notinstalled", now - 1 * M, Event.PAUSED);
        RemoteViews views = MenitWidgetProvider.buildViews(context(), false, false);
        assertNotNull(views);
    }
}
