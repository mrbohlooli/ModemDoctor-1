package ir.modemdoctor

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

data class RouterResponse(
    val success: Boolean,
    val statusCode: Int,
    val infoHtml: String = "",
    val adslHtml: String = "",
    val wanHtml: String = "",
    val message: String = ""
)

object RouterRepository {

    private const val ROUTER_URL = "http://192.168.1.1"

    suspend fun connect(
        username: String,
        password: String
    ): RouterResponse = withContext(Dispatchers.IO) {

        if (username.isBlank() || password.isBlank()) {
            return@withContext RouterResponse(
                success = false,
                statusCode = 0,
                message = "نام کاربری و رمز عبور را وارد کنید."
            )
        }

        try {
            val credentials = Base64.encodeToString(
                "$username:$password".toByteArray(Charsets.UTF_8),
                Base64.NO_WRAP
            )

            val info = request("$ROUTER_URL/info.html", credentials)

            if (info.first == 401) {
                return@withContext RouterResponse(
                    success = false,
                    statusCode = 401,
                    message = "نام کاربری یا رمز عبور پذیرفته نشد."
                )
            }

            if (info.first !in 200..299) {
                return@withContext RouterResponse(
                    success = false,
                    statusCode = info.first,
                    message = "دریافت اطلاعات مودم ناموفق بود."
                )
            }

            if (looksLikeLoginPage(info.second)) {
                return@withContext RouterResponse(
                    success = false,
                    statusCode = info.first,
                    message = "مودم صفحه ورود را برگرداند؛ ورود تأیید نشد."
                )
            }

            val adsl = request("$ROUTER_URL/statsadsl.html", credentials)
            val wan = request("$ROUTER_URL/statsifcwan.html", credentials)

            RouterResponse(
                success = true,
                statusCode = info.first,
                infoHtml = info.second,
                adslHtml = if (adsl.first in 200..299 &&
                    !looksLikeLoginPage(adsl.second)) adsl.second else "",
                wanHtml = if (wan.first in 200..299 &&
                    !looksLikeLoginPage(wan.second)) wan.second else "",
                message = "ارتباط با مودم برقرار شد."
            )

        } catch (e: Exception) {
            RouterResponse(
                success = false,
                statusCode = 0,
                message = when (e) {
                    is java.net.SocketTimeoutException ->
                        "زمان اتصال به مودم تمام شد."
                    is java.net.ConnectException ->
                        "مودم در دسترس نیست؛ اتصال Wi-Fi را بررسی کنید."
                    else ->
                        "خطا در ارتباط با مودم: ${e.localizedMessage ?: "نامشخص"}"
                }
            )
        }
    }

    private fun looksLikeLoginPage(html: String): Boolean {
        val text = html.lowercase()
        return (
            text.contains("type=\"password\"") ||
            text.contains("type='password'") ||
            text.contains("login.cgi") ||
            text.contains("loginform")
        ) && (
            text.contains("<form") ||
            text.contains("password")
        )
    }

    private fun request(
        address: String,
        credentials: String
    ): Pair<Int, String> {

        val connection = URL(address).openConnection()
            as HttpURLConnection

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 7000
            connection.readTimeout = 7000

            connection.setRequestProperty(
                "Authorization",
                "Basic $credentials"
            )
            connection.setRequestProperty("Accept", "text/html")
            connection.setRequestProperty("Connection", "close")

            val status = connection.responseCode

            val stream = if (status in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val body = stream?.bufferedReader(
                Charsets.UTF_8
            )?.use { it.readText() } ?: ""

            return status to body

        } finally {
            connection.disconnect()
        }
    }
}
