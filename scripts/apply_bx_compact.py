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
print("Bx compact layout applied.")
