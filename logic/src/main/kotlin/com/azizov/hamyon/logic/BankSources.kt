package com.azizov.hamyon.logic

/**
 * От каких приложений читаются уведомления. По умолчанию только SMS-приложение телефона и приложения,
 * которые выбрал пользователь: реклама магазинов и игры не дают предложений. Мессенджеры не читаются никогда
 * (люди пишут друг другу «списано 100 сом», это не банк).
 */
object BankSources {
    val MESSENGERS = setOf(
        "org.telegram.messenger", "org.telegram.messenger.web", "org.thunderdog.challegram",
        "com.whatsapp", "com.whatsapp.w4b", "com.viber.voip", "com.instagram.android",
        "com.facebook.orca", "com.facebook.katana", "com.vkontakte.android", "com.vk.im",
    )

    /** Командная строка Android (`adb shell cmd notification post`): только в сборках для проверок. */
    const val SHELL = "com.android.shell"

    fun parse(text: String): List<String> = text.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    fun format(packages: List<String>): String = packages.distinct().joinToString(",")

    fun allowed(
        pkg: String,
        defaultSmsApp: String?,
        chosen: List<String>,
        readAll: Boolean,
        testBuild: Boolean,
    ): Boolean = when {
        pkg in MESSENGERS -> false
        readAll -> true
        pkg == defaultSmsApp -> true
        pkg in chosen -> true
        testBuild && pkg == SHELL -> true
        else -> false
    }
}
