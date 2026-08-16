package com.screenpulse.core.util

import javax.inject.Inject
import javax.inject.Singleton

enum class AppCategory(val displayName: String) {
    SOCIAL("Social"),
    ENTERTAINMENT("Entertainment"),
    COMMUNICATION("Communication"),
    PRODUCTIVITY("Productivity"),
    EDUCATION("Education"),
    GAMES("Games"),
    BROWSER("Browser"),
    OTHER("Other")
}

@Singleton
class AppCategoryManager @Inject constructor() {

    private val categoryMap = mapOf(
        "com.facebook.katana" to AppCategory.SOCIAL,
        "com.instagram.android" to AppCategory.SOCIAL,
        "com.twitter.android" to AppCategory.SOCIAL,
        "com.snapchat.android" to AppCategory.SOCIAL,
        "com.google.android.youtube" to AppCategory.ENTERTAINMENT,
        "com.netflix.mediaclient" to AppCategory.ENTERTAINMENT,
        "com.whatsapp" to AppCategory.COMMUNICATION,
        "com.google.android.gm" to AppCategory.COMMUNICATION,
        "com.google.android.apps.messaging" to AppCategory.COMMUNICATION,
        "com.android.chrome" to AppCategory.BROWSER,
        "org.mozilla.firefox" to AppCategory.BROWSER,
        "com.google.android.apps.docs" to AppCategory.PRODUCTIVITY,
        "com.microsoft.office.word" to AppCategory.PRODUCTIVITY,
        "com.king.candycrushsaga" to AppCategory.GAMES,
        "com.mojang.minecraftpe" to AppCategory.GAMES,
        "com.duolingo" to AppCategory.EDUCATION,
        "com.google.android.apps.translate" to AppCategory.EDUCATION
    )

    fun getCategory(packageName: String): AppCategory {
        return categoryMap[packageName] ?: AppCategory.OTHER
    }
}
