package kz.clockweather.widget;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Turns weather numbers into the short Russian texts shown on the widget. */
public final class WeatherText {

    static final long HOUR_MS = 3_600_000L;
    /** An hour counts as "wet" from this probability, or from WET_PCT_WITH_COND when the condition itself is precipitation. */
    static final int WET_PCT = 50;
    static final int WET_PCT_WITH_COND = 30;

    private WeatherText() {}

    public static String temp(double t) {
        long r = Math.round(t);
        if (r == 0) return "0°";
        return (r < 0 ? "−" + (-r) : String.valueOf(r)) + "°";
    }

    private static String up(String s) {
        return s == null ? "" : s.toUpperCase(Locale.ROOT);
    }

    public static boolean isPrecip(String condType) {
        String s = up(condType);
        return s.contains("RAIN") || s.contains("SNOW") || s.contains("SHOWER")
                || s.contains("THUNDER") || s.contains("HAIL") || s.contains("SLEET");
    }

    /** "Снег", "Дождь" ... chosen from the condition when it names precipitation, otherwise from the probability type. */
    public static String precipWord(String ptype, String condType) {
        String s = isPrecip(condType) ? up(condType) : up(ptype);
        if (s.contains("THUNDER")) return "Гроза";
        boolean snow = s.contains("SNOW");
        boolean rain = s.contains("RAIN");
        if (s.contains("FREEZING")) return "Ледяной дождь";
        if ((snow && rain) || s.contains("SLEET")) return "Мокрый снег";
        if (snow) return "Снег";
        if (rain || s.contains("SHOWER")) return "Дождь";
        if (s.contains("HAIL")) return "Град";
        return "Осадки";
    }

    static boolean wet(WeatherData.Hour h) {
        return h.pct >= WET_PCT || (isPrecip(h.condType) && h.pct >= WET_PCT_WITH_COND);
    }

    /** One line about precipitation in the next 12 hours: "Сейчас снег", "Снег с 14:00", "Без осадков". */
    public static String precipSummary(WeatherData d, long nowMs, ZoneId zone) {
        if (d == null) return "";
        if (d.hasCurrent && isPrecip(d.condType)) {
            return "Сейчас " + precipWord("", d.condType).toLowerCase(new Locale("ru"));
        }
        for (WeatherData.Hour h : d.hours) {
            if (h.startMs + HOUR_MS <= nowMs) continue;
            if (h.startMs > nowMs + 12 * HOUR_MS) break;
            if (!wet(h)) continue;
            String word = precipWord(h.ptype, h.condType);
            if (h.startMs <= nowMs) return word + " в этом часу";
            return word + " с " + hm(h.startMs, zone);
        }
        return d.hours.isEmpty() ? "" : "Без осадков";
    }

    /** Up to {@code max} hours for the chart, starting with the hour that is closest ahead of now. */
    public static List<WeatherData.Hour> chartHours(WeatherData d, long nowMs, int max) {
        List<WeatherData.Hour> out = new ArrayList<>();
        if (d == null) return out;
        for (WeatherData.Hour h : d.hours) {
            if (h.startMs + HOUR_MS / 2 <= nowMs) continue;
            out.add(h);
            if (out.size() == max) break;
        }
        return out;
    }

    public static String hm(long ms, ZoneId zone) {
        ZonedDateTime z = Instant.ofEpochMilli(ms).atZone(zone);
        return String.format(Locale.ROOT, "%02d:%02d", z.getHour(), z.getMinute());
    }

    public static String hourLabel(long ms, ZoneId zone) {
        return String.format(Locale.ROOT, "%02d", Instant.ofEpochMilli(ms).atZone(zone).getHour());
    }

    /** Condition in Russian: the text Google returned, or our own wording when it is missing. */
    public static String cond(String type, String apiText) {
        if (apiText != null && !apiText.trim().isEmpty()) return apiText.trim();
        String s = up(type);
        if (s.isEmpty()) return "";
        if (s.contains("THUNDER")) return "Гроза";
        if (s.contains("SNOW") && s.contains("RAIN")) return "Мокрый снег";
        if (s.contains("SNOW")) return "Снег";
        if (s.contains("HAIL")) return "Град";
        if (s.contains("RAIN") || s.contains("SHOWER")) return "Дождь";
        if (s.contains("FOG")) return "Туман";
        if (s.equals("CLEAR")) return "Ясно";
        if (s.equals("MOSTLY_CLEAR")) return "Малооблачно";
        if (s.equals("PARTLY_CLOUDY")) return "Переменная облачность";
        if (s.contains("WIND")) return "Ветрено";
        if (s.contains("CLOUDY")) return "Облачно";
        return "";
    }
}
