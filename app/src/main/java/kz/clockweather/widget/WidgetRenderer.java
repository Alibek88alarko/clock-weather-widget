package kz.clockweather.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/** Draws the widget. Which of the three layouts is used depends on the height the launcher reports. */
final class WidgetRenderer {

    static final int SMALL = 0;
    static final int MEDIUM = 1;
    static final int LARGE = 2;

    /** Height thresholds in dp. The medium layout needs about 176 dp, the large one about 380 dp. */
    static final int MEDIUM_FROM_DP = 176;
    static final int LARGE_FROM_DP = 380;

    private static final long STALE_MS = 90 * 60_000L;
    private static final int BAR_MAX_DP = 48;
    private static final int BAR_MIN_DP = 2;

    private static final int[] T = {R.id.t0, R.id.t1, R.id.t2, R.id.t3, R.id.t4, R.id.t5, R.id.t6, R.id.t7};
    private static final int[] BAR = {R.id.bar0, R.id.bar1, R.id.bar2, R.id.bar3, R.id.bar4, R.id.bar5, R.id.bar6, R.id.bar7};
    private static final int[] H = {R.id.h0, R.id.h1, R.id.h2, R.id.h3, R.id.h4, R.id.h5, R.id.h6, R.id.h7};

    private WidgetRenderer() {}

    static int pick(int heightDp) {
        if (heightDp <= 0) return MEDIUM;
        if (heightDp < MEDIUM_FROM_DP) return SMALL;
        if (heightDp < LARGE_FROM_DP) return MEDIUM;
        return LARGE;
    }

    /** Transparency percent (0 solid .. 100 invisible) to the 0..255 alpha of the background image. */
    static int backgroundAlpha(int transparencyPercent) {
        int t = Math.max(0, Math.min(100, transparencyPercent));
        return Math.round(255 * (100 - t) / 100f);
    }

    private static String name(int mode) {
        return mode == SMALL ? "полоска" : mode == MEDIUM ? "средний" : "большой";
    }

