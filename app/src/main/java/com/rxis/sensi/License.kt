package com.rxis.sensi

import android.content.Context
import android.provider.Settings
import android.util.Base64
import org.json.JSONObject
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

class License(private val c: Context) {
    private val sp = c.getSharedPreferences("lic", Context.MODE_PRIVATE)
    private val pub = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEgrb0lzC1x1V67yyd/b7Xk3RGlPZrvKHwsY5aGcTmISqC+W1ze7BRWTLfTpsaG5OilNU/40o58Q7rXNOXH0dSlg=="

    fun deviceId(): String {
        val id = Settings.Secure.getString(c.contentResolver, Settings.Secure.ANDROID_ID) ?: "x"
        val h = MessageDigest.getInstance("SHA-256").digest(("rxis" + id).toByteArray())
        val s = h.joinToString("") { "%02X".format(it) }.substring(0, 8)
        return s.substring(0, 4) + "-" + s.substring(4)
    }

    private fun b64(s: String) = Base64.decode(s, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)

    private fun part(a: ByteArray): ByteArray {
        var i = 0
        while (i < a.size - 1 && a[i] == 0.toByte()) i++
        var x = a.copyOfRange(i, a.size)
        if (x[0] < 0) x = byteArrayOf(0) + x
        return byteArrayOf(2, x.size.toByte()) + x
    }

    private fun der(raw: ByteArray): ByteArray {
        val body = part(raw.copyOfRange(0, 32)) + part(raw.copyOfRange(32, 64))
        return byteArrayOf(0x30, body.size.toByte()) + body
    }

    private fun verify(p: String, sig: ByteArray): Boolean = try {
        val k = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(Base64.decode(pub, Base64.DEFAULT)))
        val s = Signature.getInstance("SHA256withECDSA")
        s.initVerify(k)
        s.update(p.toByteArray())
        s.verify(der(sig))
    } catch (e: Throwable) { false }

    private fun sha(s: String) = MessageDigest.getInstance("SHA-256").digest(s.toByteArray())
        .joinToString("") { "%02x".format(it) }.substring(0, 16)

    fun redeem(key: String): String {
        val parts = key.trim().split(".")
        if (parts.size != 2) return "Chave inválida"
        val payload = try { String(b64(parts[0])) } catch (e: Throwable) { return "Chave inválida" }
        val sig = try { b64(parts[1]) } catch (e: Throwable) { return "Chave inválida" }
        if (sig.size != 64 || !verify(payload, sig)) return "Chave inválida"
        val f = payload.split("|")
        if (f.size < 4 || f.size > 5 || f[0] != "RXIS1") return "Chave inválida"
        if (f[2] != "*" && f[2] != deviceId()) return "Essa chave é de outro aparelho"
        val id = sha(payload)
        if (!sp.contains("act_$id")) sp.edit().putLong("act_$id", System.currentTimeMillis()).apply()
        sp.edit().putString("cur", payload).apply()
        return if (status().getBoolean("active")) "ok" else "Essa chave já expirou"
    }

    fun status(): JSONObject {
        val o = JSONObject().put("active", false).put("id", deviceId()).put("left", "")
        val p = sp.getString("cur", null) ?: return o
        val days = p.split("|")[1].toInt()
        o.put("ver", p.split("|").getOrNull(4) ?: "1")
        val t = System.currentTimeMillis()
        val last = sp.getLong("last", 0)
        if (t + 300000 < last) return o.put("msg", "Relógio alterado. Corrija a data e a hora.")
        sp.edit().putLong("last", maxOf(t, last)).apply()
        if (days == 0) return o.put("active", true).put("left", "Permanente")
        val rem = sp.getLong("act_" + sha(p), 0) + days * 86400000L - t
        if (rem <= 0) return o.put("msg", "Sua chave expirou.")
        val h = rem / 3600000
        return o.put("active", true).put("left", if (h >= 24) (h / 24).toString() + " dia(s)" else h.toString() + " h")
    }

    fun active(): Boolean = status().getBoolean("active")
}
