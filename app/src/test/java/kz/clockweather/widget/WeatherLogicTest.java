package kz.clockweather.widget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

/** Checks response parsing against the example payloads from Google's Weather API guides. */
public class WeatherLogicTest {

    private static final ZoneId ALMATY = ZoneOffset.ofHours(5);

    /** Trimmed copy of the currentConditions example from the documentation. */
    private static final String CURRENT = "{"
            + "\"currentTime\":\"2025-01-28T22:04:12.025273178Z\","
            + "\"timeZone\":{\"id\":\"America/Los_Angeles\"},"
            + "\"isDaytime\":true,"
            + "\"weatherCondition\":{\"iconBaseUri\":\"https://maps.gstatic.com/weather/v1/sunny\","
            + "\"description\":{\"text\":\"Sunny\",\"languageCode\":\"en\"},\"type\":\"CLEAR\"},"
            + "\"temperature\":{\"degrees\":13.7,\"unit\":\"CELSIUS\"},"
            + "\"feelsLikeTemperature\":{\"degrees\":13.1,\"unit\":\"CELSIUS\"},"
            + "\"relativeHumidity\":42,"
            + "\"precipitation\":{\"probability\":{\"percent\":0,\"type\":\"RAIN\"},"
            + "\"qpf\":{\"quantity\":0,\"unit\":\"MILLIMETERS\"}}"
            + "}";

    private static String hour(String start, double temp, int pct, String ptype, String cond) {
        return "{\"interval\":{\"startTime\":\"" + start + "\",\"endTime\":\"x\"},"
                + "\"displayDateTime\":{\"year\":2026,\"month\":11,\"day\":21,\"hours\":0,\"utcOffset\":\"18000s\"},"
                + "\"isDaytime\":true,"
                + "\"weatherCondition\":{\"description\":{\"text\":\"t\",\"languageCode\":\"ru\"},\"type\":\"" + cond + "\"},"
                + "\"temperature\":{\"degrees\":" + temp + ",\"unit\":\"CELSIUS\"},"
                + "\"precipitation\":{\"probability\":{\"percent\":" + pct + ",\"type\":\"" + ptype + "\"},"
                + "\"qpf\":{\"quantity\":0,\"unit\":\"MILLIMETERS\"}}}";
    }

    private static long at(String iso) {
        return Instant.parse(iso).toEpochMilli();
    }

    /** 21 Nov 2026, hours 07:00..16:00 Almaty time (02:00Z..11:00Z); snow from 14:00 local (09:00Z). */
    private static WeatherData sampleDay() throws Exception {
        StringBuilder sb = new StringBuilder("{\"forecastHours\":[");
        for (int h = 2; h <= 11; h++) {
            boolean snow = h >= 9;
            if (h > 2) sb.append(',');
            sb.append(hour(String.format("2026-11-21T%02d:00:00Z", h), -3 + (h - 2) * 0.3,
                    snow ? 80 : 10, snow ? "SNOW" : "RAIN", snow ? "LIGHT_SNOW" : "CLOUDY"));
        }
        sb.append("],\"timeZone\":{\"id\":\"Asia/Almaty\"}}");
        WeatherData d = new WeatherData();
        d.hasCurrent = true;
        d.temp = -3;
        d.condType = "CLOUDY";
        WeatherParser.applyHours(new JSONObject(sb.toString()), d);
        return d;
    }

    @Test
    public void parsesCurrentConditionsExample() throws Exception {
        WeatherData d = new WeatherData();
        WeatherParser.applyCurrent(new JSONObject(CURRENT), d);
        assertTrue(d.hasCurrent);
        assertEquals(13.7, d.temp, 1e-9);
        assertEquals(13.1, d.feels, 1e-9);
        assertEquals("CLEAR", d.condType);
        assertEquals("Sunny", d.condText);
        assertTrue(d.isDay);
    }

