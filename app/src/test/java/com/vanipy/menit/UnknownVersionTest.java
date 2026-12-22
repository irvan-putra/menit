package com.vanipy.menit;

import static org.junit.Assert.*;
import android.app.AppOpsManager;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.view.View;
import android.view.ViewGroup;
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
import org.robolectric.shadows.ShadowApplicationPackageManager;

/** A package manager that cannot name this app's own version: the version line falls back. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, shadows = {UnknownVersionTest.NoVersion.class})
public class UnknownVersionTest {
    @Implements(className = "android.app.ApplicationPackageManager")
    public static class NoVersion extends ShadowApplicationPackageManager {
        @Implementation @Override public PackageInfo getPackageInfo(String packageName, int flags)
                throws PackageManager.NameNotFoundException {
            if ("com.vanipy.menit".equals(packageName)) {
                throw new PackageManager.NameNotFoundException(packageName);
            }
            return super.getPackageInfo(packageName, flags);
        }
    }

    private Context context() { return RuntimeEnvironment.getApplication(); }

    @Test public void anUnknownVersionShowsAQuestionMark() {
        AppOpsManager ops = (AppOpsManager) context().getSystemService(Context.APP_OPS_SERVICE);
        Shadows.shadowOf(ops).setMode(AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(), "com.vanipy.menit", AppOpsManager.MODE_ALLOWED);
        DemoMode.set(context(), false);
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertTrue("version falls back: " + texts(a.getWindow().getDecorView()),
                texts(a.getWindow().getDecorView()).toString().contains("Version ?"));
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
}
