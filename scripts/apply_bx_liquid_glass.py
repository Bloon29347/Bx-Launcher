from pathlib import Path

root = Path("vendor/zalith-launcher-1/ZalithLauncher/src/main")
java = root / "java"
res = root / "res"

def replace_once(path, old, new):
    data = path.read_text(encoding="utf-8")
    count = data.count(old)
    if count != 1:
        raise SystemExit(f"{path}: expected one insertion point, got {count}: {old[:100]!r}")
    path.write_text(data.replace(old, new), encoding="utf-8")

settings = java / "com/movtery/zalithlauncher/setting/AllSettings.kt"
replace_once(settings, "        // Experimental\n", """        // Bx Liquid Glass appearance
        @JvmStatic
        val bxLiquidGlassEnabled = BooleanSettingUnit("bxLiquidGlassEnabled", true)

        @JvmStatic
        val bxLiquidGlassOpacity = IntSettingUnit("bxLiquidGlassOpacity", 72)

        @JvmStatic
        val bxLiquidGlassStrength = IntSettingUnit("bxLiquidGlassStrength", 55)

        @JvmStatic
        val bxLiquidGlassReduced = BooleanSettingUnit("bxLiquidGlassReduced", false)

        @JvmStatic
        val bxLiquidGlassStyle = StringSettingUnit("bxLiquidGlassStyle", "frosted")

        // Experimental
""")

ids = res / "values/ids.xml"
if not ids.exists():
    ids.write_text("""<?xml version="1.0" encoding="utf-8"?>
<resources>
    <item name="bx_glass_original_background" type="id" />
</resources>
""", encoding="utf-8")
else:
    data = ids.read_text(encoding="utf-8")
    if 'name="bx_glass_original_background"' not in data:
        replace_once(ids, "</resources>", '    <item name="bx_glass_original_background" type="id" />\n</resources>')

glass = java / "com/movtery/zalithlauncher/ui/BxLiquidGlass.kt"
glass.parent.mkdir(parents=True, exist_ok=True)
glass.write_text("""package com.movtery.zalithlauncher.ui

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.AllSettings

/**
 * Lightweight Bx glass surfaces. Uses native drawable rendering only:
 * unsupported devices fall back to translucent/opaque material without
 * requiring GPU blur extensions or changing the Minecraft renderer.
 */
object BxLiquidGlass {
    fun applyToTree(view: View) {
        val night = view.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        if (!AllSettings.bxLiquidGlassEnabled.getValue() || night != android.content.res.Configuration.UI_MODE_NIGHT_YES) {
            restoreTree(view)
            return
        }
        applySurface(view)
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) applyToTree(view.getChildAt(index))
        }
    }

    private fun restoreTree(view: View) {
        val original = view.getTag(R.id.bx_glass_original_background)
        if (original is android.graphics.drawable.Drawable) {
            view.background = original
            view.setTag(R.id.bx_glass_original_background, null)
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) restoreTree(view.getChildAt(index))
        }
    }

    private fun applySurface(view: View) {
        // Only skin real container surfaces. Never replace text, icons, controls,
        // ripple feedback or custom drawable buttons.
        if (view !is ViewGroup || view.background == null) return
        if (view.background is android.graphics.drawable.RippleDrawable || view.background is android.graphics.drawable.StateListDrawable) return
        if (view is android.widget.ScrollView || view is android.widget.HorizontalScrollView) return
        if (view.getTag(R.id.bx_glass_original_background) == null) {
            view.setTag(R.id.bx_glass_original_background, view.background)
        }
        val reduced = AllSettings.bxLiquidGlassReduced.getValue()
        val opacity = AllSettings.bxLiquidGlassOpacity.getValue().coerceIn(25, 96)
        val strength = AllSettings.bxLiquidGlassStrength.getValue().coerceIn(0, 100)
        val style = AllSettings.bxLiquidGlassStyle.getValue()

        val alpha = if (reduced || style == "solid") 235 else (opacity * 255 / 100)
        val top = when (style) {
            "clear" -> Color.argb(alpha, 238, 246, 255)
            "dark" -> Color.argb(alpha, 18, 18, 38)
            else -> Color.argb(alpha, 226 + strength / 8, 235 + strength / 12, 255)
        }
        val bottom = when (style) {
            "clear" -> Color.argb((alpha * 0.78f).toInt(), 200, 220, 255)
            "dark" -> Color.argb((alpha * 0.88f).toInt(), 30, 22, 58)
            else -> Color.argb((alpha * 0.82f).toInt(), 150, 170, 220)
        }
        val drawable = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(top, bottom))
        drawable.cornerRadius = view.resources.displayMetrics.density * if (reduced) 12f else 20f
        drawable.setStroke(
            (view.resources.displayMetrics.density * if (reduced) 0.7f else 1.1f).toInt().coerceAtLeast(1),
            Color.argb(if (reduced) 55 else 105, 255, 255, 255)
        )
        view.background = drawable
        view.elevation = view.resources.displayMetrics.density * if (reduced) 1f else 4f
    }
}
""", encoding="utf-8")

