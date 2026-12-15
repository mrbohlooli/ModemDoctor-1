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
            .replace("&#58;", ":")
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

            val value = match?.groupValues
                ?.getOrNull(1)
                ?.trim()
                ?.replace(",", "")

            if (!value.isNullOrBlank()) return value
        }
        return "نامشخص"
    }

    fun parse(
        infoHtml: String,
        adslHtml: String = "",
        wanHtml: String = ""
    ): DslMetrics {

        val text = cleanHtml(
            "$adslHtml $wanHtml $infoHtml"
        )

        return DslMetrics(
            download = findValue(text, listOf(
                """(?:Downstream\s*(?:Rate|Speed)|(?:Data\s*)?Rate\s*Down|Down\s*stream\s*rate)\s*[:=]?\s*([\d,.]+)"""
            )),
            upload = findValue(text, listOf(
                """(?:Upstream\s*(?:Rate|Speed)|(?:Data\s*)?Rate\s*Up|Up\s*stream\s*rate)\s*[:=]?\s*([\d,.]+)"""
            )),
            snrDown = findValue(text, listOf(
                """(?:SNR\s*Margin\s*(?:Downstream|Down)|Downstream\s*SNR|SNR\s*Down)\s*[:=]?\s*([\d,.]+)"""
            )),
            snrUp = findValue(text, listOf(
                """(?:SNR\s*Margin\s*(?:Upstream|Up)|Upstream\s*SNR|SNR\s*Up)\s*[:=]?\s*([\d,.]+)"""
            )),
            attenuationDown = findValue(text, listOf(
                """(?:Line\s*Attenuation\s*(?:Downstream|Down)|Downstream\s*Attenuation|Attenuation\s*Down)\s*[:=]?\s*([\d,.]+)"""
            )),
            attenuationUp = findValue(text, listOf(
                """(?:Line\s*Attenuation\s*(?:Upstream|Up)|Upstream\s*Attenuation|Attenuation\s*Up)\s*[:=]?\s*([\d,.]+)"""
            ))
        )
    }

    fun suggestions(metrics: DslMetrics): List<String> {
        val suggestions = mutableListOf<String>()

        val snr = metrics.snrDown.toDoubleOrNull()
        if (snr != null) {
            when {
                snr < 6 -> suggestions.add(
                    "SNR دانلود بسیار پایین است؛ احتمال ناپایداری خط وجود دارد."
                )
                snr < 10 -> suggestions.add(
                    "SNR دانلود پایین است؛ سیم تلفن، اسپلیتر و اتصالات را بررسی کن."
                )
            }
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
