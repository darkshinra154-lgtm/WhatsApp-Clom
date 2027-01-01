package com.example.whatsapp.localization

data class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean = false
)

object WorldLanguages {
    val all: List<AppLanguage> = listOf(
        AppLanguage("ar", "العربية", "Arabic", isRtl = true),
        AppLanguage("en", "English", "English"),
        AppLanguage("fr", "Français", "French"),
        AppLanguage("es", "Español", "Spanish"),
        AppLanguage("de", "Deutsch", "German"),
        AppLanguage("it", "Italiano", "Italian"),
        AppLanguage("pt", "Português", "Portuguese"),
        AppLanguage("tr", "Türkçe", "Turkish"),
        AppLanguage("fa", "فارسی", "Persian", isRtl = true),
        AppLanguage("ur", "اردو", "Urdu", isRtl = true),
        AppLanguage("he", "עברית", "Hebrew", isRtl = true),
        AppLanguage("ru", "Русский", "Russian"),
        AppLanguage("uk", "Українська", "Ukrainian"),
        AppLanguage("zh", "中文 (简体)", "Chinese (Simplified)"),
        AppLanguage("zh-TW", "中文 (繁體)", "Chinese (Traditional)"),
        AppLanguage("ja", "日本語", "Japanese"),
        AppLanguage("ko", "한국어", "Korean"),
        AppLanguage("hi", "हिन्दी", "Hindi"),
        AppLanguage("bn", "বাংলা", "Bengali"),
        AppLanguage("id", "Bahasa Indonesia", "Indonesian"),
        AppLanguage("ms", "Bahasa Melayu", "Malay"),
        AppLanguage("th", "ไทย", "Thai"),
        AppLanguage("vi", "Tiếng Việt", "Vietnamese"),
        AppLanguage("nl", "Nederlands", "Dutch"),
        AppLanguage("pl", "Polski", "Polish"),
        AppLanguage("sv", "Svenska", "Swedish"),
        AppLanguage("no", "Norsk", "Norwegian"),
        AppLanguage("da", "Dansk", "Danish"),
        AppLanguage("fi", "Suomi", "Finnish"),
        AppLanguage("el", "Ελληνικά", "Greek"),
        AppLanguage("cs", "Čeština", "Czech"),
        AppLanguage("ro", "Română", "Romanian"),
        AppLanguage("hu", "Magyar", "Hungarian"),
        AppLanguage("sw", "Kiswahili", "Swahili"),
        AppLanguage("fil", "Filipino", "Filipino"),
        AppLanguage("ta", "தமிழ்", "Tamil"),
        AppLanguage("te", "తెలుగు", "Telugu"),
        AppLanguage("am", "አማርኛ", "Amharic"),
        AppLanguage("az", "Azərbaycan", "Azerbaijani"),
        AppLanguage("ku", "کوردی", "Kurdish", isRtl = true)
    )

    fun byCode(code: String): AppLanguage {
        return all.find { it.code.equals(code, ignoreCase = true) }
            ?: all.find { it.code == code.substringBefore("-") }
            ?: all.first { it.code == "en" }
    }
}