# Apply a violet-tinted glass material instead of the upstream pale blue surface.
glass_source = glass.read_text(encoding="utf-8")
glass_source = glass_source.replace(
    "Color.argb(alpha, 226 + strength / 8, 235 + strength / 12, 255)",
    "Color.argb(alpha, 112 + strength / 4, 82 + strength / 5, 168 + strength / 3)"
)
glass_source = glass_source.replace(
    "Color.argb((alpha * 0.82f).toInt(), 150, 170, 220)",
    "Color.argb((alpha * 0.82f).toInt(), 65, 42, 110)"
)
glass.write_text(glass_source, encoding="utf-8")

main = java / "net/kdt/pojavlaunch/fragments/MainMenuFragment.java"
replace_once(main,
    "import com.movtery.zalithlauncher.ui.fragment.AboutFragment;\n",
    "import com.movtery.zalithlauncher.ui.BxLiquidGlass;\nimport com.movtery.zalithlauncher.ui.fragment.AboutFragment;\n")
replace_once(main,
    "    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {\n",
    "    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {\n        BxLiquidGlass.INSTANCE.applyToTree(view);\n")

settings_fragment = java / "com/movtery/zalithlauncher/ui/fragment/SettingsFragment.kt"
replace_once(settings_fragment,
    "import com.movtery.zalithlauncher.setting.Settings\n",
    "import com.movtery.zalithlauncher.setting.Settings\nimport com.movtery.zalithlauncher.ui.BxLiquidGlass\n")
replace_once(settings_fragment,
    "    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {\n        initViewPager()\n",
    "    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {\n        BxLiquidGlass.applyToTree(view)\n        initViewPager()\n")
replace_once(settings_fragment,
    "        initViewPager()\n",
    "        initViewPager()\n        binding.bxSettingsHome.setOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() }\n")

launcher_settings = java / "com/movtery/zalithlauncher/ui/fragment/settings/LauncherSettingsFragment.kt"
replace_once(launcher_settings,
    "import android.view.ViewGroup\n",
    "import android.view.ViewGroup\nimport android.graphics.Color\nimport android.widget.LinearLayout\nimport android.widget.SeekBar\nimport android.widget.Spinner\nimport android.widget.ArrayAdapter\nimport android.widget.Switch\nimport android.widget.TextView\n")
replace_once(launcher_settings,
    "import com.movtery.zalithlauncher.setting.AllSettings\n",
    "import com.movtery.zalithlauncher.setting.AllSettings\nimport com.movtery.zalithlauncher.setting.Settings\nimport com.movtery.zalithlauncher.ui.BxLiquidGlass\n")