    static void updateAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        update(c, m, m.getAppWidgetIds(new ComponentName(c, WidgetProvider.class)));
    }

    static void update(Context c, AppWidgetManager m, int[] ids) {
        if (ids == null || ids.length == 0) {
            Prefs.setSizes(c, "");
            return;
        }
        WeatherData d = Prefs.cache(c);
        List<CalendarReader.Event> events = CalendarReader.next(c, 2);
        StringBuilder sizes = new StringBuilder();
        for (int id : ids) {
            Bundle o = m.getAppWidgetOptions(id);
            // Portrait size of a widget is (min width) x (max height).
            int w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
            int h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
            int mode = pick(h);
            m.updateAppWidget(id, build(c, mode, d, events));
            if (sizes.length() > 0) sizes.append('\n');
            sizes.append(w).append(" × ").append(h).append(" dp → ").append(name(mode));
        }
        Prefs.setSizes(c, sizes.toString());
    }

    static RemoteViews build(Context c, int mode, WeatherData d, List<CalendarReader.Event> events) {
        int layout = mode == SMALL ? R.layout.widget_small
                : mode == MEDIUM ? R.layout.widget_medium : R.layout.widget_large;
        RemoteViews rv = new RemoteViews(c.getPackageName(), layout);
        ZoneId zone = ZoneId.systemDefault();
        long now = System.currentTimeMillis();
        boolean has = d != null && d.hasCurrent;
        boolean stale = has && now - d.fetchedAt > STALE_MS;

        rv.setInt(R.id.bg, "setImageAlpha", backgroundAlpha(Prefs.transparency(c)));

        rv.setTextViewText(R.id.temp, has ? WeatherText.temp(d.temp) : "—");
        rv.setImageViewResource(R.id.icon, Icons.forCondition(has ? d.condType : "", !has || d.isDay));

        String summary;
        if (!has) summary = Prefs.hasKey(c) ? "Нет данных" : "Нужен ключ";
        else if (stale) summary = "Данные от " + WeatherText.hm(d.fetchedAt, zone);
        else summary = WeatherText.precipSummary(d, now, zone);
        rv.setTextViewText(R.id.precip, summary);
        rv.setViewVisibility(R.id.precip_icon, has && !stale && !summary.isEmpty() ? View.VISIBLE : View.GONE);

        if (mode == MEDIUM) {
            String cond = has ? WeatherText.cond(d.condType, d.condText) : "";
            String line = !has ? "Нажми, чтобы настроить"
                    : (cond.isEmpty() ? "" : cond + ", ") + "ощущается " + WeatherText.temp(d.feels);
            rv.setTextViewText(R.id.cond, line);

            boolean sun = has && d.sunriseMs != 0 && d.sunsetMs != 0;
            rv.setViewVisibility(R.id.sun_row, sun ? View.VISIBLE : View.GONE);
            if (sun) {
                rv.setTextViewText(R.id.sun, WeatherText.hm(d.sunriseMs, zone) + " – " + WeatherText.hm(d.sunsetMs, zone));
            }

            rv.setViewVisibility(R.id.event_row, events.isEmpty() ? View.GONE : View.VISIBLE);
            if (!events.isEmpty()) {
                CalendarReader.Event e = events.get(0);
                rv.setTextViewText(R.id.event, eventTime(e.beginMs, now, zone) + " " + e.title);
            }
        }

        if (mode == LARGE) {
            rv.setTextViewText(R.id.cond, has ? WeatherText.cond(d.condType, d.condText) : "Нажми, чтобы настроить");
            rv.setTextViewText(R.id.feels, has ? "ощущается " + WeatherText.temp(d.feels) : "");

            boolean sun = has && d.sunriseMs != 0 && d.sunsetMs != 0;
            rv.setViewVisibility(R.id.sunrise_row, sun ? View.VISIBLE : View.GONE);
            rv.setViewVisibility(R.id.sunset_row, sun ? View.VISIBLE : View.GONE);
            if (sun) {
                rv.setTextViewText(R.id.sunrise, "Восход " + WeatherText.hm(d.sunriseMs, zone));
                rv.setTextViewText(R.id.sunset, "Закат " + WeatherText.hm(d.sunsetMs, zone));
            }

            List<WeatherData.Hour> hours = WeatherText.chartHours(has ? d : null, now, T.length);
            boolean chart = !hours.isEmpty() && !stale;
            rv.setViewVisibility(R.id.chart, chart ? View.VISIBLE : View.GONE);
            rv.setViewVisibility(R.id.chart_caption, chart ? View.VISIBLE : View.GONE);
            if (chart) {
                for (int i = 0; i < T.length; i++) {
                    if (i < hours.size()) {
                        WeatherData.Hour h = hours.get(i);
                        int pct = Math.max(0, Math.min(100, h.pct));
                        rv.setTextViewText(T[i], WeatherText.temp(h.temp));
                        rv.setTextViewText(H[i], WeatherText.hourLabel(h.startMs, zone));
                        rv.setViewLayoutHeight(BAR[i], Math.max(BAR_MIN_DP, BAR_MAX_DP * pct / 100f),
                                TypedValue.COMPLEX_UNIT_DIP);
                    } else {
                        rv.setTextViewText(T[i], "");
                        rv.setTextViewText(H[i], "");
                        rv.setViewLayoutHeight(BAR[i], BAR_MIN_DP, TypedValue.COMPLEX_UNIT_DIP);
                    }
                }
            }

            rv.setViewVisibility(R.id.events, events.isEmpty() ? View.GONE : View.VISIBLE);
            rv.setViewVisibility(R.id.ev2_row, events.size() > 1 ? View.VISIBLE : View.GONE);
            if (!events.isEmpty()) {
                rv.setTextViewText(R.id.ev1_time, eventTime(events.get(0).beginMs, now, zone));
                rv.setTextViewText(R.id.ev1_title, events.get(0).title);
            }
            if (events.size() > 1) {
                rv.setTextViewText(R.id.ev2_time, eventTime(events.get(1).beginMs, now, zone));
                rv.setTextViewText(R.id.ev2_title, events.get(1).title);
            }
        }

        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        rv.setOnClickPendingIntent(R.id.root, open);
        rv.setOnClickPendingIntent(R.id.clock_area, ClockLauncher.pendingIntent(c));
        return rv;
    }

    /** "10:00" for today, "завтра 10:00" for an event on the next calendar day. */
    private static String eventTime(long beginMs, long nowMs, ZoneId zone) {
        LocalDate day = Instant.ofEpochMilli(beginMs).atZone(zone).toLocalDate();
        LocalDate today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate();
        String hm = WeatherText.hm(beginMs, zone);
        return day.equals(today) ? hm : "завтра " + hm;
    }
}
