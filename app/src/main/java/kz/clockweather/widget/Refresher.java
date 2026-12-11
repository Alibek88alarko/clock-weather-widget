package kz.clockweather.widget;

import android.content.Context;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Fetches the weather and redraws the widgets. Call from a background thread only. */
final class Refresher {

    private static final Object LOCK = new Object();
    /** Skip a scheduled fetch when the cache is younger than this (two triggers firing close together). */
    private static final long MIN_GAP_MS = 10 * 60_000L;
    private static final long DAYS_GAP_MS = 6 * 3_600_000L;

    private Refresher() {}

    static void refresh(Context ctx, boolean force) {
        Context app = ctx.getApplicationContext();
        synchronized (LOCK) {
            try {
                fetch(app, force);
            } catch (RuntimeException e) {
                Prefs.setError(app, "Сбой приложения: " + e.getClass().getSimpleName());
            }
            WidgetRenderer.updateAll(app);
        }
    }

    private static void fetch(Context app, boolean force) {
        String key = Prefs.apiKey(app);
        if (key == null) {
            Prefs.setError(app, Prefs.hasKey(app)
                    ? "Сохранённый ключ не читается, вставь его заново"
                    : "Ключ не задан");
            return;
        }
        long now = System.currentTimeMillis();
        WeatherData old = Prefs.cache(app);
        if (!force && old != null && now - old.fetchedAt < MIN_GAP_MS) return;
        if (!Prefs.budgetLeft(app, 2)) {
            Prefs.setError(app, "Дневной лимит приложения (" + Prefs.DAILY_BUDGET + " запросов) исчерпан, продолжу завтра");
            return;
        }

        double lat = Prefs.lat(app);
        double lon = Prefs.lon(app);
        WeatherData d = new WeatherData();
        try {
            Prefs.countRequest(app);
            WeatherParser.applyCurrent(WeatherClient.current(key, lat, lon), d);
            Prefs.countRequest(app);
            WeatherParser.applyHours(WeatherClient.hours(key, lat, lon, 12), d);
        } catch (WeatherClient.ApiException e) {
            Prefs.setError(app, "Google ответил " + e.code + ": " + e.getMessage());
            return;
        } catch (Exception e) {
            String m = e.getMessage();
            Prefs.setError(app, "Нет связи: " + e.getClass().getSimpleName() + (m != null ? " (" + m + ")" : ""));
            return;
        }
        if (!d.hasCurrent) {
            Prefs.setError(app, "В ответе Google нет температуры для этой точки");
            return;
        }

        // Sunrise and sunset change slowly: ask a few times a day, not on every refresh.
        boolean haveToday = old != null && old.sunriseMs != 0 && sameLocalDay(old.sunriseMs, now);
        boolean needDays = force || !haveToday || now - Prefs.daysFetchedAt(app) > DAYS_GAP_MS;
        if (needDays && Prefs.budgetLeft(app, 1)) {
            try {
                Prefs.countRequest(app);
                WeatherParser.applyDays(WeatherClient.days(key, lat, lon), d);
                Prefs.setDaysFetchedAt(app, now);
            } catch (Exception e) {
                // Not fatal: current weather is already in hand, keep the previous sun times.
            }
        }
        if (d.sunriseMs == 0 && old != null) {
            d.sunriseMs = old.sunriseMs;
            d.sunsetMs = old.sunsetMs;
        }

        d.fetchedAt = now;
        Prefs.saveCache(app, d);
        Prefs.setError(app, null);
    }

    private static boolean sameLocalDay(long aMs, long bMs) {
        ZoneId z = ZoneId.systemDefault();
        LocalDate a = Instant.ofEpochMilli(aMs).atZone(z).toLocalDate();
        LocalDate b = Instant.ofEpochMilli(bMs).atZone(z).toLocalDate();
        return a.equals(b);
    }
}