replace_once(launcher_settings,
    "        val context = requireContext()\n",
    """        val context = requireContext()
        addBxLiquidGlassControls()
        BxLiquidGlass.applyToTree(view)
""")
# Add a compact native preference panel to the existing launcher settings page.
replace_once(launcher_settings,
    "    override fun slideIn(animPlayer: AnimPlayer) {\n",
    """    private fun addBxLiquidGlassControls() {
        val context = requireContext()
        val scroll = binding.root as? android.widget.ScrollView ?: return
        val content = scroll.getChildAt(0) as? ViewGroup ?: return
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 22, 24, 22)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.argb(225, 28, 24, 52))
                cornerRadius = 22f * resources.displayMetrics.density
                setStroke((resources.displayMetrics.density).toInt().coerceAtLeast(1), Color.argb(95, 255, 255, 255))
            }
            elevation = 4f * resources.displayMetrics.density
        }
        val title = TextView(context).apply {
            text = "Bx Liquid Glass"
            textSize = 18f
            setTextColor(Color.WHITE)
        }
        val description = TextView(context).apply {
            text = "Personaliza los paneles translúcidos. En equipos sin soporte de desenfoque se usa un acabado ligero de reserva."
            textSize = 12f
            setTextColor(Color.LTGRAY)
        }
        card.addView(title)
        card.addView(description)

        fun label(text: String) {
            card.addView(TextView(context).apply {
                this.text = text
                textSize = 13f
                setTextColor(Color.WHITE)
                setPadding(0, 18, 0, 2)
            })
        }
        fun saveAndRefresh(key: String, value: Any) {
            Settings.Manager.put(key, value).save()
            BxLiquidGlass.applyToTree(binding.root)
        }

        val enabled = Switch(context).apply {
            text = "Activar Liquid Glass"
            setTextColor(Color.WHITE)
            isChecked = AllSettings.bxLiquidGlassEnabled.getValue()
            setOnCheckedChangeListener { _, checked -> saveAndRefresh("bxLiquidGlassEnabled", checked) }
        }
        card.addView(enabled)

        label("Transparencia")
        val opacity = SeekBar(context).apply {
            max = 71
            progress = AllSettings.bxLiquidGlassOpacity.getValue().coerceIn(25, 96) - 25
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) saveAndRefresh("bxLiquidGlassOpacity", progress + 25)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        card.addView(opacity)

        label("Intensidad del efecto")
        val strength = SeekBar(context).apply {
            max = 100
            progress = AllSettings.bxLiquidGlassStrength.getValue().coerceIn(0, 100)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) saveAndRefresh("bxLiquidGlassStrength", progress)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        card.addView(strength)

        label("Estilo de panel")
        val style = Spinner(context)
        val styles = listOf("Frosted", "Clear", "Dark", "Solid")
        style.adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, styles)
        style.setSelection(listOf("frosted", "clear", "dark", "solid").indexOf(AllSettings.bxLiquidGlassStyle.getValue()).coerceAtLeast(0))
        style.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                saveAndRefresh("bxLiquidGlassStyle", listOf("frosted", "clear", "dark", "solid")[position])
            }
        }
        card.addView(style)

        val reduced = Switch(context).apply {
            text = "Efectos reducidos (más ligero)"
            setTextColor(Color.WHITE)
            isChecked = AllSettings.bxLiquidGlassReduced.getValue()
            setOnCheckedChangeListener { _, checked -> saveAndRefresh("bxLiquidGlassReduced", checked) }
        }
        card.addView(reduced)

        val params = ViewGroup.MarginLayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        params.setMargins(0, 0, 0, (16 * resources.displayMetrics.density).toInt())
        content.addView(card, params)
    }

    override fun slideIn(animPlayer: AnimPlayer) {
""")

