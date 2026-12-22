package com.vanipy.menit;

import static org.junit.Assert.*;
import android.app.AppOpsManager;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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
import org.robolectric.shadows.ShadowAppOpsManager;
import org.robolectric.shadows.ShadowUsageStatsManager;

/** The permission screen's button, and an app the catalog has never heard of. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class PermissionAndGhostTest {
    private static final long M = 60_000L;

    private Context context() { return RuntimeEnvironment.getApplication(); }

    private void usageAccess(int mode) {
        AppOpsManager ops = (AppOpsManager) context().getSystemService(Context.APP_OPS_SERVICE);
        Shadows.shadowOf(ops).setMode(AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(), "com.vanipy.menit", mode);
    }

    private static List<String> texts(View v) {
        List<String> out = new ArrayList<>();
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) out.addAll(texts(g.getChildAt(i)));
        }
        return out;
    }

    @Test public void thePermissionScreenOpensTheUsageAccessSetting() {
        usageAccess(AppOpsManager.MODE_ERRORED);
        DemoMode.set(context(), false);
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Button go = null;
        for (String t : texts(a.getWindow().getDecorView())) {
            if (t.startsWith("Open Usage access settings")) break;
        }
        ViewGroup root = (ViewGroup) a.getWindow().getDecorView();
        go = findButton(root, "Open Usage access settings");
        assertNotNull("the settings button is on screen", go);
        go.performClick();
        Intent started = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(started);
        assertEquals(Settings.ACTION_USAGE_ACCESS_SETTINGS, started.getAction());
    }

    private Button findButton(View v, String label) {
        if (v instanceof Button && label.equals(((Button) v).getText().toString())) return (Button) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                Button b = findButton(g.getChildAt(i), label);
                if (b != null) return b;
            }
        }
        return null;
    }

    @Test public void anAppTheCatalogDoesNotKnowStillGetsABar() {
        usageAccess(AppOpsManager.MODE_ALLOWED);
        DemoMode.set(context(), false);
        long now = System.currentTimeMillis();
        ShadowUsageStatsManager susm = Shadows.shadowOf(
                (UsageStatsManager) context().getSystemService(Context.USAGE_STATS_SERVICE));
        susm.addEvent("com.example.ghost", now - 40 * M, Event.RESUMED);
        susm.addEvent("com.example.ghost", now - 10 * M, Event.PAUSED);
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        List<String> shown = texts(a.getWindow().getDecorView());
        assertFalse(shown.isEmpty());
        assertTrue(shown.toString().contains("AI"));
    }
}
