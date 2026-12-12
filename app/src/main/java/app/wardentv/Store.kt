package app.wardentv

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Local persistent state: PIN (salted PBKDF2 hash), locked apps, timed grants. */
object Store {
    private fun prefs(c: Context) = c.getSharedPreferences("warden", Context.MODE_PRIVATE)

    // ---- PIN ----
    fun hasPin(c: Context) = prefs(c).contains("pin_hash")

    private fun hash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 20000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
    }

    fun setPin(c: Context, pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs(c).edit()
            .putString("pin_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("pin_hash", Base64.encodeToString(hash(pin, salt), Base64.NO_WRAP))
            .putInt("fails", 0)
            .putLong("lock_until", 0L)
            .apply()
    }

    fun checkPin(c: Context, pin: String): Boolean {
        val p = prefs(c)
        val saltStr = p.getString("pin_salt", null) ?: return false
        val hashStr = p.getString("pin_hash", null) ?: return false
        val salt = Base64.decode(saltStr, Base64.NO_WRAP)
        val expected = Base64.decode(hashStr, Base64.NO_WRAP)
        val ok = MessageDigest.isEqual(expected, hash(pin, salt))
        if (ok) p.edit().putInt("fails", 0).apply()
        return ok
    }

    fun registerFail(c: Context) {
        val p = prefs(c)
        val fails = p.getInt("fails", 0) + 1
        if (fails >= 5) {
            p.edit().putInt("fails", 0).putLong("lock_until", System.currentTimeMillis() + 5 * 60_000L).apply()
        } else {
            p.edit().putInt("fails", fails).apply()
        }
    }

    fun lockoutRemainingMs(c: Context): Long =
        maxOf(0L, prefs(c).getLong("lock_until", 0L) - System.currentTimeMillis())

    // ---- Locked apps ----
    private fun lockedSet(c: Context): Set<String> =
        prefs(c).getStringSet("locked", emptySet())!!.toSet()

    fun isLocked(c: Context, pkg: String) = lockedSet(c).contains(pkg)

    fun setLocked(c: Context, pkg: String, locked: Boolean) {
        val s = lockedSet(c).toMutableSet()
        if (locked) s.add(pkg) else s.remove(pkg)
        prefs(c).edit().putStringSet("locked", s).apply()
        if (!locked) clearGrant(c, pkg)
    }

    // ---- Timed grants (wall-clock) ----
    fun grant(c: Context, pkg: String, minutes: Int) {
        prefs(c).edit().putLong("grant_$pkg", System.currentTimeMillis() + minutes * 60_000L).apply()
    }

    fun grantRemaining(c: Context, pkg: String): Long =
        maxOf(0L, prefs(c).getLong("grant_$pkg", 0L) - System.currentTimeMillis())

    fun clearGrant(c: Context, pkg: String) {
        prefs(c).edit().remove("grant_$pkg").apply()
    }
}
