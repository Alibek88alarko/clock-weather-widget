package kz.clockweather.widget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.os.Bundle;
import android.content.Context;
import android.provider.AlarmClock;
import android.content.IntentFilter;
import android.content.Intent;
import android.content.ComponentName;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.RemoteViews;
import android.widget.SeekBar;
import android.widget.TextView;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowPackageManager;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

/**
 * Inflates each widget layout the way a launcher does (RemoteViews.apply on real Android framework code),
 * binds sample data and saves a picture to app/build/widget-renders so the result can be looked at.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ru-rRU-w412dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WidgetRenderTest {

    private static final long HOUR = 3_600_000L;
    private Context c;
    private TimeZone savedZone;

    @Before
    public void setUp() {
        savedZone = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("GMT+05:00"));
        // The simulated device starts in 1970; give its clock the real time so the pictures look right.
        SystemClock.setCurrentTimeMillis(java.time.Instant.now().toEpochMilli());
        c = RuntimeEnvironment.getApplication();
    }

    @After
    public void tearDown() {
        TimeZone.setDefault(savedZone);
    }

    private static WeatherData sample() {
        long now = System.currentTimeMillis();
        long thisHour = now - now % HOUR;
        WeatherData d = new WeatherData();
        d.fetchedAt = now;
        d.hasCurrent = true;
        d.temp = -3.2;
        d.feels = -7.4;
        d.condType = "CLOUDY";
        d.condText = "Облачно";
        d.isDay = true;
        int[] pct = {5, 5, 5, 10, 20, 35, 55, 80, 70, 60, 40, 20};
        for (int i = 0; i < pct.length; i++) {
            WeatherData.Hour h = new WeatherData.Hour();
            h.startMs = thisHour + i * HOUR;
            h.temp = -3 + i * 0.4;
            h.pct = pct[i];
            h.ptype = "SNOW";
            h.condType = pct[i] >= 50 ? "LIGHT_SNOW" : "CLOUDY";
            d.hours.add(h);
        }
        d.sunriseMs = thisHour - 2 * HOUR + 56 * 60_000L;
        d.sunsetMs = thisHour + 8 * HOUR + 21 * 60_000L;
        return d;
    }

    private static List<CalendarReader.Event> events(int n) {
        long now = System.currentTimeMillis();
        List<CalendarReader.Event> out = new ArrayList<>();
        String[] titles = {"Встреча с заказчиком по монтажу", "Тренировка"};
        for (int i = 0; i < n; i++) {
            CalendarReader.Event e = new CalendarReader.Event();
            e.beginMs = now + (i + 1) * 2 * HOUR;
            e.title = titles[i];
            out.add(e);
        }
        return out;
    }

    private int px(int dp) {
        return Math.round(dp * c.getResources().getDisplayMetrics().density);
    }

    /** Applies the RemoteViews inside a real window so the clocks tick, lays it out and draws it to a file. */
    private View render(RemoteViews rv, int widthDp, int heightDp, String file) throws Exception {
        Activity a = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout host = new FrameLayout(a);
        View v = rv.apply(c, host);
        host.addView(v, new FrameLayout.LayoutParams(px(widthDp), px(heightDp)));
        a.setContentView(host, new ViewGroup.LayoutParams(px(widthDp), px(heightDp)));
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        int w = px(widthDp);
        int h = px(heightDp);
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(b);
        canvas.drawColor(0xFF5F7A99);
        v.draw(canvas);
        File dir = new File("build/widget-renders");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, file))) {
            assertTrue(b.compress(Bitmap.CompressFormat.PNG, 100, out));
        }
        return v;
    }

    private static String text(View root, int id) {
        TextView t = root.findViewById(id);
        assertNotNull("view missing in layout", t);
        return t.getText().toString();
    }

    /** Fails when any visible view sticks out of the widget, i.e. the layout does not fit the given size. */
    private static void assertFitsInside(View root) {
        assertInside(root, root, 0, 0);
    }

    private static void assertInside(View root, View v, int left, int top) {
        if (v.getVisibility() != View.VISIBLE) return;
        assertTrue("sticks out at the bottom: " + v, top + v.getHeight() <= root.getHeight() + 1);
        assertTrue("sticks out at the right: " + v, left + v.getWidth() <= root.getWidth() + 1);
        assertTrue("sticks out at the top/left: " + v, top >= -1 && left >= -1);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View child = g.getChildAt(i);
                assertInside(root, child, left + child.getLeft(), top + child.getTop());
            }
        }
    }

    @Test
    public void picksLayoutByHeight() {
        assertEquals(WidgetRenderer.SMALL, WidgetRenderer.pick(92));
        assertEquals(WidgetRenderer.SMALL, WidgetRenderer.pick(175));
        assertEquals(WidgetRenderer.MEDIUM, WidgetRenderer.pick(176));
        assertEquals(WidgetRenderer.MEDIUM, WidgetRenderer.pick(379));
        assertEquals(WidgetRenderer.LARGE, WidgetRenderer.pick(380));
        assertEquals(WidgetRenderer.MEDIUM, WidgetRenderer.pick(0));
    }

    @Test
    public void smallLayoutShowsWeather() throws Exception {
        WeatherData d = sample();
        View v = render(WidgetRenderer.build(c, WidgetRenderer.SMALL, d, events(0)), 380, 92, "small.png");
        assertEquals("−3°", text(v, R.id.temp));
        assertTrue(text(v, R.id.precip).startsWith("Снег с "));
        assertFitsInside(v);
    }

    @Test
    public void mediumLayoutAtItsMinimumHeight() throws Exception {
        WeatherData d = sample();
        View v = render(WidgetRenderer.build(c, WidgetRenderer.MEDIUM, d, events(1)),
                380, WidgetRenderer.MEDIUM_FROM_DP, "medium_min.png");
        assertEquals("−3°", text(v, R.id.temp));
        assertEquals("Облачно, ощущается −7°", text(v, R.id.cond));
        assertTrue(text(v, R.id.event).endsWith("Встреча с заказчиком по монтажу"));
        assertEquals(View.VISIBLE, v.findViewById(R.id.sun_row).getVisibility());
        assertFitsInside(v);
    }

    @Test
    public void mediumLayoutTypicalHeight() throws Exception {
        View v = render(WidgetRenderer.build(c, WidgetRenderer.MEDIUM, sample(), events(1)), 380, 200, "medium.png");
        assertFitsInside(v);
    }

    @Test
    public void largeLayoutAtItsMinimumHeight() throws Exception {
        WeatherData d = sample();
        View v = render(WidgetRenderer.build(c, WidgetRenderer.LARGE, d, events(2)),
                380, WidgetRenderer.LARGE_FROM_DP, "large_min.png");
        assertEquals("Облачно", text(v, R.id.cond));
        assertEquals("ощущается −7°", text(v, R.id.feels));
        assertTrue(text(v, R.id.sunrise).startsWith("Восход "));
        assertEquals("Тренировка", text(v, R.id.ev2_title));
        // Bars follow the probabilities of the eight charted hours.
        List<WeatherData.Hour> hours = WeatherText.chartHours(d, System.currentTimeMillis(), 8);
        int[] bars = {R.id.bar0, R.id.bar1, R.id.bar2, R.id.bar3, R.id.bar4, R.id.bar5, R.id.bar6, R.id.bar7};
        for (int i = 0; i < bars.length; i++) {
            int expected = Math.round(Math.max(2f, 48f * hours.get(i).pct / 100f)
                    * c.getResources().getDisplayMetrics().density);
            assertEquals("bar " + i, expected, v.findViewById(bars[i]).getHeight(), 2);
        }
        assertFitsInside(v);
    }

    @Test
    public void largeLayoutTallWidget() throws Exception {
        View v = render(WidgetRenderer.build(c, WidgetRenderer.LARGE, sample(), events(2)), 380, 480, "large.png");
        assertFitsInside(v);
    }

    @Test
    public void narrowWidgetStillFits() throws Exception {
        View v = render(WidgetRenderer.build(c, WidgetRenderer.MEDIUM, sample(), events(1)), 300, 200, "medium_narrow.png");
        assertFitsInside(v);
    }

    @Test
    public void withoutKeyTheWidgetAsksForIt() throws Exception {
        View small = render(WidgetRenderer.build(c, WidgetRenderer.SMALL, null, events(0)), 380, 92, "small_nokey.png");
        assertEquals("—", text(small, R.id.temp));
        assertEquals("Нужен ключ", text(small, R.id.precip));
        View large = render(WidgetRenderer.build(c, WidgetRenderer.LARGE, null, events(0)), 380, 420, "large_nokey.png");
        assertEquals(View.GONE, large.findViewById(R.id.chart).getVisibility());
        assertEquals(View.GONE, large.findViewById(R.id.events).getVisibility());
    }

    @Test
    public void staleDataIsLabelled() throws Exception {
        WeatherData d = sample();
        d.fetchedAt = System.currentTimeMillis() - 3 * HOUR;
        View v = render(WidgetRenderer.build(c, WidgetRenderer.SMALL, d, events(0)), 380, 92, "small_stale.png");
        assertTrue(text(v, R.id.precip).startsWith("Данные от "));
    }

    @Test
    public void settingsScreenOpensWithoutKey() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        TextView state = a.findViewById(R.id.key_state);
        assertEquals("Ключа пока нет. Вставь его сюда.", state.getText().toString());
        TextView status = a.findViewById(R.id.status);
        assertTrue(status.getText().toString().contains("Погода ещё не загружалась"));
        TextView lat = a.findViewById(R.id.lat_field);
        assertEquals("43.2389", lat.getText().toString());
    }

    @Test
    public void providerSchedulesRefreshAndFollowsWidgetHeight() {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int id = Shadows.shadowOf(m).createWidget(WidgetProvider.class, R.layout.widget_medium);
        WidgetProvider provider = new WidgetProvider();
        provider.onUpdate(c, m, new int[]{id});
        assertTrue("periodic job must be scheduled", Scheduler.scheduled(c));

        Bundle strip = new Bundle();
        strip.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 380);
        strip.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 96);
        m.updateAppWidgetOptions(id, strip);
        provider.onAppWidgetOptionsChanged(c, m, id, strip);
        assertEquals("380 × 96 dp → полоска", Prefs.sizes(c));

        Bundle tall = new Bundle();
        tall.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 380);
        tall.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 430);
        m.updateAppWidgetOptions(id, tall);
        provider.onAppWidgetOptionsChanged(c, m, id, tall);
        assertEquals("380 × 430 dp → большой", Prefs.sizes(c));
        assertNotNull(Shadows.shadowOf(m).getViewFor(id).findViewById(R.id.chart));
    }

    @Test
    public void backgroundIsSolidByDefault() throws Exception {
        assertEquals(0, Prefs.transparency(c));
        View v = render(WidgetRenderer.build(c, WidgetRenderer.MEDIUM, sample(), events(1)), 380, 200, "alpha_000.png");
        assertEquals(255, ((ImageView) v.findViewById(R.id.bg)).getImageAlpha());
    }

    @Test
    public void transparencySettingFadesOnlyTheBackground() throws Exception {
        assertEquals(255, WidgetRenderer.backgroundAlpha(0));
        assertEquals(128, WidgetRenderer.backgroundAlpha(50));
        assertEquals(0, WidgetRenderer.backgroundAlpha(100));
        int[] modes = {WidgetRenderer.SMALL, WidgetRenderer.MEDIUM, WidgetRenderer.LARGE};
        int[] heights = {92, 200, 420};
        Prefs.setTransparency(c, 50);
        for (int i = 0; i < modes.length; i++) {
            View v = render(WidgetRenderer.build(c, modes[i], sample(), events(2)), 380, heights[i], "alpha_050_" + i + ".png");
            assertEquals(128, ((ImageView) v.findViewById(R.id.bg)).getImageAlpha());
            assertEquals("\u22123°", text(v, R.id.temp));
            assertEquals(1f, v.findViewById(R.id.temp).getAlpha(), 0f);
        }
        Prefs.setTransparency(c, 100);
        View clear = render(WidgetRenderer.build(c, WidgetRenderer.MEDIUM, sample(), events(1)), 380, 200, "alpha_100.png");
        assertEquals(0, ((ImageView) clear.findViewById(R.id.bg)).getImageAlpha());
    }

    @Test
    public void settingsSliderStoresTransparency() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        SeekBar bar = a.findViewById(R.id.alpha_bar);
        TextView label = a.findViewById(R.id.alpha_label);
        assertEquals("Прозрачность фона виджета: 0%", label.getText().toString());
        bar.setProgress(12);
        assertEquals("Прозрачность фона виджета: 60%", label.getText().toString());
        Prefs.setTransparency(a, bar.getProgress() * MainActivity.ALPHA_STEP);
        assertEquals(60, Prefs.transparency(c));
        MainActivity again = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertEquals(12, ((SeekBar) again.findViewById(R.id.alpha_bar)).getProgress());
    }

    private ShadowPackageManager pm() {
        return Shadows.shadowOf(c.getPackageManager());
    }

    @Test
    public void clockTapOpensTheInstalledClockApp() {
        ComponentName clock = new ComponentName("com.android.deskclock", "com.android.deskclock.DeskClockTabActivity");
        pm().addActivityIfNotPresent(clock);
        IntentFilter f = new IntentFilter(Intent.ACTION_MAIN);
        f.addCategory(Intent.CATEGORY_LAUNCHER);
        f.addCategory(Intent.CATEGORY_DEFAULT);
        pm().addIntentFilterForActivity(clock, f);
        assertEquals(clock, ClockLauncher.intent(c).getComponent());
    }

    @Test
    public void clockTapFallsBackToAnyAlarmsApp() {
        ComponentName other = new ComponentName("org.example.clock", "org.example.clock.Alarms");
        pm().addActivityIfNotPresent(other);
        IntentFilter f = new IntentFilter(AlarmClock.ACTION_SHOW_ALARMS);
        f.addCategory(Intent.CATEGORY_DEFAULT);
        pm().addIntentFilterForActivity(other, f);
        assertEquals(AlarmClock.ACTION_SHOW_ALARMS, ClockLauncher.intent(c).getAction());
    }

    @Test
    public void clockTapFallsBackToSettingsWithoutAClockApp() {
        assertEquals(new ComponentName(c, MainActivity.class), ClockLauncher.intent(c).getComponent());
        assertTrue(ClockLauncher.describe(c).startsWith("настройки виджета"));
    }

    @Test
    public void clockHasItsOwnTapActionInEveryLayout() throws Exception {
        int[] modes = {WidgetRenderer.SMALL, WidgetRenderer.MEDIUM, WidgetRenderer.LARGE};
        int[] heights = {92, 200, 420};
        for (int i = 0; i < modes.length; i++) {
            View v = render(WidgetRenderer.build(c, modes[i], sample(), events(1)), 380, heights[i], "tap_" + i + ".png");
            View clock = v.findViewById(R.id.clock_area);
            assertNotNull("clock_area missing in layout " + i, clock);
            assertTrue("clock tap not set in layout " + i, clock.hasOnClickListeners());
            assertTrue("widget tap not set in layout " + i, v.hasOnClickListeners());
        }
    }
}
