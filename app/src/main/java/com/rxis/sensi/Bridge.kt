package com.rxis.sensi

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.Display
import android.webkit.JavascriptInterface
import org.json.JSONObject

class Bridge(private val c: Context) {

    private fun maxHz(): Float {
        val dm = c.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        return dm.getDisplay(Display.DEFAULT_DISPLAY).supportedModes.maxOf { it.refreshRate }
    }

    @JavascriptInterface
    fun info(): String {
        val mi = ActivityManager.MemoryInfo()
        (c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
        val gb = Math.round(mi.totalMem / 1073741824.0)
        return JSONObject()
            .put("name", Build.MANUFACTURER.replaceFirstChar { it.uppercase() } + " " + Build.MODEL)
            .put("android", "Android " + Build.VERSION.RELEASE)
            .put("ram", "$gb GB RAM")
            .put("hz", maxHz().toInt().toString() + " Hz")
            .toString()
    }

    @JavascriptInterface
    fun screen(): String {
        val m = android.util.DisplayMetrics()
        (c.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay.getRealMetrics(m)
        val mi = ActivityManager.MemoryInfo()
        (c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
        return JSONObject()
            .put("name", Build.MANUFACTURER.replaceFirstChar { it.uppercase() } + " " + Build.MODEL)
            .put("w", minOf(m.widthPixels, m.heightPixels))
            .put("h", maxOf(m.widthPixels, m.heightPixels))
            .put("dpi", m.densityDpi)
            .put("hz", maxHz().toInt())
            .put("ram", Math.round(mi.totalMem / 1073741824.0).toInt())
            .toString()
    }

    @JavascriptInterface
    fun perm(): Boolean = c.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == 0

    @JavascriptInterface
    fun openWrite() {
        c.startActivity(
            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + c.packageName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    private val license = License(c)

    @JavascriptInterface
    fun licStatus(): String = license.status().toString()

    @JavascriptInterface
    fun redeem(k: String): String = license.redeem(k)

    @JavascriptInterface
    fun apply(key: String, on: Boolean, lvl: Int): String = if (!license.active()) "Ative uma chave primeiro" else try {
        doIt(key, on, lvl); "ok"
    } catch (e: SecurityException) {
        "Acesso elevado não autorizado. Toque em Parear e tente novamente."
    } catch (e: Throwable) {
        e.message ?: "Erro ao aplicar"
    }

    private fun needSh() {
        if (!Sh.ready()) throw Exception("Conexão não iniciada. Toque em Parear.")
        if (!Sh.granted()) { Sh.ask(); throw Exception("Autorize o acesso solicitado e tente novamente.") }
    }

    private fun sh(cmd: String): String {
        needSh()
        val o = Sh.run(cmd)
        if (o.contains("Exception") || o.contains("Error")) throw Exception(o.trim().take(120))
        return o
    }

    private fun bg(cmd: String) {
        // Wait for the shell result so the UI never reports a false success.
        sh(cmd)
    }

    @JavascriptInterface
    fun shizuku(): String = if (!Sh.ready()) "off" else if (!Sh.granted()) "ask" else "ok"

    private fun put(t: String, k: String, v: String) {
        val table = when (t) {
            "g" -> "global"
            "s" -> "secure"
            else -> "system"
        }
        // Writes run as the explicitly paired shell identity, not as the app UID.
        sh("settings put $table '$k' '$v'")
        val actual = sh("settings get $table '$k'").trim()
        if (actual != v) throw Exception("O Android não confirmou o ajuste: $k")
    }

    @JavascriptInterface
    fun pair(): String {
        if (!Sh.ready()) {
            val launch = c.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
            if (launch != null) c.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return "Inicie o serviço de depuração no gerenciador e toque em Parear novamente."
        }
        if (Sh.granted()) return "ok"
        Sh.ask()
        return "Solicitação enviada. Autorize o Rxis Sensi e toque em Parear novamente."
    }

    private fun doIt(k: String, on: Boolean, lvl: Int) {
        fun b(x: Boolean, a: String, d: String) = if (x) a else d
        when (k) {
            "anim0" -> for (n in listOf("window_animation_scale", "transition_animation_scale", "animator_duration_scale")) put("g", n, b(on, "0.0", "1.0"))
            "anim05" -> for (n in listOf("window_animation_scale", "transition_animation_scale", "animator_duration_scale")) put("g", n, b(on, "0.5", "1.0"))
            "lp" -> put("s", "long_press_timeout", b(on, "250", "400"))
            "mp" -> put("s", "multi_press_timeout", b(on, "250", "300"))
            "rot" -> put("y", "accelerometer_rotation", b(on, "0", "1"))
            "haptic" -> put("y", "haptic_feedback_enabled", b(on, "0", "1"))
            "sounds" -> for (n in listOf("sound_effects_enabled", "lockscreen_sounds_enabled", "dtmf_tone")) put("y", n, b(on, "0", "1"))
            "hz" -> {
                val hz = maxHz()
                put("y", "min_refresh_rate", if (on) hz.toString() else "0.0")
                put("y", "peak_refresh_rate", hz.toString())
            }
            "ptr" -> put("y", "pointer_speed", if (on)
