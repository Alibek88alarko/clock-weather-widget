# Clock & Weather widget (Android)

A resizable home-screen widget: clock, date, Google weather, precipitation for the next hours,
sunrise/sunset and the nearest calendar events. One widget, three layouts picked by height.

![Widget in three heights](docs/widget.png)

## What it does

- **1 cell high:** digital clock, date, temperature, next precipitation.
- **2 cells and more:** analog clock with the digital time in its centre, weather with "feels like",
  precipitation, sunrise and sunset, the nearest calendar event.
- **4 cells:** all of the above plus an 8-hour precipitation chart and two events.
- Background transparency is adjustable in the app (0 to 100 %).
- Weather comes from the [Google Maps Platform Weather API](https://developers.google.com/maps/documentation/weather)
  and refreshes every 15 minutes. A local cap of 290 requests a day keeps usage inside the free monthly allowance.

## Setup

1. Install the APK from the download link below.
2. Create a Weather API key in Google Cloud (billing account required, restrict the key to the Weather API).
3. Open the app, paste the key, set the place, press "Сохранить и обновить".
4. Add the widget to the home screen and resize it.

The key is typed on the phone only. It is stored encrypted with a key from the Android Keystore
and is never part of the source code or the APK.

On Xiaomi phones allow Autostart and set battery saver to "No restrictions" for the app,
otherwise background refresh stops.

## Download

Current version: [chasy-i-pogoda-0.2.apk](https://github.com/Alibek88alarko/clock-weather-widget/raw/main/dist/chasy-i-pogoda-0.2.apk)

## Updates

The link above always points at the latest APK, so [Obtainium](https://f-droid.org/packages/dev.imranr.obtainium.fdroid/)
can watch this page and offer each new version on the phone. In Obtainium:

1. Add App, source URL `https://github.com/Alibek88alarko/clock-weather-widget`.
2. Override Source: `HTML`.
3. Version extraction regex: `chasy-i-pogoda-(\d+(?:\.\d+)+)\.apk`, match group `1`.

## Build

Plain Java, no third-party runtime dependencies. Requires JDK 17+ and the Android SDK (platform 35).

```
gradle :app:testReleaseUnitTest :app:assembleRelease
tools/make_dist.sh   # copies the signed APK to dist/ and updates the link above
```

Release signing reads `keystore/signing.properties` and `keystore/widget.jks`, which are not in the repository.
Widget layouts and icons are generated: `python3 tools/gen_res.py`.

The unit tests inflate every layout with Robolectric and save pictures to `app/build/widget-renders`.

Requires Android 12 or newer. The interface is in Russian.
