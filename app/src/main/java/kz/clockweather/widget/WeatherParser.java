package kz.clockweather.widget;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.Instant;

/** Reads Google Weather API responses (currentConditions, forecast/hours, forecast/days). */
public final class WeatherParser {

    private WeatherParser() {}

    public static void applyCurrent(JSONObject o, WeatherData d) {
        JSONObject t = o.optJSONObject("temperature");
        d.hasCurrent = t != null && t.has("degrees");
        d.temp = t != null ? t.optDouble("degrees", 0) : 0;
        JSONObject f = o.optJSONObject("feelsLikeTemperature");
        d.feels = f != null ? f.optDouble("degrees", d.temp) : d.temp;
        d.isDay = o.optBoolean("isDaytime", true);
        JSONObject wc = o.optJSONObject("weatherCondition");
        if (wc != null) {
            d.condType = wc.optString("type", "");
            JSONObject desc = wc.optJSONObject("description");
            d.condText = desc != null ? desc.optString("text", "") : "";
        }
    }

    public static void applyHours(JSONObject o, WeatherData d) {
        d.hours.clear();
        JSONArray a = o.optJSONArray("forecastHours");
        if (a == null) return;
        for (int i = 0; i < a.length(); i++) {
            JSONObject j = a.optJSONObject(i);
            if (j == null) continue;
            JSONObject interval = j.optJSONObject("interval");
            long start = interval != null ? parseTime(interval.optString("startTime", "")) : 0;
            if (start == 0) continue;
            WeatherData.Hour h = new WeatherData.Hour();
            h.startMs = start;
            JSONObject t = j.optJSONObject("temperature");
            h.temp = t != null ? t.optDouble("degrees", 0) : 0;
            JSONObject p = j.optJSONObject("precipitation");
            JSONObject prob = p != null ? p.optJSONObject("probability") : null;
            if (prob != null) {
                h.pct = prob.optInt("percent", 0);
                h.ptype = prob.optString("type", "");
            }
            JSONObject wc = j.optJSONObject("weatherCondition");
            if (wc != null) h.condType = wc.optString("type", "");
            d.hours.add(h);
        }
    }

    public static void applyDays(JSONObject o, WeatherData d) {
        JSONArray a = o.optJSONArray("forecastDays");
        if (a == null || a.length() == 0) return;
        JSONObject day = a.optJSONObject(0);
        JSONObject sun = day != null ? day.optJSONObject("sunEvents") : null;
        if (sun == null) return;
        d.sunriseMs = parseTime(sun.optString("sunriseTime", ""));
        d.sunsetMs = parseTime(sun.optString("sunsetTime", ""));
    }

    /** ISO-8601 instant ("2025-02-05T23:00:00Z") to epoch millis; 0 when absent or malformed. */
    static long parseTime(String iso) {
        if (iso == null || iso.isEmpty()) return 0;
        try {
            return Instant.parse(iso).toEpochMilli();
        } catch (RuntimeException e) {
            return 0;
        }
    }
}
