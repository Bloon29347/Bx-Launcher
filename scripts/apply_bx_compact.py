"""Compact Bx home and settings, leaving the centre free for the background. Runs after apply_bx_features.py."""
import re
from pathlib import Path

RES = Path("vendor/zalith-launcher-1/ZalithLauncher/src/main/res/layout")


def edit(text, view_id, **attrs):
    """Sets attributes on the element with this id. Names use __ for the namespace colon."""
    for m in re.finditer(r"<[\w.]+\b[^<>]*?>", text):
        tag = m[0]
        if f'android:id="@+id/{view_id}"' not in tag:
            continue
        for key, value in attrs.items():
            name = key.replace("__", ":")
            tag, n = re.subn(rf'(\s{name}=)"[^"]*"', rf'\g<1>"{value}"', tag)
            if not n:
                tag = re.sub(r"(\s*/?>)$", rf'\n    {name}="{value}"\1', tag)
        return text[: m.start()] + tag + text[m.end():]
    raise SystemExit(f"id not found: {view_id}")


def small_button(text, view_id):
    return edit(text, view_id, android__layout_width="40dp", android__layout_height="32dp",
                android__layout_marginEnd="6dp", android__padding="6dp")


path = RES / "fragment_launcher.xml"
s = path.read_text(encoding="utf-8")
s = edit(s, "bx_top_bar", android__layout_height="44dp")
for button in ("bx_menu_button", "bx_record_button", "bx_download_button", "bx_settings_button"):
    s = small_button(s, button)
s = edit(s, "bx_title", android__visibility="gone")
# Menu: a narrow drop-down on the right, only as tall as it needs.
s = s.replace('app:layout_constraintWidth_percent="0.48"', 'app:layout_constraintEnd_toEndOf="parent"\n        app:layout_constraintVertical_bias="0"\n        app:layout_constrainedHeight="true"')
s = edit(s, "launcher_menu", android__layout_width="220dp", android__layout_height="wrap_content", android__padding="6dp")
s = s.replace('app:layout_constraintStart_toStartOf="parent"\n        app:layout_constraintTop_toBottomOf="@id/bx_top_bar"\n        app:layout_constraintEnd_toEndOf="parent"',
              'app:layout_constraintTop_toBottomOf="@id/bx_top_bar"\n        app:layout_constraintEnd_toEndOf="parent"')
head, sep, tail = s.partition('android:id="@+id/launcher_menu"')
menu, sep2, rest = tail.partition('android:id="@+id/play_layout"')
menu = menu.replace('android:layout_height="match_parent"', 'android:layout_height="wrap_content"', 1)
menu = menu.replace('android:layout_height="48dp"', 'android:layout_height="36dp"').replace('android:layout_marginBottom="6dp"', 'android:layout_marginBottom="3dp"')
menu = menu.replace('android:layout_width="24dp"', 'android:layout_width="18dp"').replace('android:layout_height="24dp"', 'android:layout_height="18dp"')
s = head + sep + menu + sep2 + rest
# Bottom row: smaller version card and play button.
s = edit(s, "version", android__layout_height="100dp", android__padding="6dp", app__layout_constraintWidth_percent="0.32")
s = edit(s, "version_icon", android__layout_width="32dp", android__layout_height="32dp")
s = edit(s, "manager_profile_button", android__layout_width="34dp", android__layout_height="34dp", android__padding="7dp")
s = s.replace('android:layout_height="46dp"', 'android:layout_height="36dp"')
s = edit(s, "play_button", android__layout_height="48dp", android__textSize="16sp", app__layout_constraintWidth_percent="0.18")
s = re.sub(r'(android:id="@\+id/version"[^>]*?)\s+app:layout_constraintEnd_toStartOf="@\+id/play_button"', r'\1', s)
s = edit(s, "version", android__layout_marginStart="0dp", android__layout_marginBottom="0dp")
s = edit(s, "play_button", android__textColor="#FFFFFFFF")
path.write_text(s, encoding="utf-8")

# Settings: thinner bars and a side panel on the right.
path = RES / "fragment_settings.xml"
s = path.read_text(encoding="utf-8")
s = edit(s, "bx_settings_header", android__layout_height="44dp")
for button in ("bx_settings_download", "bx_settings_home"):
    s = small_button(s, button)
# Categories stacked in a left column; options in a taller, slightly narrower panel on the right.
s = edit(s, "settings_layout", android__layout_width="190dp", android__layout_height="0dp",
         android__layout_marginTop="56dp", android__layout_marginBottom="8dp",
         app__layout_constraintBottom_toBottomOf="parent")
