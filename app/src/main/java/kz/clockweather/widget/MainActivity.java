package kz.clockweather.widget;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** The only screen: paste the API key, set the place, see whether the weather is updating. */
public class MainActivity extends Activity {

    private static final int REQ_CALENDAR = 1;
    private static final int REQ_LOCATION = 2;
    /** The slider moves in 5 percent steps. */
    static final int ALPHA_STEP = 5;

    private EditText keyField;
    private EditText latField;
    private EditText lonField;
    private CheckBox calBox;
    private TextView keyState;
    private TextView status;
    private TextView alphaLabel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        keyField = findViewById(R.id.key_field);
        latField = findViewById(R.id.lat_field);
        lonField = findViewById(R.id.lon_field);
        calBox = findViewById(R.id.cal_box);
        keyState = findViewById(R.id.key_state);
        status = findViewById(R.id.status);

        latField.setText(coord(Prefs.lat(this)));
        lonField.setText(coord(Prefs.lon(this)));
        calBox.setChecked(Prefs.calendarOn(this) && CalendarReader.permitted(this));
        calBox.setOnCheckedChangeListener((b, on) -> {
            Prefs.setCalendarOn(this, on);
            if (on && !CalendarReader.permitted(this)) {
                requestPermissions(new String[]{Manifest.permission.READ_CALENDAR}, REQ_CALENDAR);
            } else {
                WidgetRenderer.updateAll(this);
            }
        });

        alphaLabel = findViewById(R.id.alpha_label);
        SeekBar alphaBar = findViewById(R.id.alpha_bar);
        alphaBar.setProgress(Prefs.transparency(this) / ALPHA_STEP);
        showTransparency(Prefs.transparency(this));
        alphaBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                showTransparency(progress * ALPHA_STEP);
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                // Applied straight away, no need to press Save: go back to the home screen and look.
                Prefs.setTransparency(MainActivity.this, bar.getProgress() * ALPHA_STEP);
                WidgetRenderer.updateAll(MainActivity.this);
            }
        });

        ((Button) findViewById(R.id.save_btn)).setOnClickListener(v -> save());
        ((Button) findViewById(R.id.loc_btn)).setOnClickListener(v -> locate());
        ((Button) findViewById(R.id.app_settings_btn)).setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName()))));
    }

    @Override
    protected void onResume() {
        super.onResume();
        showStatus();
    }

    private void showTransparency(int percent) {
        alphaLabel.setText(getString(R.string.alpha_label, percent));
    }

    private static String coord(double v) {
        return String.format(Locale.US, "%.4f", v);
    }

    private void save() {
        String key = keyField.getText().toString().trim();
        if (!key.isEmpty()) {
            if (!Prefs.setApiKey(this, key)) {
                toast("Не удалось сохранить ключ в защищённое хранилище");
                return;
            }
            keyField.setText("");
        }
        Double lat = number(latField, -90, 90);
        Double lon = number(lonField, -180, 180);
        if (lat == null || lon == null) {
            toast("Проверь координаты: широта от −90 до 90, долгота от −180 до 180");
            return;
        }
        Prefs.setPlace(this, lat, lon);
        Scheduler.ensure(this);
        status.setText("Обновляю…");
        new Thread(() -> {
            Refresher.refresh(getApplicationContext(), true);
            runOnUiThread(this::showStatus);
        }, "cw-manual").start();
    }

    private static Double number(EditText f, double min, double max) {
        try {
            double v = Double.parseDouble(f.getText().toString().trim().replace(',', '.'));
            return v >= min && v <= max ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void locate() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
            return;
        }
        LocationManager lm = getSystemService(LocationManager.class);
        if (lm == null) {
            toast("Определение места недоступно, введи координаты вручную");
            return;
        }
        Location best = null;
        for (String p : lm.getProviders(true)) {
            try {
                Location l = lm.getLastKnownLocation(p);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            } catch (SecurityException | IllegalArgumentException ignored) {
                // This provider is not available with approximate-location permission.
            }
        }
        if (best != null) {
            usePlace(best);
            return;
        }
        try {
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                toast("Определяю место…");
                lm.getCurrentLocation(LocationManager.NETWORK_PROVIDER, null, getMainExecutor(), l -> {
                    if (l != null) usePlace(l);
                    else toast("Место не определилось, введи координаты вручную");
                });
                return;
            }
        } catch (SecurityException | IllegalArgumentException ignored) {
            // fall through to the manual hint
        }
        toast("Место не определилось: включи геолокацию или введи координаты вручную");
    }

    private void usePlace(Location l) {
        latField.setText(coord(l.getLatitude()));
        lonField.setText(coord(l.getLongitude()));
        toast("Координаты подставлены, нажми «Сохранить и обновить»");
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        boolean granted = results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED;
        if (requestCode == REQ_CALENDAR) {
            if (!granted) {
                calBox.setChecked(false);
                toast("Без доступа к календарю события не показываются");
            }
            WidgetRenderer.updateAll(this);
        } else if (requestCode == REQ_LOCATION) {
            if (granted) locate();
            else toast("Без доступа к местоположению введи координаты вручную");
        }
    }

    private void showStatus() {
        keyState.setText(Prefs.hasKey(this)
                ? "Ключ сохранён. Чтобы заменить, вставь новый."
                : "Ключа пока нет. Вставь его сюда.");

        StringBuilder s = new StringBuilder();
        WeatherData d = Prefs.cache(this);
        if (d != null && d.fetchedAt > 0) {
            String when = DateTimeFormatter.ofPattern("d MMMM, HH:mm", new Locale("ru"))
                    .format(Instant.ofEpochMilli(d.fetchedAt).atZone(ZoneId.systemDefault()));
            s.append("Погода обновлена: ").append(when);
            if (d.hasCurrent) s.append(" (").append(WeatherText.temp(d.temp)).append(")");
        } else {
            s.append("Погода ещё не загружалась");
        }
        String err = Prefs.error(this);
        if (err != null) s.append("\nПоследняя ошибка: ").append(err);
        s.append("\nЗапросов сегодня: ").append(Prefs.requestsToday(this))
                .append(" из ").append(Prefs.DAILY_BUDGET);
        s.append("\nНажатие на часы открывает: ").append(ClockLauncher.describe(this));
        s.append("\nФоновое обновление: ").append(Scheduler.scheduled(this) ? "запланировано" : "не запланировано");
        String sizes = Prefs.sizes(this);
        s.append("\nВиджеты на экране: ").append(sizes.isEmpty() ? "нет" : "\n" + sizes);
        status.setText(s);
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }
}