    @Test
    public void responseWithoutTemperatureIsNotUsable() throws Exception {
        WeatherData d = new WeatherData();
        WeatherParser.applyCurrent(new JSONObject("{\"isDaytime\":false}"), d);
        assertFalse(d.hasCurrent);
    }

    @Test
    public void parsesHoursWithTimesAndProbabilities() throws Exception {
        WeatherData d = sampleDay();
        assertEquals(10, d.hours.size());
        assertEquals(at("2026-11-21T02:00:00Z"), d.hours.get(0).startMs);
        assertEquals(10, d.hours.get(0).pct);
        assertEquals(80, d.hours.get(7).pct);
        assertEquals("SNOW", d.hours.get(7).ptype);
        assertEquals("LIGHT_SNOW", d.hours.get(7).condType);
    }

    @Test
    public void parsesSunEventsFromFirstDay() throws Exception {
        String days = "{\"forecastDays\":[{\"displayDate\":{\"year\":2026,\"month\":11,\"day\":21},"
                + "\"sunEvents\":{\"sunriseTime\":\"2026-11-21T01:56:00Z\",\"sunsetTime\":\"2026-11-21T11:21:00Z\"}}]}";
        WeatherData d = new WeatherData();
        WeatherParser.applyDays(new JSONObject(days), d);
        assertEquals("06:56", WeatherText.hm(d.sunriseMs, ALMATY));
        assertEquals("16:21", WeatherText.hm(d.sunsetMs, ALMATY));
    }

    @Test
    public void malformedTimeBecomesZero() {
        assertEquals(0, WeatherParser.parseTime("not a time"));
        assertEquals(0, WeatherParser.parseTime(""));
    }

    @Test
    public void formatsTemperatureWithRealMinusAndNoNegativeZero() {
        assertEquals("−3°", WeatherText.temp(-3.4));
        assertEquals("0°", WeatherText.temp(-0.4));
        assertEquals("13°", WeatherText.temp(12.5));
    }

    @Test
    public void summaryNamesFirstWetHour() throws Exception {
        WeatherData d = sampleDay();
        long now = at("2026-11-21T02:54:00Z"); // 07:54 local
        assertEquals("Снег с 14:00", WeatherText.precipSummary(d, now, ALMATY));
    }

    @Test
    public void summarySaysNowWhenItIsAlreadySnowing() throws Exception {
        WeatherData d = sampleDay();
        d.condType = "SNOW";
        assertEquals("Сейчас снег", WeatherText.precipSummary(d, at("2026-11-21T02:54:00Z"), ALMATY));
    }

    @Test
    public void summaryForWetCurrentHour() throws Exception {
        WeatherData d = sampleDay();
        assertEquals("Снег в этом часу", WeatherText.precipSummary(d, at("2026-11-21T09:20:00Z"), ALMATY));
    }

    @Test
    public void summaryWhenDry() throws Exception {
        WeatherData d = sampleDay();
        for (WeatherData.Hour h : d.hours) {
            h.pct = 5;
            h.condType = "CLEAR";
        }
        assertEquals("Без осадков", WeatherText.precipSummary(d, at("2026-11-21T02:54:00Z"), ALMATY));
    }

    @Test
    public void defaultRainTypeWithZeroPercentIsNotPrecipitation() throws Exception {
        // The API reports type RAIN with 0 percent on clear days; that must not read as rain.
        WeatherData d = new WeatherData();
        d.hasCurrent = true;
        d.condType = "CLEAR";
        WeatherParser.applyHours(new JSONObject("{\"forecastHours\":["
                + hour("2026-11-21T03:00:00Z", 1, 0, "RAIN", "CLEAR") + "]}"), d);
        assertEquals("Без осадков", WeatherText.precipSummary(d, at("2026-11-21T02:54:00Z"), ALMATY));
    }

