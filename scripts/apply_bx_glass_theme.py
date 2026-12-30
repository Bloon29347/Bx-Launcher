"""Bx glass theme (dark mode only). Runs after apply_bx_liquid_glass.py."""
import random
import re
from pathlib import Path

MAIN = Path("vendor/zalith-launcher-1/ZalithLauncher/src/main")
RES = MAIN / "res"
NS = 'xmlns:android="http://schemas.android.com/apk/res/android"'


def write(path, body):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text('<?xml version="1.0" encoding="utf-8"?>\n' + body + "\n", encoding="utf-8")


def sub(path, old, new, count=1):
    text = path.read_text(encoding="utf-8")
    found = text.count(old)
    if found != count:
        raise SystemExit(f"{path}: expected {count} of {old!r}, found {found}")
    path.write_text(text.replace(old, new), encoding="utf-8")


def glass(top, bottom, stroke, radius):
    return (f'<shape {NS} android:shape="rectangle">'
            f'<corners android:radius="{radius}dp"/>'
            f'<gradient android:angle="270" android:startColor="{top}" android:endColor="{bottom}"/>'
            f'<stroke android:width="1dp" android:color="{stroke}"/></shape>')


# Shared surfaces: every menu that uses them gets the glass look.
night = RES / "drawable-night"
surfaces = {
    "background_item_unselected": glass("#24FFFFFF", "#10FFFFFF", "#40FFFFFF", 16),
    "background_item_selected": glass("#99B59BFF", "#668E6BEA", "#B3E4D9FF", 16),
    "background_item_disabled": glass("#14FF8A8A", "#0AFF8A8A", "#30FFFFFF", 16),
    "background_card": glass("#1FFFFFFF", "#0DFFFFFF", "#38FFFFFF", 22),
    "background_edit_box_unselected": glass("#1AFFFFFF", "#14FFFFFF", "#33FFFFFF", 14),
    "background_edit_box_selected": glass("#40B59BFF", "#268E6BEA", "#B3C9B5FF", 14),
    "button_background_unselected": glass("#30FFFFFF", "#18FFFFFF", "#4DFFFFFF", 22),
    "button_background_selected": glass("#99B59BFF", "#738E6BEA", "#CCE4D9FF", 22),
    "dialog_background": glass("#F22E2348", "#F21C152E", "#59FFFFFF", 24),
}
for name, body in surfaces.items():
    write(night / f"{name}.xml", body)

# New drawables need a light version too.
write(night / "bx_glass_panel.xml", glass("#2BFFFFFF", "#12FFFFFF", "#66E9DFFF", 32))
write(RES / "drawable/bx_glass_panel.xml", glass("#F2FFFFFF", "#D9FFFFFF", "#33000000", 32))
write(night / "bx_menu_panel.xml", glass("#F02E2348", "#F01C152E", "#66E9DFFF", 24))
write(RES / "drawable/bx_menu_panel.xml", glass("#FAFFFFFF", "#FAF2F2F2", "#33000000", 24))
write(night / "bx_play_button.xml", glass("#FFC4ADFF", "#FFA386F5", "#FFE8DEFF", 40))
write(RES / "drawable/bx_play_button.xml", glass("#FFC4ADFF", "#FFA386F5", "#FF7C5CD6", 40))


# Original space background: gradient, nebula glows, stars and a ringed planet.
def circle(x, y, r):
    return f"M{x - r},{y}a{r},{r} 0 1,0 {2 * r},0a{r},{r} 0 1,0 {-2 * r},0z"


def radial(x, y, r, inner, outer):
    return (f'<path android:pathData="{circle(x, y, r)}"><aapt:attr name="android:fillColor">'
            f'<gradient android:type="radial" android:centerX="{x}" android:centerY="{y}" '
            f'android:gradientRadius="{r}" android:startColor="{inner}" android:endColor="{outer}"/>'
            '</aapt:attr></path>')


rng = random.Random(7)
stars = "".join(circle(rng.randint(0, 1600), rng.randint(0, 720), rng.choice([1, 1, 1, 2]))
                for _ in range(170))


def ring(rx, ry, width, color):
    return (f'<path android:strokeColor="{color}" android:strokeWidth="{width}" '
            f'android:pathData="M{-rx},0a{rx},{ry} 0 1,0 {2 * rx},0a{rx},{ry} 0 1,0 {-2 * rx},0"/>')


