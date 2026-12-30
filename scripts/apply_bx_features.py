"""Connects the Bx tools in scripts/bx to the launcher. Runs after apply_bx_ui.py."""
import re
import shutil
from pathlib import Path

MAIN = Path("vendor/zalith-launcher-1/ZalithLauncher/src/main")
JAVA, RES = MAIN / "java", MAIN / "res"
APP = JAVA / "com/movtery/zalithlauncher"
POJAV = JAVA / "net/kdt/pojavlaunch"


def sub(path, old, new):
    text = path.read_text(encoding="utf-8")
    if text.count(old) != 1:
        raise SystemExit(f"{path}: expected one {old!r}, found {text.count(old)}")
    path.write_text(text.replace(old, new), encoding="utf-8")


(APP / "ui/bx").mkdir(parents=True, exist_ok=True)
for source in Path("scripts/bx").glob("*.kt"):
    shutil.copy(source, APP / "ui/bx" / source.name)

# Manifest: recorder and video picker.
manifest = MAIN / "AndroidManifest.xml"
sub(manifest, '<uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />',
    '<uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />\n'
    '    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION" />')
activity = ('        <activity android:name="com.movtery.zalithlauncher.ui.bx.{}" android:exported="false"\n'
            '            android:theme="@android:style/Theme.Translucent.NoTitleBar" />\n')
sub(manifest, "    </application>",
    activity.format("BxRecordActivity") + activity.format("BxVideoPickActivity")
    + '        <service android:name="com.movtery.zalithlauncher.ui.bx.BxRecordService" android:exported="false"\n'
    '            android:process=":recorder" android:foregroundServiceType="mediaProjection" />\n'
    "    </application>")

# Game: Vulkan options and custom resolution height.
jre = POJAV / "utils/JREUtils.java"
sub(jre, '        envMap.put("FORCE_VSYNC", String.valueOf(AllSettings.getForceVsync().getValue()));\n',
    '        envMap.put("FORCE_VSYNC", String.valueOf(AllSettings.getForceVsync().getValue()));\n'
    '        com.movtery.zalithlauncher.ui.bx.BxPrefs.addEnv(envMap);\n')
surface = POJAV / "MinecraftGLSurface.java"
sub(surface, "    public void refreshSize() {\n",
    "    public void refreshSize() {\n"
    '        int bxHeight = com.movtery.zalithlauncher.ui.bx.BxPrefs.intValue("height");\n'
    "        if (bxHeight > 0 && Tools.currentDisplayMetrics.heightPixels > 0) {\n"
    "            AllStaticSettings.scaleFactor = (float) bxHeight / Tools.currentDisplayMetrics.heightPixels;\n"
    "        }\n")

# Settings pages.
pages = {"Video": "video", "Game": "game", "Launcher": "launcher"}
for name, section in pages.items():
    path = APP / f"ui/fragment/settings/{name}SettingsFragment.kt"
    text = path.read_text(encoding="utf-8")
    text, n = re.subn(r"(override fun onViewCreated\(view: View, savedInstanceState: Bundle\?\) \{\n)",
                      lambda m: m.group(1) + f'        com.movtery.zalithlauncher.ui.bx.BxCenter.attach(requireActivity(), view, "{section}")\n', text)
    if n != 1:
        raise SystemExit(f"{path}: onViewCreated not found")
    path.write_text(text, encoding="utf-8")

# Home: record button, social chip, theme.
home = RES / "layout/fragment_launcher.xml"
sub(home, 'app:layout_constraintEnd_toStartOf="@+id/bx_download_button"\n            app:layout_constraintTop_toTopOf="parent" />',
    'app:layout_constraintEnd_toStartOf="@+id/bx_record_button"\n            app:layout_constraintTop_toTopOf="parent" />\n\n'
    '''        <ImageButton
            android:id="@+id/bx_record_button"
            android:layout_width="58dp"
            android:layout_height="40dp"
            android:layout_marginEnd="8dp"
            android:background="@drawable/background_item"
            android:contentDescription="Grabadora"
            android:padding="8dp"
            android:scaleType="fitCenter"
            android:src="@drawable/bx_record_icon"
            app:layout_constraintBottom_toBottomOf="parent"
            app:layout_constraintEnd_toStartOf="@+id/bx_download_button"
            app:layout_constraintTop_toTopOf="parent" />''')
sub(home, '    <androidx.constraintlayout.widget.ConstraintLayout\n        android:id="@+id/launcher_menu"',
    '''    <TextView
        android:id="@+id/bx_social"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:background="@drawable/background_item"
        android:paddingHorizontal="14dp"
        android:paddingVertical="6dp"
        android:textColor="@color/primary_text"
        android:visibility="gone"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toBottomOf="@id/bx_title" />

    <androidx.constraintlayout.widget.ConstraintLayout
        android:id="@+id/launcher_menu"''')
(RES / "drawable/bx_record_icon.xml").write_text('''<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">
    <path android:fillColor="#FFFFFFFF" android:pathData="M3,7h12v10H3zM16,11l6,-4v10l-6,-4z" />
</vector>
''', encoding="utf-8")

menu = POJAV / "fragments/MainMenuFragment.java"
sub(menu, "        binding.versionName.setSelected(true);\n",
    "        binding.bxRecordButton.setOnClickListener(v -> com.movtery.zalithlauncher.ui.bx.BxCenter.recorder(requireActivity()));\n"
    "        binding.versionName.setSelected(true);\n")
sub(menu, "    @Override\n    public void onStart() {\n",
    "    @Override\n    public void onResume() {\n        super.onResume();\n"
    "        com.movtery.zalithlauncher.ui.bx.BxTheme.applyHome(binding.getRoot());\n    }\n\n"
    "    @Override\n    public void onStart() {\n")

launcher = POJAV / "LauncherActivity.java"
sub(launcher, "    protected void onResume() {\n",
    "    protected void onResume() {\n        com.movtery.zalithlauncher.ui.bx.BxVideoBackground.attach(this);\n")
text = launcher.read_text(encoding="utf-8")
stop = "    @Override\n    protected void onStop() {\n"
call = "        com.movtery.zalithlauncher.ui.bx.BxVideoBackground.detach(this);\n"
if stop in text:
    launcher.write_text(text.replace(stop, stop + call, 1), encoding="utf-8")
else:
    head, brace, tail = text.rpartition("}")
    launcher.write_text(head + stop + call + "        super.onStop();\n    }\n" + brace + tail, encoding="utf-8")
print("Bx features applied.")