s = re.sub(r'(android:id="@\+id/settings_layout"[^>]*?)\s+app:layout_constraintEnd_toEndOf="parent"', r'\1', s)
s = edit(s, "bx_settings_back", android__layout_width="40dp", android__layout_height="32dp", android__padding="6dp")
s = re.sub(r'(android:id="@\+id/bx_settings_back"[^>]*?)\s+app:layout_constraintBottom_toBottomOf="parent"', r'\1', s)
s = edit(s, "settings_tab", android__layout_width="match_parent", android__layout_height="0dp",
         android__layout_marginTop="6dp", app__tab_orientation="VERTICAL",
         app__layout_constraintStart_toStartOf="parent", app__layout_constraintTop_toBottomOf="@+id/bx_settings_back",
         app__layout_constraintBottom_toBottomOf="parent")
s = re.sub(r'(android:id="@\+id/settings_tab"[^>]*?)\s+app:layout_constraintStart_toEndOf="@\+id/bx_settings_back"', r'\1', s)
head, sep, tabs = s.partition('android:id="@+id/settings_tab"')
start_tag, gt, items = tabs.partition(">")
items = items.replace('android:layout_width="wrap_content"\n                android:layout_height="match_parent"',
                      'android:layout_width="match_parent"\n                android:layout_height="40dp"')
s = head + sep + start_tag + gt + items
s = re.sub(r'(android:id="@\+id/settings_viewpager"[^>]*?)app:layout_constraintTop_toBottomOf="@\+id/settings_layout"',
           r'\1app:layout_constraintTop_toTopOf="parent"', s)
s = edit(s, "settings_viewpager", android__layout_marginTop="56dp", android__layout_marginEnd="10dp",
         android__layout_marginBottom="6dp", android__layout_marginStart="208dp")
items_from = s.index('android:id="@+id/settings_tab"')
s = s[:items_from] + s[items_from:].replace('android:textColor="@color/black_or_white"',
    'android:textColor="@color/black_or_white"\n                    android:textSize="12sp"')
path.write_text(s, encoding="utf-8")
# Version screens: rounded side panel with spaced buttons, tidy filter bar.
for name, ids in (("fragment_versions_list", ("create_path_button", "refresh_button", "return_button")),
                  ("fragment_version", ("return_button",))):
    path = RES / f"{name}.xml"
    s = path.read_text(encoding="utf-8")
    s = edit(s, "operate_main_layout", android__background="@drawable/background_card",
             android__layout_marginTop="8dp", android__layout_marginBottom="8dp", android__layout_marginEnd="10dp")
    s = edit(s, "shadowView", android__visibility="invisible")
    for view_id in ids:
        s = edit(s, view_id, android__layout_marginTop="6dp")
    if name == "fragment_versions_list":
        s = edit(s, "favorites_folder_tab", android__layout_marginStart="8dp")
        s = edit(s, "title_view", android__layout_marginStart="16dp", android__layout_marginTop="12dp",
                 android__textStyle="bold")
    else:
        s = edit(s, "search_version", android__paddingVertical="8dp")
    path.write_text(s, encoding="utf-8")

# Do not fetch or show the upstream project's announcements.
activity = Path("vendor/zalith-launcher-1/ZalithLauncher/src/main/java/net/kdt/pojavlaunch/LauncherActivity.java")
s = activity.read_text(encoding="utf-8")
if s.count("        checkNotice();\n") != 1:
    raise SystemExit("LauncherActivity: checkNotice call not found")
activity.write_text(s.replace("        checkNotice();\n", ""), encoding="utf-8")

# Recorder can use the microphone.
manifest = RES.parent.parent / "AndroidManifest.xml"
s = manifest.read_text(encoding="utf-8")
for permission in ("RECORD_AUDIO", "FOREGROUND_SERVICE_MICROPHONE"):
    if f'android.permission.{permission}"' not in s:
        s = s.replace("<application", f'<uses-permission android:name="android.permission.{permission}" />\n\n    <application', 1)
s, n = re.subn('android:foregroundServiceType="mediaProjection"', 'android:foregroundServiceType="mediaProjection|microphone"', s)
if n < 1:
    raise SystemExit("manifest: recorder service not found")
manifest.write_text(s, encoding="utf-8")
# ---- Clear glass, End background and proportions ----
import shutil

