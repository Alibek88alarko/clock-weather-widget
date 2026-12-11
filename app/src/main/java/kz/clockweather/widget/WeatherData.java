package kz.clockweather.widget;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Weather snapshot kept between refreshes. Plain Java so it can be unit-tested off the phone. */
public final class WeatherData {

    public static final class Hour {
        public long startMs;
        public double temp;
        public int pct;
        public String ptype = "";
        public String condType = "";
    }

    public long fetchedAt;
    public boolean hasCurrent;
    public double temp;
    public double feels;
    public String condType = "";
    public String condText = "";
    public boolean isDay = true;
    public final List<Hour> hours = new ArrayList<>();
    public long sunriseMs;
    public long sunsetMs;

    public String toJson() {
        try {
            JSONObject o = new JSONObject();
            o.put("fetchedAt", fetchedAt);
            o.put("hasCurrent", hasCurrent);
            o.put("temp", temp);
            o.put("feels", feels);
            o.put("condType", condType);
            o.put("condText", condText);
            o.put("isDay", isDay);
            o.put("sunriseMs", sunriseMs);
            o.put("sunsetMs", sunsetMs);
            JSONArray a = new JSONArray();
            for (Hour h : hours) {
                JSONObject j = new JSONObject();
                j.put("s", h.startMs);
                j.put("t", h.temp);
                j.put("p", h.pct);
                j.put("pt", h.ptype);
                j.put("c", h.condType);
                a.put(j);
            }
            o.put("hours", a);
            return o.toString();
        } catch (JSONException e) {
            return "{}";
        }
    }

    /** Returns null when there is nothing usable stored. */
    public static WeatherData fromJson(String s) {
        if (s == null || s.isEmpty()) return null;
        try {
            JSONObject o = new JSONObject(s);
            WeatherData d = new WeatherData();
            d.fetchedAt = o.optLong("fetchedAt", 0);
            d.hasCurrent = o.optBoolean("hasCurrent", false);
            d.temp = o.optDouble("temp", 0);
            d.feels = o.optDouble("feels", d.temp);
            d.condType = o.optString("condType", "");
            d.condText = o.optString("condText", "");
            d.isDay = o.optBoolean("isDay", true);
            d.sunriseMs = o.optLong("sunriseMs", 0);
            d.sunsetMs = o.optLong("sunsetMs", 0);
            JSONArray a = o.optJSONArray("hours");
            if (a != null) {
                for (int i = 0; i < a.length(); i++) {
                    JSONObject j = a.getJSONObject(i);
                    Hour h = new Hour();
                    h.startMs = j.optLong("s", 0);
                    h.temp = j.optDouble("t", 0);
                    h.pct = j.optInt("p", 0);
                    h.ptype = j.optString("pt", "");
                    h.condType = j.optString("c", "");
                    d.hours.add(h);
                }
            }
            return d;
        } catch (JSONException e) {
            return null;
        }
    }
}
