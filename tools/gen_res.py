#!/usr/bin/env python3
"""Generates the widget's vector icons and layouts into app/src/main/res.

Icons are defined once here (SVG path syntax == Android pathData syntax), so the same
definitions also produce tools/icons_preview.html for eyeballing them in a browser.
Run from the project root:  python3 tools/gen_res.py
"""
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "app/src/main/res"

GREY = "#C5CBD6"
BLUE = "#6EB6FF"
AMBER = "#FFC46B"
WHITE = "#FFFFFF"

CLOUD = "M7,18h10a4,4 0 0,0 0.6,-7.96A6,6 0 0,0 6.2,9.6A4.2,4.2 0 0,0 7,18z"
CLOUD_UP = "M7,15h10a4,4 0 0,0 0.6,-7.96A6,6 0 0,0 6.2,6.6A4.2,4.2 0 0,0 7,15z"
CLOUD_LOW = "M9.5,20h7.8a3.4,3.4 0 0,0 0.5,-6.77A5.1,5.1 0 0,0 8.8,12.9A3.6,3.6 0 0,0 9.5,20z"

# name: (viewport, size_dp, [(pathData, strokeColor, strokeWidth, fillColor)])
ICONS = {
    "ic_cloud": (24, 24, [(CLOUD, GREY, 1.6, None)]),
    "ic_clear_day": (24, 24, [
        ("M8,12a4,4 0 1,0 8,0a4,4 0 1,0 -8,0", GREY, 1.6, None),
        ("M12,2.5v2M12,19.5v2M2.5,12h2M19.5,12h2M5.3,5.3l1.4,1.4M17.3,17.3l1.4,1.4M5.3,18.7l1.4,-1.4M17.3,6.7l1.4,-1.4",
         GREY, 1.6, None)]),
    "ic_clear_night": (24, 24, [("M20,14.2A8,8 0 1,1 9.8,4a6.3,6.3 0 0,0 10.2,10.2z", GREY, 1.6, None)]),
    "ic_partly_day": (24, 24, [
        ("M5.4,10.6a3.6,3.6 0 1,1 6.4,-3.2", GREY, 1.6, None),
        ("M8.4,1.8v1.5M3.5,3.7l1.1,1.1M1.6,8.6h1.5M13.3,3.7l-1.1,1.1", GREY, 1.6, None),
        (CLOUD_LOW, GREY, 1.6, None)]),
    "ic_partly_night": (24, 24, [
        ("M10.8,2.6A4.4,4.4 0 1,0 14.6,8.9A3.6,3.6 0 0,1 10.8,2.6z", GREY, 1.6, None),
        (CLOUD_LOW, GREY, 1.6, None)]),
    "ic_rain": (24, 24, [
        (CLOUD_UP, GREY, 1.6, None),
        ("M8.5,18l-1,3M12.5,18l-1,3M16.5,18l-1,3", BLUE, 1.6, None)]),
    "ic_snow": (24, 24, [
        (CLOUD_UP, GREY, 1.6, None),
        ("M8,18.6h0.01M12,18.6h0.01M16,18.6h0.01M10,21.6h0.01M14,21.6h0.01", WHITE, 2.2, None)]),
    "ic_thunder": (24, 24, [
        (CLOUD_UP, GREY, 1.6, None),
        ("M13,15.5l-3,3.6h3.2l-2.2,3.4", AMBER, 1.6, None)]),
    "ic_fog": (24, 24, [("M4,9h16M4,13h16M7,17h10", GREY, 1.6, None)]),
    "ic_drop": (24, 24, [("M12,3.5c3,3.6 5.5,6.6 5.5,9.7a5.5,5.5 0 0,1 -11,0c0,-3.1 2.5,-6.1 5.5,-9.7z", BLUE, 1.8, None)]),
    "ic_sunrise": (24, 24, [("M3,18h18M7,18a5,5 0 0,1 10,0M12,6v3M4.9,10.9l2.1,2.1M19.1,10.9l-2.1,2.1", AMBER, 1.8, None)]),
    "ic_sunset": (24, 24, [("M3,18h18M7,18a5,5 0 0,1 10,0M12,9V6M10,7.5l2,2l2,-2", AMBER, 1.8, None)]),
    "ic_calendar": (24, 24, [
        ("M6,5h12a3,3 0 0,1 3,3v10a3,3 0 0,1 -3,3H6a3,3 0 0,1 -3,-3V8a3,3 0 0,1 3,-3zM3,10h18M8,3v4M16,3v4",
         GREY, 1.8, None)]),
    "ic_app": (48, 48, [
        ("M12,0h24a12,12 0 0,1 12,12v24a12,12 0 0,1 -12,12H12a12,12 0 0,1 -12,-12V12a12,12 0 0,1 12,-12z",
         None, 0, "#171B22"),
        ("M11,24a13,13 0 1,0 26,0a13,13 0 1,0 -26,0", WHITE, 2.6, None),
        ("M24,16v8l5.2,3.2", BLUE, 2.6, None)]),
    # Clock parts share one 148-unit square; hands point to 12 and are rotated by AnalogClock.
    # Hands start 43 units from the centre so they never read as a dash next to the digits.
    "clock_dial": (148, 168, [
        ("M2,74a72,72 0 1,0 144,0a72,72 0 1,0 -144,0", "#2A313C", 1.5, None),
        ("M74,12V6M136,74h6M74,136v6M12,74H6", "#E6E9EE", 2, None),
        ("M106,18.58l2,-3.47M129.42,42l3.47,-2M129.42,106l3.47,2M106,129.42l2,3.47"
         "M42,129.42l-2,3.47M18.58,106l-3.47,2M18.58,42l-3.47,-2M42,18.58l-2,-3.47", "#A8B0BD", 1.5, None)]),
    "clock_hour": (148, 168, [("M74,31V21", WHITE, 5.5, None)]),
    "clock_minute": (148, 168, [("M74,31V15", WHITE, 3, None)]),
}