# Rework the settings navigation into the horizontal glass tab strip shown in
# the Bx design reference. Keep the existing tab IDs and ViewPager wiring.
settings_layout = res / "layout/fragment_settings.xml"
replace_once(settings_layout,
    'android:id="@+id/settings_viewpager"\n        android:layout_width="0dp"\n        android:layout_height="0dp"\n        android:layout_marginStart="@dimen/_minus4sdp"\n        app:layout_constraintBottom_toBottomOf="parent"\n        app:layout_constraintEnd_toEndOf="parent"\n        app:layout_constraintStart_toEndOf="@+id/settings_layout"\n        app:layout_constraintTop_toTopOf="parent" />',
    'android:id="@+id/settings_viewpager"\n        android:layout_width="0dp"\n        android:layout_height="0dp"\n        android:layout_marginTop="8dp"\n        app:layout_constraintBottom_toBottomOf="parent"\n        app:layout_constraintEnd_toEndOf="parent"\n        app:layout_constraintStart_toStartOf="parent"\n        app:layout_constraintTop_toBottomOf="@+id/settings_layout" />')
replace_once(settings_layout,
    'android:id="@+id/settings_layout"\n        android:layout_width="wrap_content"\n        android:layout_height="0dp"\n        app:layout_constraintBottom_toBottomOf="parent"\n        app:layout_constraintStart_toStartOf="parent"\n        app:layout_constraintTop_toTopOf="parent">',
    'android:id="@+id/settings_layout"\n        android:layout_width="match_parent"\n        android:layout_height="58dp"\n        android:layout_marginStart="10dp"\n        android:layout_marginTop="72dp"\n        android:layout_marginEnd="10dp"\n        app:layout_constraintEnd_toEndOf="parent"\n        app:layout_constraintStart_toStartOf="parent"\n        app:layout_constraintTop_toTopOf="parent">')
replace_once(settings_layout,
    'android:layout_width="wrap_content"\n            android:layout_height="match_parent"\n            android:background="@color/menu_overlay"',
    'android:layout_width="match_parent"\n            android:layout_height="match_parent"\n            android:background="@drawable/background_card"')
replace_once(settings_layout,
    'app:tab_orientation="VERTICAL"',
    'app:tab_orientation="HORIZONTAL"')
replace_once(settings_layout,
    'app:layout_constraintEnd_toStartOf="@+id/shadowView"',
    'app:layout_constraintEnd_toEndOf="parent"')
replace_once(settings_layout,
    'android:id="@+id/shadowView"\n            android:layout_width="match_parent"\n            android:layout_height="1dp"',
    'android:id="@+id/shadowView"\n            android:layout_width="0dp"\n            android:layout_height="0dp"\n            android:visibility="gone"')
# Horizontal tabs need natural text width; 0dp widths were intended for the old vertical rail.
tab_xml = settings_layout.read_text(encoding="utf-8")
tab_xml = tab_xml.replace('android:layout_width="0dp"\n                    android:layout_height="wrap_content"\n                    android:layout_alignParentEnd="true"',
                          'android:layout_width="wrap_content"\n                    android:layout_height="wrap_content"')
settings_layout.write_text(tab_xml, encoding="utf-8")

# Bx settings header above the horizontal category strip.
settings_content = settings_layout.read_text(encoding="utf-8")
header = """    <androidx.constraintlayout.widget.ConstraintLayout
        android:id="@+id/bx_settings_header"
        android:layout_width="0dp"
        android:layout_height="58dp"
        android:layout_marginStart="10dp"
        android:layout_marginTop="8dp"
        android:layout_marginEnd="10dp"
        android:background="@drawable/background_item"
        android:paddingStart="16dp"
        android:paddingEnd="12dp"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toTopOf="parent">

        <TextView
            android:id="@+id/bx_settings_title"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:text="Bx Launcher"
            android:textColor="@color/primary_text"
            android:textSize="18sp"
            android:textStyle="bold"
            app:layout_constraintBottom_toTopOf="@+id/bx_settings_subtitle"
            app:layout_constraintEnd_toStartOf="@+id/bx_settings_home"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintTop_toTopOf="parent"
            app:layout_constraintVertical_chainStyle="packed" />

        <TextView
            android:id="@+id/bx_settings_subtitle"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:text="Configuración"
            android:textColor="@color/secondary_text"
            android:textSize="12sp"
            app:layout_constraintBottom_toBottomOf="parent"
            app:layout_constraintEnd_toStartOf="@+id/bx_settings_home"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintTop_toBottomOf="@+id/bx_settings_title" />

        <ImageButton
            android:id="@+id/bx_settings_home"
            android:layout_width="44dp"
            android:layout_height="44dp"
            android:background="?android:attr/selectableItemBackgroundBorderless"
            android:contentDescription="Volver al inicio"
            android:padding="9dp"
            android:src="@drawable/ic_setting"
            app:layout_constraintBottom_toBottomOf="parent"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintTop_toTopOf="parent" />
    </androidx.constraintlayout.widget.ConstraintLayout>

"""
if 'android:id="@+id/bx_settings_header"' not in settings_content:
    settings_content = settings_content.replace('    <androidx.viewpager2.widget.ViewPager2', header + '    <androidx.viewpager2.widget.ViewPager2', 1)
