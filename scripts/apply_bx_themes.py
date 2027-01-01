"""Theme picker, dialog styling and proportion fixes. Runs after apply_bx_compact.py."""
import re
import shutil
from pathlib import Path

MAIN = Path("vendor/zalith-launcher-1/ZalithLauncher/src/main")
JAVA, RES = MAIN / "java", MAIN / "res"
APP = JAVA / "com/movtery/zalithlauncher"
POJAV = JAVA / "net/kdt/pojavlaunch"


def sub(path, old, new, count=1):
    text = path.read_text(encoding="utf-8")
    if text.count(old) != count:
        raise SystemExit(f"{path}: expected {count} of {old!r}, found {text.count(old)}")
    path.write_text(text.replace(old, new), encoding="utf-8")


def regex(path, pattern, new):
    text, n = re.subn(pattern, new, path.read_text(encoding="utf-8"), count=1)
    if n != 1:
        raise SystemExit(f"{path}: pattern not found {pattern!r}")
    path.write_text(text, encoding="utf-8")


# Wallpapers: 2560 px versions upscaled with Real-ESRGAN, copied as they are.
for picture in Path("scripts/assets/themes").glob("*.jpg"):
    shutil.copy(picture, RES / "drawable-nodpi" / picture.name)

accents = {"End": "#B59BFF", "Blackhole": "#E58A5C", "Lake": "#FFC857", "Valley": "#9CCB6B", "Nebula": "#8FA2FF"}
styles = "".join(
    f'    <style name="BxAccent{name}"><item name="colorAccent">{color}</item>'
    f'<item name="android:colorAccent">{color}</item></style>\n' for name, color in accents.items())
(RES / "values/bx_themes.xml").write_text(f"<resources>\n{styles}</resources>\n", encoding="utf-8")

sub(MAIN / "AndroidManifest.xml", "    </application>",
    '        <activity android:name="com.movtery.zalithlauncher.ui.bx.BxThemePickerActivity" android:exported="false"\n'
    '            android:screenOrientation="sensorLandscape"\n'
    '            android:theme="@android:style/Theme.DeviceDefault.NoActionBar.Fullscreen" />\n'
    "    </application>")

sub(APP / "feature/background/BackgroundManager.kt", "R.drawable.bx_end)",
    "com.movtery.zalithlauncher.ui.bx.BxThemes.image())")

launcher = POJAV / "LauncherActivity.java"
regex(launcher, r"(protected void onCreate\(Bundle savedInstanceState\) \{\n)",
      r"\1        com.movtery.zalithlauncher.ui.bx.BxThemes.applyStyle(this);\n")
# Repaint the wallpaper when coming back from the picker.
sub(launcher, "        com.movtery.zalithlauncher.ui.bx.BxVideoBackground.attach(this);\n",
    "        refreshBackground();\n        com.movtery.zalithlauncher.ui.bx.BxTint.install(this);\n"
    "        com.movtery.zalithlauncher.ui.bx.BxBoost.smoothMenus(this);\n"
    "        com.movtery.zalithlauncher.ui.bx.BxVideoBackground.attach(this);\n")
(RES / "values/bx_tint_ids.xml").write_text(
    '<resources>\n    <item name="bx_tint" type="id"/>\n    <item name="bx_tint_listener" type="id"/>\n'
    '    <item name="bx_tint_original" type="id"/>\n</resources>\n', encoding="utf-8")

regex(APP / "ui/activity/SplashActivity.kt", r"(\n([ \t]*)setContentView\([^\n]*\))",
      r"\1\n\2com.movtery.zalithlauncher.ui.bx.BxThemes.paintSplash(this)")
splash = RES / "layout/activity_splash.xml"
sub(splash, 'android:background="@color/background_menu_top"', 'android:background="@android:color/transparent"')

# System dialogs (recorder, lists, confirmations) get the same glass as the custom ones.
night = RES / "values-night/styles.xml"
sub(night, '<item name="windowActionBar">false</item>',
    '<item name="windowActionBar">false</item>\n'
    '        <item name="android:alertDialogTheme">@style/CustomAlertDialogTheme</item>\n'
    '        <item name="alertDialogTheme">@style/CustomAlertDialogTheme</item>')


def panel(name, top, bottom, radius):
    (RES / f"drawable/{name}.xml").write_text(
        '<shape xmlns:android="http://schemas.android.com/apk/res/android">\n'
        f'    <corners android:radius="{radius}dp"/>\n'
        f'    <gradient android:angle="270" android:startColor="{top}" android:endColor="{bottom}"/>\n'
        '    <stroke android:width="1dp" android:color="#59FFFFFF"/>\n</shape>\n', encoding="utf-8")


