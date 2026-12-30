"""Bx home/settings layout and screen refresh rate option. Runs after the theme script."""
import re
from pathlib import Path

MAIN = Path("vendor/zalith-launcher-1/ZalithLauncher/src/main")
JAVA, RES = MAIN / "java", MAIN / "res"
APP = JAVA / "com/movtery/zalithlauncher"


def sub(path, old, new):
    text = path.read_text(encoding="utf-8")
    if text.count(old) != 1:
        raise SystemExit(f"{path}: expected one {old!r}, found {text.count(old)}")
    path.write_text(text.replace(old, new), encoding="utf-8")


def button(vid, icon, desc, constraint):
    return f'''        <ImageButton
            android:id="@+id/{vid}"
            android:layout_width="58dp"
            android:layout_height="40dp"
            android:layout_marginEnd="8dp"
            android:background="@drawable/background_item"
            android:contentDescription="{desc}"
            android:padding="8dp"
            android:scaleType="fitCenter"
            android:src="@drawable/{icon}"
            app:tint="@color/primary_text"
            app:layout_constraintBottom_toBottomOf="parent"
            {constraint}
            app:layout_constraintTop_toTopOf="parent" />

'''


def end_to(vid):
    return f'app:layout_constraintEnd_toStartOf="@+id/{vid}"'


END = 'app:layout_constraintEnd_toEndOf="parent"'

# ---- Home ----
home = RES / "layout/fragment_launcher.xml"
text = home.read_text(encoding="utf-8")
bar = (button("bx_menu_button", "bx_menu_icon", "Menú", end_to("bx_download_button"))
       + button("bx_download_button", "ic_download", "Descargas", end_to("bx_settings_button"))
       + button("bx_settings_button", "ic_menu_settings", "Ajustes", END))
text, n = re.subn(r'        <ImageButton\s+android:id="@\+id/bx_menu_button"[\s\S]*?(?=    </androidx\.constraintlayout)',
                  lambda m: bar, text)
if n != 1:
    raise SystemExit("fragment_launcher.xml: top bar buttons not found")
home.write_text(text, encoding="utf-8")

# Version card: title row with its gear, then the installed versions.
sub(home, 'android:layout_height="76dp"', 'android:layout_height="118dp"')
sub(home, 'app:layout_constraintWidth_percent="0.36"', 'app:layout_constraintWidth_percent="0.40"')
sub(home, '''                    android:layout_marginStart="4dp"
                    android:layout_centerVertical="true"
                    android:scaleType="centerInside"''', '''                    android:layout_marginStart="4dp"
                    android:layout_marginTop="4dp"
                    android:scaleType="centerInside"''')
sub(home, '''                    android:layout_marginEnd="4dp"
                    android:layout_centerVertical="true"
                    android:orientation="vertical">''', '''                    android:layout_marginEnd="48dp"
                    android:layout_marginTop="4dp"
                    android:orientation="vertical">''')
card_extra = '''
                <ImageButton
                    android:id="@+id/manager_profile_button"
                    android:layout_width="42dp"
                    android:layout_height="42dp"
                    android:layout_alignParentEnd="true"
                    android:background="?android:attr/selectableItemBackgroundBorderless"
                    android:contentDescription="Gestor de versiones"
                    android:padding="9dp"
                    android:scaleType="fitCenter"
                    android:src="@drawable/ic_menu_settings"
                    app:tint="@color/primary_text" />

                <HorizontalScrollView
                    android:layout_width="match_parent"
                    android:layout_height="46dp"
                    android:layout_alignParentBottom="true"
                    android:scrollbars="none">
                    <LinearLayout
                        android:id="@+id/bx_version_row"
                        android:layout_width="wrap_content"
                        android:layout_height="match_parent"
                        android:orientation="horizontal" />
                </HorizontalScrollView>
'''
text = home.read_text(encoding="utf-8")
text, n = re.subn(r'(android:id="@\+id/version_info"[\s\S]*?</LinearLayout>\n)', lambda m: m.group(1) + card_extra, text)
if n != 1:
    raise SystemExit("fragment_launcher.xml: version card not found")
home.write_text(text, encoding="utf-8")
sub(home, 'android:layout_height="60dp"', 'android:layout_height="76dp"')

menu = JAVA / "net/kdt/pojavlaunch/fragments/MainMenuFragment.java"
sub(menu, "import com.movtery.zalithlauncher.ui.fragment.ControlButtonFragment;\n",
    "import com.movtery.zalithlauncher.ui.fragment.ControlButtonFragment;\n"
    "import com.movtery.zalithlauncher.ui.fragment.DownloadFragment;\n"
    "import com.movtery.zalithlauncher.ui.fragment.SettingsFragment;\n")
sub(menu, "        binding.versionName.setSelected(true);\n",
    "        binding.bxDownloadButton.setOnClickListener(v -> ZHTools.swapFragmentWithAnim(this, DownloadFragment.class, DownloadFragment.TAG, null));\n"
    "        binding.bxSettingsButton.setOnClickListener(v -> ZHTools.swapFragmentWithAnim(this, SettingsFragment.class, SettingsFragment.TAG, null));\n\n"
    "        binding.versionName.setSelected(true);\n")
