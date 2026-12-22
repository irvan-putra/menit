package com.vanipy.menit;

import static org.junit.Assert.*;
import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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

/** The usage-access button: the normal launch, and the fallback when the phone has no handler. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SettingsFallbackTest {
    private Context context() { return RuntimeEnvironment.getApplication(); }

    private MainActivity permissionScreen() {
        AppOpsManager ops = (AppOpsManager) context().getSystemService(Context.APP_OPS_SERVICE);
        Shadows.shadowOf(ops).setMode(AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(), "com.vanipy.menit", AppOpsManager.MODE_ERRORED);
        DemoMode.set(context(), false);
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test public void theButtonOpensTheSettingForThisApp() {
        MainActivity a = permissionScreen();
        findButton(a.getWindow().getDecorView(), "Open Usage access settings").performClick();
        Intent started = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(started);
        assertEquals(Settings.ACTION_USAGE_ACCESS_SETTINGS, started.getAction());
        assertEquals("package:com.vanipy.menit", String.valueOf(started.getData()));
    }

    @Test public void aPhoneWithNoHandlerFallsBackToThePlainSetting() {
        MainActivity a = permissionScreen();
        final List<Intent> tried = new ArrayList<>();
        a.launcher = intent -> {
            tried.add(intent);
            if (tried.size() == 1) throw new IllegalStateException("nothing handles " + intent.getAction());
        };
        findButton(a.getWindow().getDecorView(), "Open Usage access settings").performClick();
        assertEquals("the app intent, then the plain one", 2, tried.size());
        assertEquals("package:com.vanipy.menit", String.valueOf(tried.get(0).getData()));
        assertEquals(Settings.ACTION_USAGE_ACCESS_SETTINGS, tried.get(1).getAction());
        assertNull("the fallback carries no package", tried.get(1).getData());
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
}
