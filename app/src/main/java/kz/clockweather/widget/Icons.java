package kz.clockweather.widget;

import java.util.Locale;

/** Picks a weather icon from the API's condition type (CLEAR, PARTLY_CLOUDY, LIGHT_SNOW ...). */
final class Icons {

    private Icons() {}

    static int forCondition(String type, boolean isDay) {
        String s = type == null ? "" : type.toUpperCase(Locale.ROOT);
        if (s.contains("THUNDER")) return R.drawable.ic_thunder;
        if (s.contains("SNOW") || s.contains("HAIL") || s.contains("SLEET")) return R.drawable.ic_snow;
        if (s.contains("RAIN") || s.contains("SHOWER")) return R.drawable.ic_rain;
        if (s.contains("FOG") || s.contains("MIST") || s.contains("HAZE")) return R.drawable.ic_fog;
        if (s.equals("CLEAR") || s.equals("MOSTLY_CLEAR")) {
            return isDay ? R.drawable.ic_clear_day : R.drawable.ic_clear_night;
        }
        if (s.equals("PARTLY_CLOUDY")) {
            return isDay ? R.drawable.ic_partly_day : R.drawable.ic_partly_night;
        }
        return R.drawable.ic_cloud;
    }
}