write(night / "bx_space_bg.xml", f'''<vector {NS} xmlns:aapt="http://schemas.android.com/aapt"
    android:width="800dp" android:height="360dp"
    android:viewportWidth="1600" android:viewportHeight="720">
<path android:pathData="M0,0h1600v720h-1600z"><aapt:attr name="android:fillColor">
<gradient android:type="linear" android:startX="0" android:startY="0" android:endX="1600" android:endY="720"
    android:startColor="#FF2A1650" android:centerColor="#FF17123A" android:endColor="#FF0B0B1E"/>
</aapt:attr></path>
{radial(230, 130, 520, "#80A04BD0", "#00A04BD0")}
{radial(720, 640, 480, "#553B4FC4", "#003B4FC4")}
{radial(1250, 300, 470, "#667A5CE0", "#007A5CE0")}
<path android:fillColor="#B3FFFFFF" android:pathData="{stars}"/>
<group android:translateX="1240" android:translateY="300" android:rotation="-18">
{ring(430, 108, 26, "#40D9C9FF")}
{ring(375, 90, 12, "#59F0E8FF")}
<path android:pathData="{circle(0, 0, 215)}"><aapt:attr name="android:fillColor">
<gradient android:type="linear" android:startX="-160" android:startY="-160" android:endX="170" android:endY="170"
    android:startColor="#FFE6D5FF" android:centerColor="#FF9B79D9" android:endColor="#FF33215C"/>
</aapt:attr></path>
<path android:strokeColor="#40D9C9FF" android:strokeWidth="26" android:pathData="M-430,0a430,108 0 0,0 860,0"/>
<path android:strokeColor="#59F0E8FF" android:strokeWidth="12" android:pathData="M-375,0a375,90 0 0,0 750,0"/>
</group>
</vector>''')
write(RES / "drawable/bx_space_bg.xml",
      f'<shape {NS}><gradient android:angle="315" android:startColor="#FFF1EAFF" android:endColor="#FFDCE8FF"/></shape>')

# Main window: space background (a custom background still draws on top) and glass top bar.
activity = RES / "layout/activity_launcher.xml"
sub(activity, 'android:id="@+id/background_view"',
    'android:id="@+id/background_view"\n        android:background="@drawable/bx_space_bg"')
sub(activity, 'android:background="@color/background_menu_top"',
    'android:layout_marginHorizontal="10dp"\n        android:layout_marginTop="6dp"\n'
    '        android:background="@drawable/bx_glass_panel"')

java = MAIN / "java/net/kdt/pojavlaunch/LauncherActivity.java"
sub(java, "        if (loadFromBackground) {\n            Bitmap bitmap",
    "        if (ZHTools.isDarkMode(this)) {\n"
    "            binding.topLayout.setBackgroundResource(R.drawable.bx_glass_panel);\n"
    "            binding.appTitleText.setTextColor(0xFFFFFFFF);\n"
    "            binding.downloadButton.setImageTintList(ColorStateList.valueOf(0xFFFFFFFF));\n"
    "            binding.settingButton.setImageTintList(ColorStateList.valueOf(0xFFFFFFFF));\n"
    "            return;\n"
    "        }\n\n"
    "        if (loadFromBackground) {\n            Bitmap bitmap")

# Home: title, glass account bar and version card, pill-shaped play button.
home = RES / "layout/fragment_launcher.xml"
text = home.read_text(encoding="utf-8")


def restyle(view_id, drawable):
    global text
    pattern = rf'(android:id="@\+id/{view_id}"(?:(?!android:id=)[\s\S])*?android:background=")@drawable/background_item(")'
    text, n = re.subn(pattern, rf"\g<1>@drawable/{drawable}\g<2>", text, count=1)
    if n != 1:
        raise SystemExit(f"fragment_launcher.xml: cannot restyle {view_id}")


restyle("bx_top_bar", "bx_glass_panel")
restyle("launcher_menu", "bx_menu_panel")
restyle("version", "bx_glass_panel")
restyle("play_button", "bx_play_button")
title = '''    <TextView
        android:id="@+id/bx_title"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_marginTop="18dp"
        android:letterSpacing="0.12"
        android:shadowColor="#99000000"
        android:shadowDy="4"
        android:shadowRadius="8"
        android:text="BX LAUNCHER"
        android:textColor="@color/primary_text"
        android:textSize="28sp"
        android:textStyle="bold|italic"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toBottomOf="@id/bx_top_bar" />

'''
marker = '    <androidx.constraintlayout.widget.ConstraintLayout\n        android:id="@+id/launcher_menu"'
if text.count(marker) != 1:
    raise SystemExit("fragment_launcher.xml: launcher_menu marker not found")
