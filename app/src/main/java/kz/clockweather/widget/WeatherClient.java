package kz.clockweather.widget;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Thin client for the Google Maps Platform Weather API. One call = one request against the quota. */
final class WeatherClient {

    private static final String BASE = "https://weather.googleapis.com/v1/";

    static final class ApiException extends IOException {
        final int code;

        ApiException(int code, String message) {
            super(message);
            this.code = code;
        }
    }

    private WeatherClient() {}

    static JSONObject current(String key, double lat, double lon) throws IOException {
        // languageCode is documented for this method; it gives the condition text in Russian.
        return get(url("currentConditions:lookup", key, lat, lon, "&languageCode=ru"));
    }

    static JSONObject hours(String key, double lat, double lon, int hours) throws IOException {
        return get(url("forecast/hours:lookup", key, lat, lon, "&hours=" + hours + "&pageSize=" + hours));
    }

    static JSONObject days(String key, double lat, double lon) throws IOException {
        return get(url("forecast/days:lookup", key, lat, lon, "&days=1&pageSize=1"));
    }

    /** Units are left at the API default, which is metric. */
    static String url(String path, String key, double lat, double lon, String extra) throws IOException {
        return BASE + path
                + "?key=" + URLEncoder.encode(key, "UTF-8")
                + String.format(Locale.US, "&location.latitude=%.4f&location.longitude=%.4f", lat, lon)
                + extra;
    }

    private static JSONObject get(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(15_000);
            c.setReadTimeout(20_000);
            c.setRequestProperty("Accept", "application/json");
            int code = c.getResponseCode();
            String body = readAll(code >= 400 ? c.getErrorStream() : c.getInputStream());
            if (code != 200) throw new ApiException(code, errorMessage(body));
            try {
                return new JSONObject(body);
            } catch (JSONException e) {
                throw new IOException("ответ не разобран");
            }
        } finally {
            c.disconnect();
        }
    }

    /** Google errors look like {"error":{"code":403,"message":"...","status":"PERMISSION_DENIED"}}. */
    static String errorMessage(String body) {
        try {
            JSONObject err = new JSONObject(body).optJSONObject("error");
            if (err != null) {
                String status = err.optString("status", "");
                String msg = err.optString("message", "");
                if (msg.length() > 160) msg = msg.substring(0, 160) + "…";
                return status.isEmpty() ? msg : status + ": " + msg;
            }
        } catch (JSONException ignored) {
            // fall through to the generic text
        }
        return "без описания";
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) return "";
        try (InputStream is = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0) out.write(buf, 0, n);
            return out.toString(StandardCharsets.UTF_8.name());
        }
    }
}