sub(menu, "        binding.versionInfo.setVisibility(versionInfoVisibility);\n    }\n",
    """        binding.versionInfo.setVisibility(versionInfoVisibility);
        fillVersionRow(version);
    }

    private void fillVersionRow(Version current) {
        binding.bxVersionRow.removeAllViews();
        int size = (int) Tools.dpToPx(42);
        int padding = (int) Tools.dpToPx(8);
        for (Version item : VersionsManager.INSTANCE.getVersions()) {
            android.widget.ImageView icon = new android.widget.ImageView(requireContext());
            android.widget.LinearLayout.LayoutParams params = new android.widget.LinearLayout.LayoutParams(size, size);
            params.setMarginEnd(padding);
            icon.setLayoutParams(params);
            icon.setPadding(padding, padding, padding, padding);
            boolean selected = current != null && current.getVersionName().equals(item.getVersionName());
            icon.setBackgroundResource(selected ? R.drawable.background_item_selected : R.drawable.background_item_unselected);
            icon.setContentDescription(item.getVersionName());
            new VersionIconUtils(item).start(icon);
            icon.setOnClickListener(v -> {
                if (isTaskRunning()) return;
                VersionsManager.INSTANCE.saveCurrentVersion(item.getVersionName());
                refreshCurrentVersion();
            });
            binding.bxVersionRow.addView(icon);
        }
    }
""")

# ---- Only one top bar on home and settings ----
activity = JAVA / "net/kdt/pojavlaunch/LauncherActivity.java"
sub(activity, "        public void onFragmentResumed(@NonNull FragmentManager fm, @NonNull Fragment f) {\n",
    """        public void onFragmentResumed(@NonNull FragmentManager fm, @NonNull Fragment f) {
            if (f.getId() == binding.containerFragment.getId()) {
                int bar = f instanceof MainMenuFragment || f instanceof SettingsFragment ? View.GONE : View.VISIBLE;
                binding.topLayout.setVisibility(bar);
                binding.shadowView.setVisibility(bar);
            }
""")

# ---- Settings ----
settings = RES / "layout/fragment_settings.xml"
header = '''    <androidx.constraintlayout.widget.ConstraintLayout
        android:id="@+id/bx_settings_header"
        android:layout_width="0dp"
        android:layout_height="58dp"
        android:layout_marginStart="10dp"
        android:layout_marginTop="8dp"
        android:layout_marginEnd="10dp"
        android:background="@drawable/bx_glass_panel"
        android:paddingStart="10dp"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toTopOf="parent">

        <include
            android:id="@+id/view_account"
            layout="@layout/view_account"
            android:layout_width="0dp"
            android:layout_height="match_parent"
            app:layout_constraintBottom_toBottomOf="parent"
            app:layout_constraintEnd_toStartOf="@+id/bx_settings_download"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintTop_toTopOf="parent" />

''' + button("bx_settings_download", "ic_download", "Descargas", end_to("bx_settings_home")) \
    + button("bx_settings_home", "bx_home_icon", "Inicio", END) \
    + "    </androidx.constraintlayout.widget.ConstraintLayout>\n"
text = settings.read_text(encoding="utf-8")
text, n = re.subn(r'    <androidx\.constraintlayout\.widget\.ConstraintLayout\s+android:id="@\+id/bx_settings_header"[\s\S]*?</androidx\.constraintlayout\.widget\.ConstraintLayout>\n',
                  lambda m: header, text)
if n != 1:
    raise SystemExit("fragment_settings.xml: header not found")
text = text.replace('android:layout_width="@dimen/_70sdp"', 'android:layout_width="wrap_content"')
text, n = re.subn(r'(\s*)(<com\.angcyo\.tablayout\.DslTabLayout)', lambda m: '''
''' + button("bx_settings_back", "bx_back_icon", "Atrás", 'app:layout_constraintStart_toStartOf="parent"')
    + "        " + m.group(2), text)
if n != 1:
    raise SystemExit("fragment_settings.xml: tab layout not found")
text, n = re.subn(r'(android:id="@\+id/settings_tab"[\s\S]*?)app:layout_constraintStart_toStartOf="parent"',
                  lambda m: m.group(1) + 'app:layout_constraintStart_toEndOf="@+id/bx_settings_back"', text, count=1)
if n != 1:
    raise SystemExit("fragment_settings.xml: tab constraint not found")
text, n = re.subn(r'(android:id="@\+id/settings_tab"\s+android:layout_width=")(?:match_parent|wrap_content)',
                  lambda m: m.group(1) + "0dp", text)
if n != 1:
    raise SystemExit("fragment_settings.xml: tab width not found")
settings.write_text(text, encoding="utf-8")

(RES / "drawable/bx_back_icon.xml").write_text('''<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">
    <path android:strokeColor="#FFFFFFFF" android:strokeWidth="2.5" android:pathData="M15,5L8,12L15,19" />
</vector>
''', encoding="utf-8")

