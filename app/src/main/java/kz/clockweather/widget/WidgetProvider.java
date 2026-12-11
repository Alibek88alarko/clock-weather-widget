package kz.clockweather.widget;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.os.Bundle;

/** The home-screen widget. Android calls onUpdate every 30 minutes as a second heartbeat besides the job. */
public class WidgetProvider extends AppWidgetProvider {

    private static final long STALE_MS = 20 * 60_000L;

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        Scheduler.ensure(context);
        WidgetRenderer.update(context, manager, ids);
        WeatherData d = Prefs.cache(context);
        if (Prefs.hasKey(context) && (d == null || System.currentTimeMillis() - d.fetchedAt > STALE_MS)) {
            Scheduler.kick(context);
        }
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        WidgetRenderer.update(context, manager, new int[]{id});
    }

    @Override
    public void onEnabled(Context context) {
        Scheduler.ensure(context);
        if (Prefs.hasKey(context)) Scheduler.kick(context);
    }

    @Override
    public void onDisabled(Context context) {
        Scheduler.cancel(context);
    }
}
