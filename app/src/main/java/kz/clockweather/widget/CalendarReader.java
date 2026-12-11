package kz.clockweather.widget;

import android.Manifest;
import android.content.ContentUris;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;

import java.util.ArrayList;
import java.util.List;

/** Reads the nearest timed events from the phone's calendar (Google Calendar syncs into it). */
final class CalendarReader {

    static final class Event {
        long beginMs;
        String title;
    }

    private static final long WINDOW_MS = 24 * 3_600_000L;

    private CalendarReader() {}

    static boolean permitted(Context c) {
        return c.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED;
    }

    /** Events that start within the next 24 hours, soonest first. Empty when switched off or not permitted. */
    static List<Event> next(Context c, int max) {
        List<Event> out = new ArrayList<>();
        if (!Prefs.calendarOn(c) || !permitted(c)) return out;
        long now = System.currentTimeMillis();
        Uri.Builder b = CalendarContract.Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(b, now);
        ContentUris.appendId(b, now + WINDOW_MS);
        String[] cols = {CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN};
        String where = CalendarContract.Instances.VISIBLE + "=1 AND "
                + CalendarContract.Instances.ALL_DAY + "=0 AND "
                + CalendarContract.Instances.BEGIN + ">=?";
        try (Cursor cur = c.getContentResolver().query(b.build(), cols, where,
                new String[]{String.valueOf(now)}, CalendarContract.Instances.BEGIN + " ASC")) {
            if (cur == null) return out;
            while (cur.moveToNext() && out.size() < max) {
                Event e = new Event();
                String t = cur.getString(0);
                e.title = (t == null || t.trim().isEmpty()) ? "Без названия" : t.trim();
                e.beginMs = cur.getLong(1);
                out.add(e);
            }
        } catch (RuntimeException e) {
            // Calendar provider missing or refused: show no events rather than break the widget.
        }
        return out;
    }
}