settings_layout.write_text(settings_content, encoding="utf-8")

replace_once(settings_layout,
    'android:layout_width="@dimen/_4sdp"\n            android:layout_height="0dp"',
    'android:layout_width="match_parent"\n            android:layout_height="1dp"')
# Make each tab compact enough to fit on landscape phones/tablets; the tab IDs
# and ViewPager indices remain unchanged.
tab_old = 'android:layout_width="wrap_content"\n                android:layout_height="wrap_content"\n                android:padding="@dimen/_8sdp"'
tab_new = 'android:layout_width="wrap_content"\n                android:layout_height="match_parent"\n                android:paddingHorizontal="8dp"\n                android:paddingVertical="6dp"'
tab_content = settings_layout.read_text(encoding="utf-8")
tab_count = tab_content.count(tab_old)
if tab_count != 5:
    raise SystemExit(f"fragment_settings.xml: expected 5 tab entries, found {tab_count}")
settings_layout.write_text(tab_content.replace(tab_old, tab_new), encoding="utf-8")



# Thorium-inspired Bx home layout. Preserve every upstream view ID used by
# MainMenuFragment and AccountViewWrapper; only rearrange their presentation.
launcher_layout = res / "layout/fragment_launcher.xml"
launcher_layout.write_text("""<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    xmlns:tools="http://schemas.android.com/tools"
    android:id="@+id/fragment_menu_main"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@android:color/transparent"
    tools:ignore="ContentDescription">

    <androidx.constraintlayout.widget.ConstraintLayout
        android:id="@+id/bx_top_bar"
        android:layout_width="0dp"
        android:layout_height="58dp"
        android:layout_marginStart="10dp"
        android:layout_marginTop="8dp"
        android:layout_marginEnd="10dp"
        android:background="@drawable/background_item"
        android:paddingStart="10dp"
        android:paddingEnd="8dp"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toTopOf="parent">

        <include
            android:id="@+id/view_account"
            layout="@layout/view_account"
            android:layout_width="0dp"
            android:layout_height="match_parent"
            app:layout_constraintBottom_toBottomOf="parent"
            app:layout_constraintEnd_toStartOf="@+id/bx_menu_button"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintTop_toTopOf="parent" />

        <ImageButton
            android:id="@+id/bx_menu_button"
            android:layout_width="46dp"
            android:layout_height="42dp"
            android:layout_marginEnd="8dp"
            android:background="?android:attr/selectableItemBackgroundBorderless"
            android:contentDescription="Abrir menú"
            android:padding="9dp"
            android:scaleType="fitCenter"
            android:src="@drawable/bx_menu_icon"
            app:layout_constraintBottom_toBottomOf="parent"
            app:layout_constraintEnd_toStartOf="@+id/manager_profile_button"
            app:layout_constraintTop_toTopOf="parent" />

        <ImageButton
            android:id="@+id/manager_profile_button"
            android:layout_width="46dp"
            android:layout_height="42dp"
            android:background="?android:attr/selectableItemBackgroundBorderless"
            android:contentDescription="Gestor de versiones"
            android:padding="8dp"
            android:scaleType="fitCenter"
            android:src="@drawable/ic_setting"
            app:layout_constraintBottom_toBottomOf="parent"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintTop_toTopOf="parent" />

    </androidx.constraintlayout.widget.ConstraintLayout>

    <androidx.constraintlayout.widget.ConstraintLayout
        android:id="@+id/launcher_menu"
        android:layout_width="0dp"
        android:layout_height="0dp"
        android:layout_marginStart="12dp"
        android:layout_marginTop="10dp"
        android:layout_marginEnd="12dp"
        android:background="@drawable/background_item"
        android:elevation="12dp"
        android:padding="8dp"
        android:visibility="gone"
        android:layout_marginBottom="12dp"
        app:layout_constraintBottom_toBottomOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toBottomOf="@id/bx_top_bar"
        app:layout_constraintWidth_percent="0.48">

        <ScrollView
            android:layout_width="match_parent"
            android:layout_height="match_parent"
            app:layout_constraintTop_toTopOf="parent">
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical"
            app:layout_constraintTop_toTopOf="parent">

            <com.movtery.zalithlauncher.ui.layout.AnimRelativeLayout
                android:id="@+id/about_button"
                android:layout_width="match_parent"
                android:layout_height="48dp"
                android:layout_marginBottom="6dp"
                android:background="@drawable/background_item"
                android:gravity="center_vertical"
                android:paddingHorizontal="12dp"
                app:ripple_for_relative="true">
                <ImageView
                    android:id="@+id/about_icon"
                    android:layout_width="24dp"
                    android:layout_height="24dp"
                    android:layout_alignParentStart="true"
                    android:layout_centerVertical="true"
                    android:src="@drawable/ic_about" />
                <TextView
                    android:id="@+id/about_text"
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:layout_marginStart="42dp"
                    android:layout_centerVertical="true"
                    android:textColor="@color/primary_text"
                    android:textSize="14sp" />
            </com.movtery.zalithlauncher.ui.layout.AnimRelativeLayout>

            <com.movtery.zalithlauncher.ui.layout.AnimRelativeLayout
                android:id="@+id/custom_control_button"
                android:layout_width="match_parent"
                android:layout_height="48dp"
                android:layout_marginBottom="6dp"
                android:background="@drawable/background_item"
                android:gravity="center_vertical"
                android:paddingHorizontal="12dp"
                app:ripple_for_relative="true">
                <ImageView
                    android:id="@+id/custom_control_icon"
                    android:layout_width="24dp"
                    android:layout_height="24dp"
                    android:layout_alignParentStart="true"
                    android:layout_centerVertical="true"
                    android:src="@drawable/ic_menu_custom_controls" />
                <TextView
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:layout_marginStart="42dp"
                    android:layout_centerVertical="true"
                    android:text="@string/custom_control_title"
                    android:textColor="@color/primary_text"
                    android:textSize="14sp" />
            </com.movtery.zalithlauncher.ui.layout.AnimRelativeLayout>

            <com.movtery.zalithlauncher.ui.layout.AnimRelativeLayout
                android:id="@+id/open_main_dir_button"
                android:layout_width="match_parent"
                android:layout_height="48dp"
                android:layout_marginBottom="6dp"
                android:background="@drawable/background_item"
                android:gravity="center_vertical"
                android:paddingHorizontal="12dp"
                app:ripple_for_relative="true">
                <ImageView
                    android:id="@+id/open_main_dir_icon"
                    android:layout_width="24dp"
                    android:layout_height="24dp"
                    android:layout_alignParentStart="true"
                    android:layout_centerVertical="true"
                    android:src="@drawable/ic_folder" />
                <TextView
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:layout_marginStart="42dp"
                    android:layout_centerVertical="true"
                    android:text="@string/main_open_main_dir"
                    android:textColor="@color/primary_text"
                    android:textSize="14sp" />
            </com.movtery.zalithlauncher.ui.layout.AnimRelativeLayout>

            <com.movtery.zalithlauncher.ui.layout.AnimRelativeLayout
                android:id="@+id/install_jar_button"
                android:layout_width="match_parent"
                android:layout_height="48dp"
                android:layout_marginBottom="6dp"
                android:background="@drawable/background_item"
                android:gravity="center_vertical"
                android:paddingHorizontal="12dp"
                app:ripple_for_relative="true">
                <ImageView
                    android:id="@+id/install_jar_icon"
                    android:layout_width="24dp"
                    android:layout_height="24dp"
                    android:layout_alignParentStart="true"
                    android:layout_centerVertical="true"
                    android:src="@drawable/ic_java" />
                <TextView
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:layout_marginStart="42dp"
                    android:layout_centerVertical="true"
                    android:text="@string/main_install_jar_file"
                    android:textColor="@color/primary_text"
                    android:textSize="14sp" />
            </com.movtery.zalithlauncher.ui.layout.AnimRelativeLayout>

            <com.movtery.zalithlauncher.ui.layout.AnimRelativeLayout
                android:id="@+id/share_logs_button"
                android:layout_width="match_parent"
                android:layout_height="48dp"
                android:background="@drawable/background_item"
                android:gravity="center_vertical"
                android:paddingHorizontal="12dp"
                app:ripple_for_relative="true">
                <ImageView
                    android:id="@+id/share_logs_icon"
                    android:layout_width="24dp"
                    android:layout_height="24dp"
                    android:layout_alignParentStart="true"
                    android:layout_centerVertical="true"
                    android:src="@drawable/ic_share" />
                <TextView
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:layout_marginStart="42dp"
                    android:layout_centerVertical="true"
                    android:text="@string/main_share_logs"
                    android:textColor="@color/primary_text"
                    android:textSize="14sp" />
            </com.movtery.zalithlauncher.ui.layout.AnimRelativeLayout>
        </LinearLayout>
        </ScrollView>
    </androidx.constraintlayout.widget.ConstraintLayout>

    <androidx.constraintlayout.widget.ConstraintLayout
        android:id="@+id/play_layout"
        android:layout_width="0dp"
        android:layout_height="0dp"
        android:layout_marginStart="12dp"
        android:layout_marginEnd="12dp"
        android:layout_marginBottom="12dp"
        app:layout_constraintBottom_toBottomOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toBottomOf="@id/bx_top_bar">

        <androidx.constraintlayout.widget.ConstraintLayout
            android:id="@+id/play_buttons_layout"
            android:layout_width="match_parent"
            android:layout_height="match_parent">

            <com.movtery.zalithlauncher.ui.layout.AnimRelativeLayout
                android:id="@+id/version"
                android:layout_width="0dp"
                android:layout_height="76dp"
                android:layout_marginStart="4dp"
                android:layout_marginBottom="2dp"
                app:layout_constraintWidth_percent="0.36"
                android:background="@drawable/background_item"
                android:padding="8dp"
                app:layout_constraintBottom_toBottomOf="parent"
                app:layout_constraintEnd_toStartOf="@+id/play_button"
                app:layout_constraintHorizontal_bias="0"
                app:layout_constraintStart_toStartOf="parent">

                <ImageView
                    android:id="@+id/version_icon"
                    android:layout_width="42dp"
                    android:layout_height="42dp"
                    android:layout_marginStart="4dp"
                    android:layout_centerVertical="true"
                    android:scaleType="centerInside"
                    android:src="@drawable/ic_minecraft" />

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:layout_marginStart="56dp"
                    android:layout_marginEnd="4dp"
                    android:layout_centerVertical="true"
                    android:orientation="vertical">
                    <TextView
                        android:id="@+id/version_name"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:ellipsize="end"
                        android:singleLine="true"
                        android:textColor="@color/primary_text"
                        android:textSize="16sp"
                        android:textStyle="bold" />
                    <TextView
                        android:id="@+id/version_info"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:ellipsize="end"
                        android:singleLine="true"
                        android:textColor="@color/primary_text"
                        android:textSize="12sp" />
                </LinearLayout>
            </com.movtery.zalithlauncher.ui.layout.AnimRelativeLayout>

            <com.movtery.zalithlauncher.ui.view.AnimButton
                android:id="@+id/play_button"
                android:layout_width="0dp"
                android:layout_height="60dp"
                android:layout_marginStart="10dp"
                android:layout_marginEnd="4dp"
                android:layout_marginBottom="10dp"
                app:layout_constraintWidth_percent="0.20"
                android:background="@drawable/background_item"
                android:text="@string/main_launch"
                android:textAllCaps="false"
                android:textColor="@color/primary_text"
                android:textSize="20sp"
                android:textStyle="bold"
                app:layout_constraintBottom_toBottomOf="parent"
                app:layout_constraintEnd_toEndOf="parent"
                app:layout_constraintHorizontal_bias="1"
                app:layout_constraintStart_toEndOf="@id/version" />

        </androidx.constraintlayout.widget.ConstraintLayout>
    </androidx.constraintlayout.widget.ConstraintLayout>
</androidx.constraintlayout.widget.ConstraintLayout>
""", encoding="utf-8")