MAIN = RES.parent.parent
JAVA = MAIN / "java/com/movtery/zalithlauncher"


def replace_once(path, old, new):
    text = path.read_text(encoding="utf-8")
    if text.count(old) != 1:
        raise SystemExit(f"{path}: expected one {old!r}, found {text.count(old)}")
    path.write_text(text.replace(old, new), encoding="utf-8")


def glass(radius, top, bottom, stroke="#59FFFFFF"):
    return ('<?xml version="1.0" encoding="utf-8"?>\n'
            '<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">\n'
            f'    <corners android:radius="{radius}dp"/>\n'
            f'    <gradient android:angle="270" android:startColor="{top}" android:endColor="{bottom}"/>\n'
            f'    <stroke android:width="1dp" android:color="{stroke}"/>\n'
            '</shape>\n')


shapes = {"bx_glass_panel": glass(22, "#40FFFFFF", "#26201436"), "background_card": glass(18, "#33FFFFFF", "#33201436"),
          "bx_menu_panel": glass(20, "#D0403458", "#D0261C3C"), "background_item_unselected": glass(14, "#2EFFFFFF", "#14FFFFFF", "#40FFFFFF")}
for name, xml in shapes.items():
    targets = list(MAIN.glob(f"res/drawable*/{name}.xml"))
    if not targets:
        raise SystemExit(f"drawable not found: {name}")
    for target in targets:
        target.write_text(xml, encoding="utf-8")

colors = MAIN / "res/values-night/colors_night.xml"
text = colors.read_text(encoding="utf-8")
for name, value in (("menu_overlay", "#4D140E28"), ("background_item", "#33FFFFFF"), ("background_menu_top", "#4D140E28")):
    text, n = re.subn(rf'(<color name="{name}">)[^<]*(</color>)', rf"\g<1>{value}\g<2>", text)
    if n != 1:
        raise SystemExit(f"color not found: {name}")
colors.write_text(text, encoding="utf-8")

# The runtime glass: white and translucent instead of opaque purple.
liquid = next(MAIN.glob("java/**/BxLiquidGlass.kt"))
text = liquid.read_text(encoding="utf-8")
text, a = re.subn(r"val top = when \(style\) \{.*?\n        \}\n", "val tint = 255 - strength / 2\n        val top = when (style) {\n            \"solid\" -> Color.argb(235, 40, 30, 62)\n            \"dark\" -> Color.argb(alpha / 2, 18, 14, 32)\n            \"clear\" -> Color.argb(alpha / 5, 255, 255, 255)\n            else -> Color.argb(alpha / 3, tint, tint - 20, 255)\n        }\n", text, flags=re.S)
text, b = re.subn(r"val bottom = when \(style\) \{.*?\n        \}\n", "val bottom = when (style) {\n            \"solid\" -> Color.argb(235, 28, 20, 48)\n            \"dark\" -> Color.argb(alpha / 3, 10, 8, 22)\n            \"clear\" -> Color.argb(alpha / 8, 210, 225, 255)\n            else -> Color.argb(alpha / 4, 38, 24, 66)\n        }\n", text, flags=re.S)
if (a, b) != (1, 1):
    raise SystemExit("BxLiquidGlass: colours not found")
text = text.replace("view.elevation = view.resources.displayMetrics.density * if (reduced) 1f else 4f", "view.elevation = 0f")
liquid.write_text(text, encoding="utf-8")

# The End as the default background (a user image or video still wins).
(MAIN / "res/drawable-nodpi").mkdir(exist_ok=True)
shutil.copy("scripts/assets/bx_end.jpg", MAIN / "res/drawable-nodpi/bx_end.jpg")
replace_once(JAVA / "feature/background/BackgroundManager.kt",
             "ContextCompat.getDrawable(context, R.color.background_app)\n        )",
             "ContextCompat.getDrawable(context, R.drawable.bx_end)\n        )\n        backgroundView.scaleType = ImageView.ScaleType.CENTER_CROP")