fragment = APP / "ui/fragment/SettingsFragment.kt"
sub(fragment, "import com.movtery.zalithlauncher.ui.BxLiquidGlass\n",
    "import com.movtery.zalithlauncher.ui.BxLiquidGlass\n"
    "import com.movtery.zalithlauncher.ui.subassembly.account.AccountViewWrapper\n"
    "import com.movtery.zalithlauncher.utils.ZHTools\n")
sub(fragment, "        BxLiquidGlass.applyToTree(view)\n",
    """        BxLiquidGlass.applyToTree(view)
        AccountViewWrapper(this, binding.viewAccount).refreshAccountInfo()
        binding.bxSettingsBack.setOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() }
        binding.bxSettingsDownload.setOnClickListener {
            ZHTools.swapFragmentWithAnim(this, DownloadFragment::class.java, DownloadFragment.TAG, null)
        }
""")

# ---- Force the screen's highest refresh rate ----
(APP / "ui/BxRefreshRate.kt").write_text('''package com.movtery.zalithlauncher.ui

import android.app.Activity
import com.movtery.zalithlauncher.setting.AllSettings

object BxRefreshRate {
    /** Highest rate the screen offers at its current resolution. */
    @Suppress("DEPRECATION")
    private fun bestMode(activity: Activity) = activity.windowManager.defaultDisplay.let { display ->
        val now = display.mode
        display.supportedModes
            .filter { it.physicalWidth == now.physicalWidth && it.physicalHeight == now.physicalHeight }
            .maxByOrNull { it.refreshRate } ?: now
    }

    fun maxHz(activity: Activity): Int = Math.round(bestMode(activity).refreshRate)

    @JvmStatic
    fun apply(activity: Activity) {
        val params = activity.window.attributes
        val wanted = if (AllSettings.bxForceRefreshRate.getValue()) bestMode(activity).modeId else 0
        if (params.preferredDisplayModeId != wanted) {
            params.preferredDisplayModeId = wanted
            activity.window.attributes = params
        }
    }
}
''', encoding="utf-8")

sub(APP / "setting/AllSettings.kt", "        // Bx Liquid Glass appearance\n",
    """        @JvmStatic
        val bxForceRefreshRate = BooleanSettingUnit("bxForceRefreshRate", false)

        // Bx Liquid Glass appearance
""")

base = list(JAVA.rglob("BaseActivity.java"))
if len(base) != 1:
    raise SystemExit("BaseActivity.java not found")
sub(base[0], "        super.onPostResume();\n",
    "        super.onPostResume();\n        com.movtery.zalithlauncher.ui.BxRefreshRate.apply(this);\n")

video = RES / "layout/settings_fragment_video.xml"
row = '''<com.movtery.zalithlauncher.ui.layout.AnimRelativeLayout
                android:id="@+id/bx_force_hz_layout"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:background="?android:attr/selectableItemBackground"
                android:padding="@dimen/_12sdp">

                <TextView
                    android:id="@+id/bx_force_hz_title"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_alignParentStart="true"
                    android:layout_toStartOf="@+id/bx_force_hz"
                    android:text="Forzar frecuencia de actualización"
                    android:textColor="@color/black_or_white" />

                <TextView
                    android:id="@+id/bx_force_hz_summary"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_below="@+id/bx_force_hz_title"
                    android:layout_alignParentStart="true"
                    android:layout_toStartOf="@+id/bx_force_hz" />

                <Switch
                    android:id="@+id/bx_force_hz"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_alignParentEnd="true"
                    android:layout_centerVertical="true" />
            </com.movtery.zalithlauncher.ui.layout.AnimRelativeLayout>

            '''
text = video.read_text(encoding="utf-8")
text, n = re.subn(r'<com\.movtery\.zalithlauncher\.ui\.layout\.AnimRelativeLayout\s+android:id="@\+id/force_vsync_layout"',
                  lambda m: row + m.group(0), text)
if n != 1:
    raise SystemExit("settings_fragment_video.xml: force_vsync_layout not found")
video.write_text(text, encoding="utf-8")

code = APP / "ui/fragment/settings/VideoSettingsFragment.kt"
sub(code, "import com.movtery.zalithlauncher.setting.AllStaticSettings\n",
    "import com.movtery.zalithlauncher.setting.AllStaticSettings\nimport com.movtery.zalithlauncher.ui.BxRefreshRate\n")
sub(code, "        SwitchSettingsWrapper(\n            context,\n            AllSettings.forceVsync,\n",
    """        binding.bxForceHzSummary.text =
            "Pide a Android los ${BxRefreshRate.maxHz(context)} Hz de tu pantalla. El ahorro de batería puede impedirlo."
        SwitchSettingsWrapper(
            context,
            AllSettings.bxForceRefreshRate,
            binding.bxForceHzLayout,
            binding.bxForceHz
        ).setOnCheckedChangeListener { _, _, listener ->
            listener.onSave()
            BxRefreshRate.apply(context)
        }

        SwitchSettingsWrapper(
            context,
            AllSettings.forceVsync,
""")
print("Bx UI applied.")
