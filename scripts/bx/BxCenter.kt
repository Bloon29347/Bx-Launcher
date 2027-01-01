package com.movtery.zalithlauncher.ui.bx

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.movtery.zalithlauncher.R

/** Bx options, added to the settings page where each one belongs. */
object BxCenter {
    @JvmStatic
    fun attach(activity: Activity, root: View, section: String) {
        val content = (root as? ScrollView)?.getChildAt(0) as? ViewGroup ?: return
        val pad = (14 * activity.resources.displayMetrics.density).toInt()
        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.background_card)
            setPadding(pad, pad, pad, pad)
        }
        fun dp(value: Int) = (value * activity.resources.displayMetrics.density).toInt()
        fun round(color: Int) = android.graphics.drawable.GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(12).toFloat()
        }
        fun icon(title: String) = listOf(
            "Turbo" to "⚡", "renderizador" to "🎨", "FPS" to "🚀", "AutoDetect" to "🔍", "QuickSwitch" to "🔁",
            "SafeLaunch" to "🛡", "Resolución" to "🖥", "Vulkan" to "🌋", "Adreno" to "🔧", "Tema" to "🖼",
            "Color" to "🎨", "Fondo" to "🌄", "Vídeo" to "🎬", "Título" to "✏", "Grab" to "🎥"
        ).firstOrNull { title.contains(it.first, true) }?.second ?: "✦"
        fun row(title: String, summary: String, action: () -> Unit) {
            val accent = runCatching { android.graphics.Color.parseColor(BxPrefs.get("accent")) }
                .getOrDefault(android.graphics.Color.rgb(176, 140, 255))
            val line = LinearLayout(activity).apply {
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(8), dp(12), dp(8))
                setBackgroundResource(R.drawable.background_item)
                setOnClickListener { action() }
            }
            fun label(value: String, size: Float, color: Int) = TextView(activity).apply {
                text = value
                textSize = size
                setTextColor(color)
            }
            line.addView(label(icon(title), 16f, android.graphics.Color.WHITE).apply {
                gravity = android.view.Gravity.CENTER
                background = round(accent and 0x00FFFFFF or (0x66 shl 24))
            }, LinearLayout.LayoutParams(dp(34), dp(34)))
            line.addView(LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), 0, dp(8), 0)
                addView(label(title, 13f, activity.getColor(R.color.black_or_white))
                    .apply { typeface = android.graphics.Typeface.DEFAULT_BOLD })
                addView(label(summary, 11f, activity.getColor(R.color.black_or_white)).apply { alpha = 0.72f })
            }, LinearLayout.LayoutParams(0, -2, 1f))
            line.addView(label("›", 22f, accent))
            card.addView(line, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(4) })
        }
        when (section) {
            "video" -> {
                row("Resolución personalizada", "Elige la altura en píxeles (ej. 720). El ancho sigue tu pantalla.") { height(activity) }
                row("Vulkan: modo de presentación", "Solo controladores Mesa (Zink/Turnip)") {
                    choose(activity, "Presentación", "presentMode", listOf("Automático" to "", "Mailbox" to "mailbox", "Inmediato" to "immediate", "FIFO (VSync)" to "fifo"))
                }
                row("Adreno: modo de Turnip", "Para corregir fallos gráficos o comparar rendimiento") {
                    choose(activity, "Turnip", "tuDebug", listOf("Automático" to "", "sysmem" to "sysmem", "gmem" to "gmem"))
                }
            }
            "game" -> {
                row("Bx Turbo (FPS y estabilidad)", "Ajusta memoria, Java y gráficos e instala mods de rendimiento. Necesita internet.") {
                    toast(activity, "Aplicando Bx Turbo…")
                    BxBoost.run(activity, false) { info(activity, "Bx Turbo", it) }
                }
                row("Bx Turbo Extremo (chunks)", "Resolución 50 %, 4 chunks y mods de carga de chunks. Haz copia de tus mundos antes.") {
                    toast(activity, "Aplicando Turbo Extremo…")
                    BxBoost.run(activity, true) { info(activity, "Turbo Extremo", it) }
                }
                row("Más renderizadores", "Descargar el plugin MobileGlues. Los plugins instalados aparecen en Renderer.") {
                    activity.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/MobileGL-Dev/MobileGlues-release/releases")))
                }
                row("Modo máximo FPS", "Baja resolución y gráficos para ganar fluidez. Guarda tu configuración anterior.") {
                    info(activity, "Máximo FPS", BxTools.maxFps())
                }
                row("Bx AutoDetect", "Revisa tu teléfono y recomienda ajustes") { autoDetect(activity) }
                row("Bx QuickSwitch", "Guarda y cambia perfiles de rendimiento") { quickSwitch(activity) }
                row("Bx SafeLaunch", "Explica los errores del último inicio") { info(activity, "SafeLaunch", BxTools.diagnose()) }
                row("Bx Compatibility", "Comprueba la versión seleccionada") { info(activity, "Compatibilidad", BxTools.compatibility()) }
            }
            "theme" -> {
                row("Temas del launcher", "Fondo y colores con vista previa") {
                    activity.startActivity(Intent(activity, BxThemePickerActivity::class.java))
                }
                row("Título del inicio: texto", "Escribe tu propio nombre") { titleText(activity) }
                row("Título del inicio: estilo", "Degradado de color") {
                    choose(activity, "Estilo", "titleStyle", BxTheme.titleStyles.map { it.first to it.second })
                }
                row("Título del inicio: tamaño", "Grande, mediano, pequeño u oculto") {
                    choose(activity, "Tamaño", "titleSize", listOf("Mediano" to "", "Pequeño" to "22", "Grande" to "40", "Oculto" to "0"))
                }
                row("Bx Theme Studio: esquemas", "Combinaciones de color, transparencia y esquinas") { schemes(activity) }
                row("Bx Theme Studio: esquinas", "Forma de los paneles del inicio") {
                    choose(activity, "Esquinas", "corner", listOf("Original" to "", "Rectas" to "4", "Suaves" to "14", "Redondas" to "28", "Píldora" to "48"))
                }
                row("Bx Theme Studio: color", "Color de paneles, título y botón Jugar") {
                    choose(activity, "Color", "accent", BxTheme.colors)
                }
                row("Bx Theme Studio: transparencia", "Opacidad de los paneles del inicio") {
                    choose(activity, "Opacidad", "opacity", listOf("Original" to "", "20 %" to "20", "40 %" to "40", "60 %" to "60", "80 %" to "80", "95 %" to "95"))
                }
                row("Vídeo de fondo", "Mínimo 15 segundos, sin sonido") { videoMenu(activity) }
            }
            "launcher" -> {
                row("Mi red social", "Muestra tu cuenta en el inicio") { social(activity) }
                row("Grabadora", "Calidad, FPS, forma, bitrate y micrófono") { recorder(activity) }
                row("Bx Resource Manager", "Caché y registros") {
                    AlertDialog.Builder(activity).setTitle("Recursos").setMessage(BxTools.usage())
                        .setPositiveButton("Limpiar") { _, _ -> BxTools.clean(); toast(activity, "Limpieza terminada") }
                        .setNegativeButton("Cerrar", null).show()
                }
            }
        }
        // Each tab shows only its own group of the original settings.
        val hidden = when (section) {
            "theme" -> listOf(R.id.download_category, R.id.launcher_category)
            "launcher" -> listOf(R.id.personalization_category)
            "hud" -> listOf(R.id.version_category, R.id.language_category, R.id.java_category)
            "game" -> listOf(R.id.game_menu_category)
            else -> emptyList()
        }
        hidden.forEach { root.findViewById<View>(it)?.visibility = View.GONE }
        if (card.childCount > 0) {
            content.addView(card, 0, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = pad / 2 })
        }
    }

    private fun toast(activity: Activity, text: String) = Toast.makeText(activity, text, Toast.LENGTH_SHORT).show()

    private fun info(activity: Activity, title: String, text: String) {
        AlertDialog.Builder(activity).setTitle(title).setMessage(text).setPositiveButton("Cerrar", null).show()
    }

    private fun choose(activity: Activity, title: String, key: String, options: List<Pair<String, String>>) {
        val current = options.indexOfFirst { it.second == BxPrefs.get(key) }
        AlertDialog.Builder(activity).setTitle(title)
            .setSingleChoiceItems(options.map { it.first }.toTypedArray(), current) { dialog, which ->
                BxPrefs.set(key, options[which].second)
                dialog.dismiss()
            }.show()
    }

    private fun titleText(activity: Activity) {
        val field = input(activity, "Bx Launcher", BxPrefs.get("titleText"))
        AlertDialog.Builder(activity).setTitle("Título del inicio").setView(field)
            .setPositiveButton("Guardar") { _, _ -> BxPrefs.set("titleText", field.text.toString().trim().take(24)) }
            .setNegativeButton("Cancelar", null).show()
    }

    private fun schemes(activity: Activity) {
        AlertDialog.Builder(activity).setTitle("Esquemas")
            .setItems(BxTheme.schemes.map { it.first }.toTypedArray()) { _, which ->
                val (accent, opacity, corner) = BxTheme.schemes[which].second
                BxPrefs.set("accent", accent)
                BxPrefs.set("opacity", opacity)
                BxPrefs.set("corner", corner)
                toast(activity, "Esquema aplicado. Se ve al volver al inicio.")
            }.show()
    }

    private fun input(activity: Activity, hint: String, value: String) = EditText(activity).apply {
        this.hint = hint
        setText(value)
        setSingleLine()
    }

    private fun height(activity: Activity) {
        val field = input(activity, "Altura, 240 a 2160. Vacío: usar porcentaje", BxPrefs.get("height"))
        field.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        AlertDialog.Builder(activity).setTitle("Resolución personalizada").setView(field)
            .setPositiveButton("Guardar") { _, _ ->
                val value = field.text.toString()
                if (value.isEmpty() || (value.toIntOrNull() ?: 0) in 240..2160) BxPrefs.set("height", value)
                else toast(activity, "Usa un número entre 240 y 2160")
            }.setNegativeButton("Cancelar", null).show()
    }

    private fun autoDetect(activity: Activity) {
        val report = BxTools.detect(activity)
        AlertDialog.Builder(activity).setTitle("AutoDetect").setMessage(report.text)
            .setPositiveButton("Aplicar") { _, _ -> BxTools.applyReport(report); toast(activity, "Ajustes aplicados") }
            .setNegativeButton("Cerrar", null).show()
    }

    private fun quickSwitch(activity: Activity) {
        val names = BxTools.profileNames()
        AlertDialog.Builder(activity).setTitle("QuickSwitch")
            .setItems((names + "+ Guardar ajustes actuales").toTypedArray()) { _, which ->
                if (which == names.size) {
                    val field = input(activity, "Nombre del perfil", "")
                    AlertDialog.Builder(activity).setTitle("Nuevo perfil").setView(field)
                        .setPositiveButton("Guardar") { _, _ ->
                            val name = field.text.toString().trim()
                            if (name.isNotEmpty()) BxTools.saveProfile(name)
                        }.show()
                } else {
                    val name = names[which]
                    AlertDialog.Builder(activity).setTitle(name)
                        .setPositiveButton("Aplicar") { _, _ -> BxTools.applyProfile(name); toast(activity, "Perfil aplicado") }
                        .setNeutralButton("Borrar") { _, _ -> BxTools.deleteProfile(name) }
                        .setNegativeButton("Cancelar", null).show()
                }
            }.show()
    }

    private fun videoMenu(activity: Activity) {
        AlertDialog.Builder(activity).setTitle("Vídeo de fondo")
            .setPositiveButton("Elegir vídeo") { _, _ -> activity.startActivity(Intent(activity, BxVideoPickActivity::class.java)) }
            .setNeutralButton("Quitar") { _, _ ->
                BxVideoBackground.file(activity).delete()
                toast(activity, "Vídeo quitado. Se verá al volver a abrir el launcher.")
            }.setNegativeButton("Cancelar", null).show()
    }

    private fun social(activity: Activity) {
        val name = input(activity, "Texto, ej. YouTube: MiCanal", BxPrefs.get("socialName"))
        val url = input(activity, "Enlace https://", BxPrefs.get("socialUrl"))
        val box = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; addView(name); addView(url) }
        AlertDialog.Builder(activity).setTitle("Mi red social").setView(box)
            .setPositiveButton("Guardar") { _, _ ->
                BxPrefs.set("socialName", name.text.toString().trim())
                BxPrefs.set("socialUrl", url.text.toString().trim())
            }.setNegativeButton("Cancelar", null).show()
    }

    /** Recorder panel: one row per option, showing its current value. */
    @JvmStatic
    fun recorder(activity: Activity) {
        val pad = (12 * activity.resources.displayMetrics.density).toInt()
        val list = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; setPadding(pad, pad, pad, pad) }
        var dialog: AlertDialog? = null
        fun option(title: String, key: String, options: List<Pair<String, String>>) {
            val row = TextView(activity)
            fun show() { row.text = title + "\n" + (options.firstOrNull { it.second == BxPrefs.get(key) } ?: options[0]).first }
            show()
            row.textSize = 14f
            row.setTextColor(activity.getColor(R.color.black_or_white))
            row.setPadding(pad, pad, pad, pad)
            row.setBackgroundResource(R.drawable.background_item)
            row.setOnClickListener {
                AlertDialog.Builder(activity).setTitle(title)
                    .setItems(options.map { it.first }.toTypedArray()) { _, which ->
                        BxPrefs.set(key, options[which].second)
                        show()
                    }.show()
            }
            list.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = pad / 2 })
        }
        option("Calidad del vídeo", "recRes", listOf("720p (predeterminado)" to "", "480p" to "480", "1080p" to "1080", "1440p" to "1440"))
        option("FPS del vídeo", "recFps", listOf("30 FPS (predeterminado)" to "", "24 FPS" to "24", "60 FPS" to "60"))
        option("Forma del vídeo", "recShape", listOf("Adaptable (igual que lo que ves)" to "", "16:9" to "16:9"))
        option("Bitrate", "recBitrate", listOf("8 Mbps (predeterminado)" to "", "4 Mbps" to "4", "12 Mbps" to "12", "20 Mbps" to "20"))
        option("Micrófono", "recMic", listOf("Apagado" to "", "Encendido" to "1"))
        dialog = AlertDialog.Builder(activity).setTitle("Grabadora")
            .setView(ScrollView(activity).apply { addView(list) })
            .setPositiveButton("Grabar") { _, _ -> activity.startActivity(Intent(activity, BxRecordActivity::class.java)) }
            .setNeutralButton("Detener") { _, _ ->
                activity.startService(Intent(activity, BxRecordService::class.java).setAction(BxRecordService.STOP))
            }.setNegativeButton("Cerrar", null).create()
        dialog.show()
    }
}