def vector(viewport, size, paths):
    out = ['<?xml version="1.0" encoding="utf-8"?>',
           '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
           f'    android:width="{size}dp"', f'    android:height="{size}dp"',
           f'    android:viewportWidth="{viewport}"', f'    android:viewportHeight="{viewport}">']
    for d, stroke, width, fill in paths:
        out.append('    <path')
        out.append(f'        android:pathData="{d}"')
        if stroke:
            out.append(f'        android:strokeColor="{stroke}"')
            out.append(f'        android:strokeWidth="{width}"')
            out.append('        android:strokeLineCap="round"')
            out.append('        android:strokeLineJoin="round"')
        out.append(f'        android:fillColor="{fill or "#00000000"}" />')
    out.append('</vector>')
    return "\n".join(out) + "\n"


def shape(color, radius):
    return f'''<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="{color}" />
    <corners android:radius="{radius}dp" />
</shape>
'''


NS = 'xmlns:android="http://schemas.android.com/apk/res/android"'
TEXT = 'android:includeFontPadding="false" android:maxLines="1" android:ellipsize="end"'


def img(src, size, extra=""):
    return (f'<ImageView android:layout_width="{size}dp" android:layout_height="{size}dp" '
            f'android:src="@drawable/{src}" android:importantForAccessibility="no" {extra}/>')


def info_row(row_id, icon, text_id, icon_id=None, top=6):
    icon_attr = f'android:id="@+id/{icon_id}" ' if icon_id else ""
    return f'''
        <LinearLayout android:id="@+id/{row_id}" android:layout_width="match_parent" android:layout_height="wrap_content"
            android:orientation="horizontal" android:gravity="center_vertical" android:layout_marginTop="{top}dp">
            {img(icon, 15, icon_attr)}
            <TextView android:id="@+id/{text_id}" android:layout_width="match_parent" android:layout_height="wrap_content"
                android:layout_marginStart="6dp" android:textColor="#E6E9EE" android:textSize="13dp" {TEXT} />
        </LinearLayout>'''


def clock(size, digits):
    height = "match_parent" if size is None else f"{size}dp"
    width = "148dp" if size is None else f"{size}dp"
    return f'''
    <FrameLayout android:id="@+id/clock_area" android:layout_width="{width}" android:layout_height="{height}">
        <AnalogClock android:layout_width="match_parent" android:layout_height="match_parent"
            android:dial="@drawable/clock_dial" android:hand_hour="@drawable/clock_hour"
            android:hand_minute="@drawable/clock_minute" />
        <TextClock android:layout_width="wrap_content" android:layout_height="wrap_content"
            android:layout_gravity="center" android:format12Hour="HH:mm" android:format24Hour="HH:mm"
            android:textColor="#FFFFFF" android:textSize="{digits}dp" android:fontFamily="sans-serif-medium"
            android:includeFontPadding="false" />
    </FrameLayout>'''