home.write_text(text.replace(marker, title + marker), encoding="utf-8")
sub(home, 'android:textColor="@color/primary_text"\n                android:textSize="20sp"',
    'android:textColor="#FF160D2B"\n                android:textSize="20sp"')

# Settings: each tab is its own pill; the selected one is highlighted.
settings = RES / "layout/fragment_settings.xml"
sub(settings, 'app:tab_draw_indicator="true"', 'app:tab_draw_indicator="false"')
sub(settings, 'android:paddingHorizontal="8dp"\n                android:paddingVertical="6dp"',
    'android:paddingHorizontal="14dp"\n                android:paddingVertical="6dp"\n'
    '                android:layout_margin="6dp"\n                android:background="@drawable/background_item"', 5)
sub(settings, 'app:layout_constraintEnd_toStartOf="@+id/shadowView"', 'app:layout_constraintEnd_toEndOf="parent"')

colors = RES / "values-night/colors_night.xml"
for name, value in {"menu_overlay": "#2EFFFFFF", "background_item": "#1FFFFFFF",
                    "background_item_selected": "#808E6BEA", "edit_box_fill": "#1FFFFFFF",
                    "text_background_fill": "#33FFFFFF", "mod_category_fill": "#33FFFFFF"}.items():
    text = colors.read_text(encoding="utf-8")
    text, n = re.subn(rf'(<color name="{name}">)#[0-9A-Fa-f]+(</color>)', rf"\g<1>{value}\g<2>", text)
    if n != 1:
        raise SystemExit(f"colors_night.xml: {name} not found")
    colors.write_text(text, encoding="utf-8")

# The older runtime overlay would paint opaque panels over this theme: off by default.
sub(MAIN / "java/com/movtery/zalithlauncher/setting/AllSettings.kt",
    'BooleanSettingUnit("bxLiquidGlassEnabled", true)', 'BooleanSettingUnit("bxLiquidGlassEnabled", false)')
print("Bx glass theme applied.")

# Launcher icon: adaptive, with the lettering inside the safe zone.
B = "M33,36V72M33,36H44C55,36 55,53 44,53H33M44,53C58,53 58,72 44,72H33"
X = "M63,52L76,72M76,52L63,72"
STAR = "M70,31C71,37 72,38 78,39C72,40 71,41 70,47C69,41 68,40 62,39C68,38 69,37 70,31Z"


def line(data, color, width):
    return (f'<path android:pathData="{data}" android:strokeColor="{color}" android:strokeWidth="{width}" '
            'android:strokeLineCap="round" android:strokeLineJoin="round"/>')


def icon(name, body):
    write(RES / f"drawable/{name}.xml",
          f'<vector {NS} xmlns:aapt="http://schemas.android.com/aapt" android:width="108dp" '
          f'android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">{body}</vector>')


def scaled(body):
    return f'<group android:pivotX="54" android:pivotY="54" android:scaleX="0.9" android:scaleY="0.9">{body}</group>'


icon("bx_icon_background",
     '<path android:pathData="M0,0h108v108h-108z"><aapt:attr name="android:fillColor">'
     '<gradient android:type="linear" android:startX="0" android:startY="0" android:endX="108" android:endY="108" '
     'android:startColor="#FF9B6BFF" android:centerColor="#FF4C2A99" android:endColor="#FF140C30"/>'
     '</aapt:attr></path>'
     f'<path android:pathData="{circle(54, 54, 34)}" android:fillColor="#1AFFFFFF" '
     'android:strokeColor="#59FFFFFF" android:strokeWidth="1"/>')
shadow = f'<group android:translateY="2">{line(B, "#FF1A0F3A", 8)}{line(X, "#FF1A0F3A", 7.5)}</group>'
icon("bx_icon_foreground", scaled(
    shadow + line(B, "#FFFFFFFF", 8) + line(X, "#FFCDB8FF", 7.5)
    + f'<path android:pathData="{STAR}" android:fillColor="#FFFFFFFF"/>'))
icon("bx_icon_monochrome", scaled(
    line(B, "#FFFFFFFF", 8) + line(X, "#FFFFFFFF", 7.5)
    + f'<path android:pathData="{STAR}" android:fillColor="#FFFFFFFF"/>'))
for name in ("ic_launcher", "ic_launcher_round"):
    write(RES / f"mipmap-anydpi-v26/{name}.xml",
          f'<adaptive-icon {NS}><background android:drawable="@drawable/bx_icon_background"/>'
          '<foreground android:drawable="@drawable/bx_icon_foreground"/>'
          '<monochrome android:drawable="@drawable/bx_icon_monochrome"/></adaptive-icon>')
print("Bx icon applied.")
