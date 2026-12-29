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
        if (!AllSettings.bxLiquidGlassEnabled.getValue()) {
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
            BxLiquidGlass.applyToTree(requireActivity().window.decorView)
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
    'android:id="@+id/settings_layout"\n        android:layout_width="match_parent"\n        android:layout_height="64dp"\n        android:layout_margin="8dp"\n        app:layout_constraintEnd_toEndOf="parent"\n        app:layout_constraintStart_toStartOf="parent"\n        app:layout_constraintTop_toTopOf="parent">')
replace_once(settings_layout,
    'android:layout_width="wrap_content"\n            android:layout_height="match_parent"\n            android:background="@color/menu_overlay"',
    'android:layout_width="match_parent"\n            android:layout_height="match_parent"\n            android:background="@drawable/background_card"')
replace_once(settings_layout,
    'app:tab_orientation="VERTICAL"',
    'app:tab_orientation="HORIZONTAL"')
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

print("Liquid Glass source overlay generated.")
