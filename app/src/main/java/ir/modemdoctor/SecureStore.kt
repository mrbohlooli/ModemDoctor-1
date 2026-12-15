
package ir.modemdoctor

import android.content.Context
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

object SecureStore {

    private const val FILE_NAME = "modem_secure_storage"
    private const val USER_KEY = "router_username"
    private const val PASS_KEY = "router_password"

    private fun preferences(context: Context) =
        EncryptedSharedPreferences.create(
            context,
            FILE_NAME,
            MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build(),
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

    fun save(
        context: Context,
        username: String,
        password: String
    ) {
        preferences(context).edit()
            .putString(USER_KEY, username)
            .putString(PASS_KEY, password)
            .apply()
    }

    fun username(context: Context): String =
        preferences(context).getString(USER_KEY, "") ?: ""

    fun password(context: Context): String =
        preferences(context).getString(PASS_KEY, "") ?: ""

    fun clear(context: Context) {
        preferences(context).edit()
            .remove(USER_KEY)
            .remove(PASS_KEY)
            .apply()
    }
}