    @Test
    public void precipWords() {
        assertEquals("Снег", WeatherText.precipWord("SNOW", "CLOUDY"));
        assertEquals("Дождь", WeatherText.precipWord("RAIN", "CLOUDY"));
        assertEquals("Мокрый снег", WeatherText.precipWord("RAIN_AND_SNOW", ""));
        assertEquals("Снег", WeatherText.precipWord("RAIN", "SNOW_SHOWERS"));
        assertEquals("Дождь", WeatherText.precipWord("", "SCATTERED_SHOWERS"));
        assertEquals("Гроза", WeatherText.precipWord("RAIN", "THUNDERSTORM"));
        assertEquals("Осадки", WeatherText.precipWord("", ""));
    }

    @Test
    public void chartStartsAtNearestUpcomingHour() throws Exception {
        WeatherData d = sampleDay();
        List<WeatherData.Hour> late = WeatherText.chartHours(d, at("2026-11-21T02:54:00Z"), 8);
        assertEquals(8, late.size());
        assertEquals("08", WeatherText.hourLabel(late.get(0).startMs, ALMATY));
        assertEquals("15", WeatherText.hourLabel(late.get(7).startMs, ALMATY));
        List<WeatherData.Hour> early = WeatherText.chartHours(d, at("2026-11-21T03:10:00Z"), 8);
        assertEquals("08", WeatherText.hourLabel(early.get(0).startMs, ALMATY));
    }

    @Test
    public void conditionTextPrefersApiThenFallsBack() {
        assertEquals("Облачно", WeatherText.cond("CLOUDY", "Облачно"));
        assertEquals("Облачно", WeatherText.cond("MOSTLY_CLOUDY", ""));
        assertEquals("Ясно", WeatherText.cond("CLEAR", null));
        assertEquals("", WeatherText.cond("", ""));
    }

    @Test
    public void cacheSurvivesRoundTrip() throws Exception {
        WeatherData d = sampleDay();
        d.fetchedAt = 123456789L;
        d.feels = -7.2;
        d.condText = "Облачно";
        d.isDay = false;
        d.sunriseMs = 11;
        d.sunsetMs = 22;
        WeatherData r = WeatherData.fromJson(d.toJson());
        assertNotNull(r);
        assertEquals(d.fetchedAt, r.fetchedAt);
        assertEquals(d.feels, r.feels, 1e-9);
        assertEquals("Облачно", r.condText);
        assertFalse(r.isDay);
        assertEquals(10, r.hours.size());
        assertEquals(d.hours.get(7).pct, r.hours.get(7).pct);
        assertEquals(d.hours.get(7).startMs, r.hours.get(7).startMs);
        assertEquals(22, r.sunsetMs);
    }

    @Test
    public void emptyOrBrokenCacheIsNull() {
        assertNull(WeatherData.fromJson(null));
        assertNull(WeatherData.fromJson(""));
        assertNull(WeatherData.fromJson("{broken"));
    }

    @Test
    public void readsGoogleErrorBody() {
        String body = "{\"error\":{\"code\":403,\"message\":\"Weather API has not been used in project 1 before or it is disabled.\","
                + "\"status\":\"PERMISSION_DENIED\"}}";
        assertEquals("PERMISSION_DENIED: Weather API has not been used in project 1 before or it is disabled.",
                WeatherClient.errorMessage(body));
        assertEquals("без описания", WeatherClient.errorMessage("<html>"));
    }

    @Test
    public void buildsRequestUrlsAsDocumented() throws Exception {
        assertEquals("https://weather.googleapis.com/v1/currentConditions:lookup?key=K%2B1"
                        + "&location.latitude=43.2389&location.longitude=76.8897&languageCode=ru",
                WeatherClient.url("currentConditions:lookup", "K+1", 43.2389, 76.8897, "&languageCode=ru"));
        assertEquals("https://weather.googleapis.com/v1/forecast/hours:lookup?key=K"
                        + "&location.latitude=-33.9000&location.longitude=18.4000&hours=12&pageSize=12",
                WeatherClient.url("forecast/hours:lookup", "K", -33.9, 18.4, "&hours=12&pageSize=12"));
    }
}