def temp_row(icon_size, temp_size, top):
    return f'''
        <LinearLayout android:layout_width="wrap_content" android:layout_height="wrap_content"
            android:orientation="horizontal" android:gravity="center_vertical" android:layout_marginTop="{top}dp">
            {img("ic_cloud", icon_size, 'android:id="@+id/icon" ')}
            <TextView android:id="@+id/temp" android:layout_width="wrap_content" android:layout_height="wrap_content"
                android:layout_marginStart="8dp" android:text="—" android:textColor="#FFFFFF"
                android:textSize="{temp_size}dp" android:includeFontPadding="false" />
        </LinearLayout>'''


def date_clock(pattern, size):
    return f'''
        <TextClock android:layout_width="match_parent" android:layout_height="wrap_content"
            android:format12Hour="{pattern}" android:format24Hour="{pattern}"
            android:textColor="#C5CBD6" android:textSize="{size}dp" {TEXT} />'''


SMALL = f'''<?xml version="1.0" encoding="utf-8"?>
<LinearLayout {NS}
    android:id="@+id/root" android:layout_width="match_parent" android:layout_height="match_parent"
    android:background="@drawable/widget_bg" android:orientation="horizontal" android:gravity="center_vertical"
    android:paddingStart="20dp" android:paddingEnd="20dp" android:paddingTop="6dp" android:paddingBottom="6dp">

    <LinearLayout android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1"
        android:orientation="vertical">
        <TextClock android:id="@+id/clock_area" android:layout_width="wrap_content" android:layout_height="wrap_content"
            android:format12Hour="HH:mm" android:format24Hour="HH:mm" android:textColor="#FFFFFF"
            android:textSize="40dp" android:fontFamily="sans-serif-light" android:includeFontPadding="false" />
        <TextClock android:layout_width="wrap_content" android:layout_height="wrap_content"
            android:layout_marginTop="3dp" android:format12Hour="EE, d MMMM" android:format24Hour="EE, d MMMM"
            android:textColor="#C5CBD6" android:textSize="13dp" {TEXT} />
    </LinearLayout>

    <LinearLayout android:layout_width="wrap_content" android:layout_height="wrap_content"
        android:orientation="vertical" android:gravity="end">
        <LinearLayout android:layout_width="wrap_content" android:layout_height="wrap_content"
            android:orientation="horizontal" android:gravity="center_vertical">
            {img("ic_cloud", 26, 'android:id="@+id/icon" ')}
            <TextView android:id="@+id/temp" android:layout_width="wrap_content" android:layout_height="wrap_content"
                android:layout_marginStart="8dp" android:text="—" android:textColor="#FFFFFF"
                android:textSize="30dp" android:includeFontPadding="false" />
        </LinearLayout>
        <LinearLayout android:layout_width="wrap_content" android:layout_height="wrap_content"
            android:orientation="horizontal" android:gravity="center_vertical" android:layout_marginTop="5dp">
            {img("ic_drop", 14, 'android:id="@+id/precip_icon" ')}
            <TextView android:id="@+id/precip" android:layout_width="wrap_content" android:layout_height="wrap_content"
                android:layout_marginStart="6dp" android:textColor="#E6E9EE" android:textSize="13dp" {TEXT} />
        </LinearLayout>
    </LinearLayout>
</LinearLayout>
'''

MEDIUM = f'''<?xml version="1.0" encoding="utf-8"?>
<LinearLayout {NS}
    android:id="@+id/root" android:layout_width="match_parent" android:layout_height="match_parent"
    android:background="@drawable/widget_bg" android:orientation="horizontal" android:gravity="center_vertical"
    android:paddingStart="16dp" android:paddingEnd="16dp" android:paddingTop="10dp" android:paddingBottom="10dp">
{clock(None, 23)}

    <LinearLayout android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1"
        android:layout_marginStart="16dp" android:orientation="vertical">{date_clock("EEEE, d MMMM", 14)}{temp_row(26, 32, 5)}
        <TextView android:id="@+id/cond" android:layout_width="match_parent" android:layout_height="wrap_content"
            android:layout_marginTop="3dp" android:textColor="#A8B0BD" android:textSize="13dp" {TEXT} />{info_row("precip_row", "ic_drop", "precip", "precip_icon")}{info_row("sun_row", "ic_sunrise", "sun")}{info_row("event_row", "ic_calendar", "event")}
    </LinearLayout>
</LinearLayout>
'''


