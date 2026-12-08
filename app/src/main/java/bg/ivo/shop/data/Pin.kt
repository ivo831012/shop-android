package bg.ivo.shop.data

import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** ПИН кодовете — PBKDF2-SHA256, същият формат като в уеб версията: pbkdf2$<итерации>$<сол>$<хеш>. */
object Pin {
    private const val ITER = 60000

    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
    private fun unhex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

    private fun derive(pin: String, salt: ByteArray, iter: Int): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(pin.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        mac.update(salt); mac.update(byteArrayOf(0, 0, 0, 1))
        var u = mac.doFinal()
        val t = u.copyOf()
        for (i in 1 until iter) {
            u = mac.doFinal(u)
            for (j in t.indices) t[j] = (t[j].toInt() xor u[j].toInt()).toByte()
        }
        return hex(t)
    }

    fun hash(pin: String): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return "pbkdf2\$$ITER\$${hex(salt)}\$${derive(pin, salt, ITER)}"
    }

    fun verify(pin: String, stored: String?): Boolean {
        val parts = (stored ?: "").split('$')
        if (parts.size != 4 || parts[0] != "pbkdf2" || parts[3].isEmpty()) return false
        val got = derive(pin, unhex(parts[2]), parts[1].toIntOrNull() ?: return false)
        var diff = got.length xor parts[3].length
        for (i in 0 until minOf(got.length, parts[3].length)) diff = diff or (got[i].code xor parts[3][i].code)
        return diff == 0
    }

    fun valid(pin: String) = Regex("^\\d{4,8}$").matches(pin)
}