bx_home = res / "drawable/bx_home_icon.xml"
bx_home.write_text("""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp"
    android:viewportWidth="24" android:viewportHeight="24">
    <path android:fillColor="#FFFFFFFF" android:pathData="M12,3L2,12h3v9h6v-6h2v6h6v-9h3L12,3zM17,19h-2v-6H9v6H7v-8.8l5,-4.5 5,4.5z" />
</vector>
""", encoding="utf-8")

menu_icon = res / "drawable/bx_menu_icon.xml"
menu_icon.write_text("""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp"
    android:viewportWidth="24" android:viewportHeight="24">
    <path android:fillColor="#FFFFFFFF" android:pathData="M3,6h18v2H3zM3,11h18v2H3zM3,16h18v2H3z" />
</vector>
""", encoding="utf-8")

account_layout = res / "layout/view_account.xml"
account_layout.write_text("""<?xml version="1.0" encoding="utf-8"?>
<com.movtery.zalithlauncher.ui.layout.AnimConstraintLayout xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    xmlns:tools="http://schemas.android.com/tools"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="?android:attr/selectableItemBackgroundBorderless"
    android:paddingVertical="4dp">

    <ImageView
        android:id="@+id/user_icon"
        android:layout_width="42dp"
        android:layout_height="42dp"
        android:scaleType="fitCenter"
        android:src="@drawable/ic_help"
        app:layout_constraintBottom_toBottomOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toTopOf="parent"
        tools:ignore="ContentDescription" />

    <TextView
        android:id="@+id/user_name"
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:layout_marginStart="10dp"
        android:ellipsize="end"
        android:maxLines="1"
        android:textSize="15sp"
        android:textStyle="bold"
        app:layout_constraintBottom_toTopOf="@id/account_type"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toEndOf="@id/user_icon"
        app:layout_constraintTop_toTopOf="parent"
        app:layout_constraintVertical_chainStyle="packed"
        tools:text="Minecraft account" />

    <TextView
        android:id="@+id/account_type"
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:layout_marginStart="10dp"
        android:ellipsize="end"
        android:maxLines="1"
        android:textSize="12sp"
        app:layout_constraintBottom_toBottomOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toEndOf="@id/user_icon"
        app:layout_constraintTop_toBottomOf="@id/user_name"
        tools:text="Microsoft account" />
</com.movtery.zalithlauncher.ui.layout.AnimConstraintLayout>
""", encoding="utf-8")

# Menu drawer is a real toggle, while the version manager remains reachable
# through the existing gear action.
main_menu = java / "net/kdt/pojavlaunch/fragments/MainMenuFragment.java"
replace_once(main_menu,
    "        binding.aboutText.setText(InfoCenter.replaceName(requireActivity(), R.string.about_tab));",
    """        binding.aboutText.setText(InfoCenter.replaceName(requireActivity(), R.string.about_tab));
        binding.bxMenuButton.setOnClickListener(v -> {
            binding.launcherMenu.setVisibility(
                    binding.launcherMenu.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
        });""")

print("Liquid Glass source overlay generated.")