# Home: visible title and a smaller version card.
path = RES / "fragment_launcher.xml"
s = path.read_text(encoding="utf-8")
s = edit(s, "bx_title", android__visibility="visible", android__layout_marginTop="14dp")
s = edit(s, "version", android__layout_height="66dp", app__layout_constraintWidth_percent="0.22")
s = edit(s, "version_icon", android__layout_width="18dp", android__layout_height="18dp")
s = edit(s, "version_name", android__textSize="12sp")
s = edit(s, "version_info", android__textSize="10sp")
s = edit(s, "manager_profile_button", android__layout_width="24dp", android__layout_height="24dp", android__padding="4dp")
s = s.replace('android:layout_height="36dp"\n                    android:layout_alignParentBottom', 'android:layout_height="24dp"\n                    android:layout_alignParentBottom')
s = s.replace('android:layout_marginStart="56dp"\n                    android:layout_marginEnd="48dp"', 'android:layout_marginStart="34dp"\n                    android:layout_marginEnd="32dp"')
path.write_text(s, encoding="utf-8")

# Settings: category names on one line, tabs inset from their card.
path = RES / "fragment_settings.xml"
s = path.read_text(encoding="utf-8")
s, n = re.subn(r'(\n\s*)(android:text="@string/setting_category_\w+")', r'\1\2\1android:singleLine="true"\1android:ellipsize="end"', s)
if n != 5:
    raise SystemExit(f"settings categories: found {n}")
s = re.sub(r'android:textSize="12sp"', 'android:textSize="11sp"', s)
s = edit(s, "settings_tab", android__padding="4dp")
path.write_text(s, encoding="utf-8")
# ---- Seven settings tabs: Pantalla, Controles, Juego, Launcher, Experimento, Tema, HUD ----
path = RES / "fragment_settings.xml"
s = path.read_text(encoding="utf-8")
for key, label in (("video", "Pantalla"), ("control", "Controles"), ("game", "Juego"),
                   ("launcher", "Launcher"), ("experimental", "Experimento")):
    s, n = re.subn(rf'android:text="@string/setting_category_{key}\w*"', f'android:text="{label}"', s)
    if n != 1:
        raise SystemExit(f"settings tab {key}: found {n}")
# Each tab is a whole container (icon + label), so new tabs copy the container.
blocks = re.findall(r'[ \t]*<com\.movtery\.zalithlauncher\.ui\.layout\.AnimRelativeLayout\b[\s\S]*?</com\.movtery\.zalithlauncher\.ui\.layout\.AnimRelativeLayout>\n', s)
tabs = {re.search(r'android:text="(\w+)"', block)[1]: block for block in blocks}


def new_tab(source, label, view_id):
    tab = tabs[source].replace(f'android:text="{source}"', f'android:text="{label}"')
    tab = re.sub(r'\s*android:id="@\+id/\w+_settings"', "", tab)
    tab = re.sub(r'(AnimRelativeLayout\b)', rf'\1\n                android:id="@+id/{view_id}"', tab, count=1)
    return tab.replace("_image", "_image_" + view_id)


s = s.replace(tabs["Experimento"], tabs["Experimento"] + new_tab("Launcher", "Tema", "bx_tab_theme") + new_tab("Juego", "HUD", "bx_tab_hud"))
s = s.replace("@dimen/_28sdp", "20dp")
items_from = s.index('android:id="@+id/settings_tab"')
s = s[:items_from] + s[items_from:].replace('android:layout_height="40dp"', 'android:layout_height="34dp"')
path.write_text(s, encoding="utf-8")

fragments = JAVA / "ui/fragment/settings"
replace_once(fragments / "SettingCategory.kt", "EXPERIMENTAL", "EXPERIMENTAL, THEME, HUD")
replace_once(fragments / "AbstractSettingsFragment.kt", "if (event.index == category.ordinal) {",
             'if (event.index == (arguments?.getInt("bxIndex", category.ordinal) ?: category.ordinal)) {')
for name, normal, special in (("Launcher", "launcher", "theme"), ("Game", "game", "hud")):
    replace_once(fragments / f"{name}SettingsFragment.kt", f'BxCenter.attach(requireActivity(), view, "{normal}")',
                 f'BxCenter.attach(requireActivity(), view, if (arguments?.containsKey("bxIndex") == true) "{special}" else "{normal}")')
settings = JAVA / "ui/fragment/SettingsFragment.kt"
replace_once(settings, "getItemCount(): Int = 5", "getItemCount(): Int = 7")
replace_once(settings, "                else -> VideoSettingsFragment()\n",
             '''                5 -> LauncherSettingsFragment(fragment).apply { arguments = android.os.Bundle().apply { putInt("bxIndex", 5) } }
                6 -> GameSettingsFragment().apply { arguments = android.os.Bundle().apply { putInt("bxIndex", 6) } }
                else -> VideoSettingsFragment()
''')
print("Bx compact layout applied.")
