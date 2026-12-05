package com.rxis.sensi

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

object Sh {
    fun ready(): Boolean = try { Shizuku.pingBinder() } catch (e: Throwable) { false }

    fun granted(): Boolean = try {
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (e: Throwable) { false }

    fun ask() {
        try { Shizuku.requestPermission(1) } catch (e: Throwable) { }
    }

    fun run(cmd: String): String {
        val m = Shizuku::class.java.getDeclaredMethod(
            "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java
        )
        m.isAccessible = true
        val p = m.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process
        val stdout = p.inputStream.bufferedReader().readText()
        val stderr = p.errorStream.bufferedReader().readText()
        val code = p.waitFor()
        val out = (stdout + stderr).trim()
        if (code != 0) throw IllegalStateException(
            if (out.isNotBlank()) out.take(180) else "Comando recusado (código $code)"
        )
        return out
    }
}
