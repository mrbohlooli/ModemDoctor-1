
package ir.modemdoctor

data class DslMetrics(
    val download: String = "نامشخص",
    val upload: String = "نامشخص",
    val snrDown: String = "نامشخص",
    val snrUp: String = "نامشخص",
    val attenuationDown: String = "نامشخص",
    val attenuationUp: String = "نامشخص"
)

object Diagnostics {

    private fun cleanHtml(html: String): String {
        return html
            .replace(Regex("(?is)<script.*?</script>"), " ")
            .replace(Regex("(?is)<style.*?</style>"), " ")
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</tr>"), "\n")
            .replace(Regex("(?i)</td>|</th>"), " ")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun findValue(
        text: String,
        patterns: List<String>
    ): String {
        for (pattern in patterns) {
            val match = Regex(
                pattern,
                RegexOption.IGNORE_CASE
            ).find(text)

            if (match != null) {
                return match.groupValues
                    .getOrNull(1)
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: continue
            }
        }
        return "نامشخص"
    }

    fun parse(infoHtml: String): DslMetrics {
        val text = cleanHtml(infoHtml)

        return DslMetrics(
            download = findValue(text, listOf(
                """(?:Downstream|Downstream Rate|Data Rate Down|Rate Down)\s*[:=]?\s*([\d,]+)"""
            )),
            upload = findValue(text, listOf(
                """(?:Upstream|Upstream Rate|Data Rate Up|Rate Up)\s*[:=]?\s*([\d,]+)"""
            )),
            snrDown = findValue(text, listOf(
                """(?:SNR Margin Downstream|Downstream SNR|SNR Down)\s*[:=]?\s*([\d.]+)"""
            )),
            snrUp = findValue(text, listOf(
                """(?:SNR Margin Upstream|Upstream SNR|SNR Up)\s*[:=]?\s*([\d.]+)"""
            )),
            attenuationDown = findValue(text, listOf(
                """(?:Line Attenuation Downstream|Downstream Attenuation|Attenuation Down)\s*[:=]?\s*([\d.]+)"""
            )),
            attenuationUp = findValue(text, listOf(
                """(?:Line Attenuation Upstream|Upstream Attenuation|Attenuation Up)\s*[:=]?\s*([\d.]+)"""
            ))
        )
    }

    fun suggestions(metrics: DslMetrics): List<String> {
        val suggestions = mutableListOf<String>()

        val snr = metrics.snrDown.toDoubleOrNull()
        if (snr != null && snr < 10) {
            suggestions.add(
                "SNR دانلود پایین است؛ سیم تلفن، اسپلیتر و اتصالات را بررسی کن."
            )
        }

        val attenuation = metrics.attenuationDown.toDoubleOrNull()
        if (attenuation != null && attenuation > 40) {
            suggestions.add(
                "تضعیف خط زیاد است؛ کیفیت سیم‌کشی و مسیر خط را بررسی کن."
            )
        }

        if (suggestions.isEmpty()) {
            suggestions.add(
                "برای تشخیص دقیق‌تر، اطلاعات خط و آمار خطاهای مودم لازم است."
            )
        }

        suggestions.add(
            "سرعت Sync مودم با سرعت واقعی دانلود اینترنت یکسان نیست."
        )

        return suggestions
    }
}
