"""Bx tools (AutoDetect, SafeLaunch, QuickSwitch, resources, themes, compatibility) and screen recording."""
import shutil
from pathlib import Path

MAIN = Path("vendor/zalith-launcher-1/ZalithLauncher/src/main")
JAVA, RES = MAIN / "java", MAIN / "res"
SRC = Path(__file__).parent / "bx"


def sub(path, old, new):
    text = path.read_text(encoding="utf-8")
    if text.count(old) != 1:
        raise SystemExit(f"{path}: expected one {old!r}, found {text.count(old)}")
    path.write_text(text.replace(old, new), encoding="utf-8")


target = JAVA / "com/movtery/zalithlauncher/ui"
for source in SRC.glob("*.kt"):
    shutil.copy(source, target / source.name)

(RES / "drawable/bx_record_icon.xml").write_text('''<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">
    <path android:fillColor="#FFFFFFFF" android:pathData="M3,7h12v10H3zM16,10.5l5,-3v9l-5,-3z" />
</vector>
''', encoding="utf-8")

home = RES / "layout/fragment_launcher.xml"
sub(home, 'android:id="@+id/bx_download_button"', 'android:id="@+id/bx_record_button"')
sub(home, 'app:layout_constraintEnd_toStartOf="@+id/bx_download_button"',
    'app:layout_constraintEnd_toStartOf="@+id/bx_record_button"')
sub(home, 'android:contentDescription="Descargas"', 'android:contentDescription="Grabar pantalla"')
sub(home, 'android:src="@drawable/ic_download"', 'android:src="@drawable/bx_record_icon"')


def entry(vid, label):
    return f'''<TextView
                android:id="@+id/{vid}"
                android:layout_width="match_parent"
                android:layout_height="48dp"
                android:layout_marginBottom="6dp"
                android:background="@drawable/background_item"
                android:gravity="center_vertical"
                android:paddingHorizontal="12dp"
                android:text="{label}"
                android:textColor="@color/primary_text"
                android:textSize="14sp" />

            '''


marker = '''<com.movtery.zalithlauncher.ui.layout.AnimRelativeLayout
                android:id="@+id/about_button"'''
sub(home, marker, entry("bx_tools_button", "Herramientas Bx") + entry("bx_downloads_entry", "Descargas") + marker)

menu = JAVA / "net/kdt/pojavlaunch/fragments/MainMenuFragment.java"
sub(menu, "binding.bxDownloadButton.setOnClickListener(", "binding.bxDownloadsEntry.setOnClickListener(")
sub(menu, "        binding.versionName.setSelected(true);\n",
    """        binding.bxRecordButton.setOnClickListener(v -> com.movtery.zalithlauncher.ui.BxRecordService.toggle(requireContext()));
        binding.bxToolsButton.setOnClickListener(v -> com.movtery.zalithlauncher.ui.BxTools.open(requireActivity(), () -> {
            refreshCurrentVersion();
            applyBxTheme();
        }));
        applyBxTheme();

        binding.versionName.setSelected(true);
""")
sub(menu, "    private void fillVersionRow(Version current) {\n",
    """    private void applyBxTheme() {
        com.movtery.zalithlauncher.ui.BxTools.applyTheme(binding.bxTopBar, binding.version, binding.playButton);
    }

    private void fillVersionRow(Version current) {
""")

manifest = MAIN / "AndroidManifest.xml"
sub(manifest, '<uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />',
    '<uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />\n'
    '    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION" />')
sub(manifest, "    </application>", '''        <activity
            android:name="com.movtery.zalithlauncher.ui.BxRecordActivity"
            android:exported="false"
            android:theme="@android:style/Theme.Translucent.NoTitleBar" />
        <service
            android:name="com.movtery.zalithlauncher.ui.BxRecordService"
            android:exported="false"
            android:foregroundServiceType="mediaProjection" />
    </application>''')
print("Bx tools applied.")