def chart_columns():
    cols = []
    for i in range(8):
        cols.append(f'''
        <LinearLayout android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1"
            android:orientation="vertical" android:gravity="center_horizontal">
            <TextView android:id="@+id/t{i}" android:layout_width="wrap_content" android:layout_height="wrap_content"
                android:textColor="#E6E9EE" android:textSize="12dp" {TEXT} />
            <FrameLayout android:layout_width="20dp" android:layout_height="48dp" android:layout_marginTop="4dp"
                android:background="@drawable/bar_track">
                <ImageView android:id="@+id/bar{i}" android:layout_width="match_parent" android:layout_height="2dp"
                    android:layout_gravity="bottom" android:background="@drawable/bar_fill"
                    android:importantForAccessibility="no" />
            </FrameLayout>
            <TextView android:id="@+id/h{i}" android:layout_width="wrap_content" android:layout_height="wrap_content"
                android:layout_marginTop="4dp" android:textColor="#C5CBD6" android:textSize="12dp" {TEXT} />
        </LinearLayout>''')
    return "".join(cols)


SPACER = '''
    <FrameLayout android:layout_width="match_parent" android:layout_height="0dp" android:layout_weight="1" />'''

LARGE = f'''<?xml version="1.0" encoding="utf-8"?>
<LinearLayout {NS}
    android:id="@+id/root" android:layout_width="match_parent" android:layout_height="match_parent"
    android:background="@drawable/widget_bg" android:orientation="vertical"
    android:paddingStart="16dp" android:paddingEnd="16dp" android:paddingTop="14dp" android:paddingBottom="14dp">

    <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content"
        android:orientation="horizontal" android:gravity="center_vertical">{clock(150, 25).replace(chr(10) + "    ", chr(10) + "        ")}

        <LinearLayout android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1"
            android:layout_marginStart="16dp" android:orientation="vertical">{date_clock("EEEE, d MMMM", 14)}{temp_row(28, 38, 5)}
            <TextView android:id="@+id/cond" android:layout_width="match_parent" android:layout_height="wrap_content"
                android:layout_marginTop="4dp" android:textColor="#C5CBD6" android:textSize="14dp" {TEXT} />
            <TextView android:id="@+id/feels" android:layout_width="match_parent" android:layout_height="wrap_content"
                android:layout_marginTop="2dp" android:textColor="#A8B0BD" android:textSize="13dp" {TEXT} />{info_row("sunrise_row", "ic_sunrise", "sunrise")}{info_row("sunset_row", "ic_sunset", "sunset", top=4)}
        </LinearLayout>
    </LinearLayout>
{SPACER}

    <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content"
        android:orientation="horizontal" android:gravity="center_vertical">
        {img("ic_drop", 16, 'android:id="@+id/precip_icon" ')}
        <TextView android:id="@+id/precip" android:layout_width="0dp" android:layout_height="wrap_content"
            android:layout_weight="1" android:layout_marginStart="6dp" android:textColor="#FFFFFF"
            android:textSize="14dp" android:fontFamily="sans-serif-medium" {TEXT} />
        <TextView android:id="@+id/chart_caption" android:layout_width="wrap_content" android:layout_height="wrap_content"
            android:text="вероятность осадков" android:textColor="#A8B0BD" android:textSize="12dp" {TEXT} />
    </LinearLayout>

    <LinearLayout android:id="@+id/chart" android:layout_width="match_parent" android:layout_height="wrap_content"
        android:layout_marginTop="8dp" android:orientation="horizontal">{chart_columns()}
    </LinearLayout>
{SPACER}

    <LinearLayout android:id="@+id/events" android:layout_width="match_parent" android:layout_height="wrap_content"
        android:orientation="vertical">
        <ImageView android:layout_width="match_parent" android:layout_height="1dp" android:background="#2A313C"
            android:importantForAccessibility="no" />
        <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content"
            android:layout_marginTop="10dp" android:orientation="horizontal" android:gravity="center_vertical">
            {img("ic_calendar", 16)}
            <TextView android:id="@+id/ev1_time" android:layout_width="wrap_content" android:layout_height="wrap_content"
                android:layout_marginStart="8dp" android:textColor="#FFFFFF" android:textSize="14dp"
                android:fontFamily="sans-serif-medium" android:includeFontPadding="false" />
            <TextView android:id="@+id/ev1_title" android:layout_width="match_parent" android:layout_height="wrap_content"
                android:layout_marginStart="8dp" android:textColor="#E6E9EE" android:textSize="14dp" {TEXT} />
        </LinearLayout>
        <LinearLayout android:id="@+id/ev2_row" android:layout_width="match_parent" android:layout_height="wrap_content"
            android:layout_marginTop="6dp" android:paddingStart="24dp" android:orientation="horizontal"
            android:gravity="center_vertical">
            <TextView android:id="@+id/ev2_time" android:layout_width="wrap_content" android:layout_height="wrap_content"
                android:textColor="#C5CBD6" android:textSize="14dp" android:fontFamily="sans-serif-medium"
                android:includeFontPadding="false" />
            <TextView android:id="@+id/ev2_title" android:layout_width="match_parent" android:layout_height="wrap_content"
                android:layout_marginStart="8dp" android:textColor="#C5CBD6" android:textSize="14dp" {TEXT} />
        </LinearLayout>
    </LinearLayout>
</LinearLayout>
'''


