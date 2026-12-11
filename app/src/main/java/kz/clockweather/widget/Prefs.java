package kz.clockweather.widget;

import android.content.Context;
import android.content.SharedPreferences;

import java.time.LocalDate;

/** Everything the app remembers: encrypted key, place, cached weather, counters for the status screen. */
final class Prefs {

    /** Local daily cap. Stays under the 10 000 free requests a month even in a 31-day month. */
    static final int DAILY_BUDGET = 290;

    static final double DEFAULT_LAT = 43.2389;
    static final double DEFAULT_LON = 76.8897;

    private Prefs() {}

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("cw", Context.MODE_PRIVATE);
    }

    // --- API key -----------------------------------------------------------

    static boolean hasKey(Context c) {
        return sp(c).contains("k");
    }

    /** Null when no key is stored or it cannot be decrypted. */
    static String apiKey(Context c) {
        String enc = sp(c).getString("k", null);
        if (enc == null) return null;
        try {
            return Secret.decrypt(enc);
        } catch (Exception e) {
            return null;
        }
    }

    static boolean setApiKey(Context c, String plain) {
        try {
            sp(c).edit().putString("k", Secret.encrypt(plain)).apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // --- Place -------------------------------------------------------------

    static double lat(Context c) {
        return parse(sp(c).getString("lat", null), DEFAULT_LAT);
    }

    static double lon(Context c) {
        return parse(sp(c).getString("lon", null), DEFAULT_LON);
    }

    static void setPlace(Context c, double lat, double lon) {
        sp(c).edit().putString("lat", String.valueOf(lat)).putString("lon", String.valueOf(lon)).apply();
    }

    private static double parse(String s, double def) {
        if (s == null) return def;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    // --- Calendar ----------------------------------------------------------

    static boolean calendarOn(Context c) {
        return sp(c).getBoolean("cal", false);
    }

    static void setCalendarOn(Context c, boolean on) {
        sp(c).edit().putBoolean("cal", on).apply();
    }

    // --- Look --------------------------------------------------------------

    /** Background transparency in percent: 0 = solid, 100 = no background at all. */
    static int transparency(Context c) {
        return Math.max(0, Math.min(100, sp(c).getInt("transp", 0)));
    }

    static void setTransparency(Context c, int percent) {
        sp(c).edit().putInt("transp", Math.max(0, Math.min(100, percent))).apply();
    }

    // --- Weather cache -----------------------------------------------------

    static WeatherData cache(Context c) {
        return WeatherData.fromJson(sp(c).getString("cache", null));
    }

    static void saveCache(Context c, WeatherData d) {
        sp(c).edit().putString("cache", d.toJson()).apply();
    }

    static long daysFetchedAt(Context c) {
        return sp(c).getLong("daysAt", 0);
    }

    static void setDaysFetchedAt(Context c, long ms) {
        sp(c).edit().putLong("daysAt", ms).apply();
    }

    // --- Status ------------------------------------------------------------

    static String error(Context c) {
        return sp(c).getString("err", null);
    }

    static void setError(Context c, String msg) {
        SharedPreferences.Editor e = sp(c).edit();
        if (msg == null) e.remove("err");
        else e.putString("err", msg);
        e.apply();
    }

    static String sizes(Context c) {
        return sp(c).getString("sizes", "");
    }

    static void setSizes(Context c, String s) {
        sp(c).edit().putString("sizes", s).apply();
    }

    // --- Request counter ---------------------------------------------------

    static int requestsToday(Context c) {
        SharedPreferences p = sp(c);
        return LocalDate.now().toString().equals(p.getString("reqDay", "")) ? p.getInt("reqN", 0) : 0;
    }

    static boolean budgetLeft(Context c, int needed) {
        return requestsToday(c) + needed <= DAILY_BUDGET;
    }

    static void countRequest(Context c) {
        String today = LocalDate.now().toString();
        int n = requestsToday(c) + 1;
        sp(c).edit().putString("reqDay", today).putInt("reqN", n).apply();
    }
}