panel("bx_drawer_panel", "#F22A2140", "#F2120E22", 20)
panel("bx_task_panel", "#B3201A34", "#D9100C1E", 18)
sub(RES / "layout/view_game_menu.xml", '@drawable/background_card"\n    android:padding', '@drawable/bx_drawer_panel"\n    android:padding')
sub(RES / "layout/view_progress.xml", 'android:background="@color/menu_overlay"', 'android:background="@drawable/bx_task_panel"')
(RES / "drawable/view_text_progressbar.xml").write_text(
    '''<layer-list xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:id="@android:id/background">
        <shape><corners android:radius="10dp"/><solid android:color="#33FFFFFF"/></shape>
    </item>
    <item android:id="@android:id/progress">
        <clip><shape><corners android:radius="10dp"/><solid android:color="@color/menu_progress"/></shape></clip>
    </item>
</layer-list>
''', encoding="utf-8")

# Home version card: grows with its content, shortcuts sit under the text instead of over it.
home = RES / "layout/fragment_launcher.xml"
regex(home, r'(android:id="@\+id/version"\s+android:layout_width="0dp"\s+android:layout_height=)"66dp"', r'\1"wrap_content"')
regex(home, r'(<LinearLayout)(\s+android:layout_width="match_parent"\s+android:layout_height="wrap_content"\s+android:layout_marginStart="34dp")',
      r'\1\n                    android:id="@+id/bx_version_text"\2')
regex(home, r'android:layout_height="24dp"\s+android:layout_alignParentBottom="true"',
      'android:layout_height="32dp"\n                    android:layout_below="@id/bx_version_text"\n                    android:layout_marginTop="4dp"')
menu = POJAV / "fragments/MainMenuFragment.java"
sub(menu, "int size = (int) Tools.dpToPx(42);", "int size = (int) Tools.dpToPx(32);")
sub(menu, "int padding = (int) Tools.dpToPx(8);", "int padding = (int) Tools.dpToPx(6);")

# Version manager: shorter rows so the whole list is in proportion.
manager = RES / "layout/fragment_version_manager.xml"
text = manager.read_text(encoding="utf-8")
text, n = re.subn(r"<com\.movtery\.zalithlauncher\.ui\.view\.AnimButton\b",
                  lambda m: m[0] + '\n                android:minHeight="0dp"\n                android:textSize="12sp"', text)
if not n:
    raise SystemExit("version manager: no buttons")
text = text.replace("@dimen/_32sdp", "@dimen/_22sdp").replace("@dimen/_14sdp", "@dimen/_6sdp")
manager.write_text(text, encoding="utf-8")
# Drop-down lists need a solid background, or their text mixes with the screen behind.
panel("bx_popup", "#FF241C3A", "#FF161126", 16)
for layout in (RES / "layout").glob("*.xml"):
    text = layout.read_text(encoding="utf-8")
    fixed = text.replace('app:spinner_popup_background="@drawable/background_edit_box"',
                         'app:spinner_popup_background="@drawable/bx_popup"')
    if fixed != text:
        layout.write_text(fixed, encoding="utf-8")

# Layouts from forks with a newer version number are read like version 8 ones.
sub(POJAV / "customcontrols/LayoutConverter.java", "if (version == 8) {", "if (version >= 8) {")
# Settings: side tabs closer together and a little narrower, so the content gets more room.
settings = RES / "layout/fragment_settings.xml"
text = settings.read_text(encoding="utf-8")
if 'android:layout_margin="6dp"' not in text:
    raise SystemExit("settings tabs: margin not found")
text = text.replace('android:layout_margin="6dp"', 'android:layout_marginHorizontal="4dp"\n                android:layout_marginVertical="2dp"')
text = text.replace('android:layout_width="190dp"', 'android:layout_width="170dp"')
text = text.replace('android:layout_marginStart="208dp"', 'android:layout_marginStart="184dp"')
settings.write_text(text, encoding="utf-8")
# ---- Steady camera: a second finger no longer drops a frame or moves the view to another finger ----
sub(POJAV / "customcontrols/mouse/PointerTracker.java",
    "if(trackedPointerIndex == -1 || mPointerCount != pointerCount || mColdStart) {",
    "if(trackedPointerIndex == -1 || mColdStart) {")

# ---- Renderers: a missing or unsupported one falls back instead of leaving the game without any ----
sub(POJAV / "MainActivity.java",
    "setCurrentRenderer(this, minecraftVersion.getRenderer(), false);",
    "setCurrentRenderer(this, minecraftVersion.getRenderer(), true);")
# Freedreno only works on Adreno and Panfrost only on Mali. Unknown GPUs keep both.
sub(APP / "renderer/Renderers.kt",
    "            compatibleRenderers1.add(renderer)\n",
    "            val gpu = com.movtery.zalithlauncher.ui.bx.BxTools.gpuName()\n"
    "            if (renderer.getRendererId() == \"gallium_freedreno\" && gpu.contains(\"Mali\", true)) return@forEach\n"
    "            if (renderer.getRendererId() == \"gallium_panfrost\" && gpu.contains(\"Adreno\", true)) return@forEach\n"
    "            compatibleRenderers1.add(renderer)\n")
print("Bx themes applied.")