def finish(layout):
    """Puts the background into its own ImageView so its opacity can be changed from code,
    and gives every text a soft shadow so it stays readable when the background is see-through."""
    head = '<?xml version="1.0" encoding="utf-8"?>\n'
    body = layout[len(head):]
    body = body.replace(f'<LinearLayout {NS}\n    android:id="@+id/root" ', '<LinearLayout\n    ', 1)
    assert 'android:id="@+id/root"' not in body
    body = body.replace('android:background="@drawable/widget_bg" ', '', 1)
    assert 'widget_bg' not in body
    body = body.replace('android:textColor="',
                        'android:shadowColor="#99000000" android:shadowRadius="3" android:shadowDy="1" android:textColor="')
    body = "\n".join(("    " + line) if line else line for line in body.rstrip("\n").split("\n"))
    return f'''{head}<FrameLayout {NS}
    android:id="@+id/root" android:layout_width="match_parent" android:layout_height="match_parent">
    <ImageView android:id="@+id/bg" android:layout_width="match_parent" android:layout_height="match_parent"
        android:src="@drawable/widget_bg" android:scaleType="fitXY" android:importantForAccessibility="no" />
{body}
</FrameLayout>
'''


def main():
    for sub in ("drawable", "layout"):
        (RES / sub).mkdir(parents=True, exist_ok=True)
    for name, (viewport, size, paths) in ICONS.items():
        (RES / "drawable" / f"{name}.xml").write_text(vector(viewport, size, paths), encoding="utf-8")
    (RES / "drawable/widget_bg.xml").write_text(shape("#171B22", 26), encoding="utf-8")
    (RES / "drawable/bar_track.xml").write_text(shape("#222935", 6), encoding="utf-8")
    (RES / "drawable/bar_fill.xml").write_text(shape(BLUE, 6), encoding="utf-8")
    (RES / "layout/widget_small.xml").write_text(finish(SMALL), encoding="utf-8")
    (RES / "layout/widget_medium.xml").write_text(finish(MEDIUM), encoding="utf-8")
    (RES / "layout/widget_large.xml").write_text(finish(LARGE), encoding="utf-8")

    # Browser preview of every icon, drawn from the same path data.
    cells = []
    for name, (viewport, size, paths) in ICONS.items():
        body = "".join(
            f'<path d="{d}" fill="{fill or "none"}" '
            + (f'stroke="{stroke}" stroke-width="{width}" stroke-linecap="round" stroke-linejoin="round"' if stroke else "")
            + "/>" for d, stroke, width, fill in paths)
        cells.append(f'<figure><svg width="96" height="96" viewBox="0 0 {viewport} {viewport}">{body}</svg>'
                     f'<figcaption>{name}</figcaption></figure>')
    html = ('<!doctype html><meta charset="utf-8"><style>body{margin:0;padding:16px;background:#171B22;'
            'display:grid;grid-template-columns:repeat(6,120px);gap:12px;font:12px sans-serif;color:#C5CBD6}'
            'figure{margin:0;text-align:center}</style>' + "".join(cells))
    (ROOT / "tools/icons_preview.html").write_text(html, encoding="utf-8")
    print(f"wrote {len(ICONS)} vectors, 3 shapes, 3 layouts")


if __name__ == "__main__":
    main()
