package kz.clockweather.widget;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.provider.AlarmClock;

/** Finds the phone's own clock app, so a tap on the widget's clock opens it. */
final class ClockLauncher {

    /** Checked in order; the first one installed wins. Each is also listed under <queries> in the manifest. */
    static final String[] CLOCK_PACKAGES = {
            "com.android.deskclock",            // Xiaomi, AOSP
            "com.google.android.deskclock",     // Google Clock
            "com.sec.android.app.clockpackage", // Samsung
    };

    private ClockLauncher() {}

    /** The clock app's start screen; else whatever app shows alarms; else this app's settings. */
    static Intent intent(Context c) {
        PackageManager pm = c.getPackageManager();
        for (String pkg : CLOCK_PACKAGES) {
            Intent launch = pm.getLaunchIntentForPackage(pkg);
            if (launch != null) return launch;
        }
        Intent alarms = new Intent(AlarmClock.ACTION_SHOW_ALARMS);
        if (alarms.resolveActivity(pm) != null) return alarms;
        return new Intent(c, MainActivity.class);
    }

    static PendingIntent pendingIntent(Context c) {
        Intent i = intent(c).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, 1, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** For the status screen: which app a tap on the clock opens. */
    static String describe(Context c) {
        Intent i = intent(c);
        ComponentName own = new ComponentName(c, MainActivity.class);
        if (own.equals(i.getComponent())) return "настройки виджета (приложение часов не найдено)";
        PackageManager pm = c.getPackageManager();
        ResolveInfo ri = pm.resolveActivity(i, 0);
        if (ri == null) return "приложение часов";
        CharSequence label = ri.loadLabel(pm);
        return (label == null ? "" : label + " ") + "(" + ri.activityInfo.packageName + ")";
    }
}
