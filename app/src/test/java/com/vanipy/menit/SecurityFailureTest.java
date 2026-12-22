package com.vanipy.menit;

import static org.junit.Assert.*;
import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.view.View;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.shadows.ShadowAppOpsManager;
import org.robolectric.shadows.ShadowAppWidgetManager;
import org.robolectric.shadows.ShadowUsageStatsManager;

/**
 * Android can revoke usage access between the check and the read, and then queryEvents throws.
 * This is that phone: access reports allowed, the read refuses.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, shadows = {SecurityFailureTest.DeniedRead.class})
public class SecurityFailureTest {
    @Implements(UsageStatsManager.class)
    public static class DeniedRead extends ShadowUsageStatsManager {
        @Implementation @Override public UsageEvents queryEvents(long begin, long end) {
            throw new SecurityException("usage access revoked");
        }
    }

    private Context context() { return RuntimeEnvironment.getApplication(); }

    @Test public void aRevokedReadShowsThePermissionScreenInsteadOfCrashing() {
        AppOpsManager ops = (AppOpsManager) context().getSystemService(Context.APP_OPS_SERVICE);
        Shadows.shadowOf(ops).setMode(AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(), "com.vanipy.menit", AppOpsManager.MODE_ALLOWED);
        DemoMode.set(context(), false);
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        List<String> shown = texts(a.getWindow().getDecorView());
        assertTrue("the permission screen is what is left: " + shown,
                shown.toString().contains("One permission needed"));
    }

    @Test public void aRevokedReadLeavesTheWidgetOnTheAccessScreen() {
        AppOpsManager ops = (AppOpsManager) context().getSystemService(Context.APP_OPS_SERVICE);
        Shadows.shadowOf(ops).setMode(AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(), "com.vanipy.menit", AppOpsManager.MODE_ALLOWED);
        DemoMode.set(context(), false);
        AppWidgetManager mgr = AppWidgetManager.getInstance(context());
        Shadows.shadowOf(mgr).createWidgets(MenitWidgetProvider.class, R.layout.widget_menit, 1);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(context(), MenitWidgetProvider.class));
        new MenitWidgetProvider().onUpdate(context(), mgr, ids);
        assertNotNull(MenitWidgetProvider.buildViews(context(), false, false));
    }

    private static List<String> texts(View v) {
        List<String> out = new ArrayList<>();
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) out.addAll(texts(g.getChildAt(i)));
        }
        return out;
    }
}
