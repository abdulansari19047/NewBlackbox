package top.niunaijun.blackboxa.util

import top.niunaijun.blackboxa.app.AppManager

/**
 * Per-clone App Lock storage. The PIN is stored as a SHA-256 hex hash in the
 * host app's private SharedPreferences (same store as the per-clone custom
 * names), keyed per (virtual user, package). No PIN is ever stored in plain
 * text. A clone with no stored hash is unlocked.
 */
object AppLockUtil {

    private val HEX_CHARS = "0123456789abcdef".toCharArray()

    fun lockKey(userId: Int, packageName: String): String = "AppLock${userId}_$packageName"

    fun isLocked(userId: Int, packageName: String): Boolean {
        return try {
            !AppManager.mRemarkSharedPreferences.getString(lockKey(userId, packageName), null).isNullOrEmpty()
        } catch (e: Exception) {
            false
        }
    }

    fun checkPin(userId: Int, packageName: String, pin: String): Boolean {
        return try {
            val saved = AppManager.mRemarkSharedPreferences.getString(lockKey(userId, packageName), null)
            saved != null && saved == pinHash(pin)
        } catch (e: Exception) {
            false
        }
    }

    fun setPin(userId: Int, packageName: String, pin: String) {
        AppManager.mRemarkSharedPreferences.edit().putString(lockKey(userId, packageName), pinHash(pin)).apply()
    }

    fun removeLock(userId: Int, packageName: String) {
        AppManager.mRemarkSharedPreferences.edit().remove(lockKey(userId, packageName)).apply()
    }

    fun isValidPin(pin: String): Boolean = pin.length in 4..8 && pin.all { it.isDigit() }

    fun pinHash(pin: String): String {
        return try {
            val digest = java.security.MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8))
            val sb = StringBuilder(digest.size * 2)
            for (b in digest) {
                sb.append(HEX_CHARS[(b.toInt() shr 4) and 0x0F])
                sb.append(HEX_CHARS[b.toInt() and 0x0F])
            }
            sb.toString()
        } catch (e: Exception) {
            pin
        }
    }
}
