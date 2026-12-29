package com.azizov.hamyon.system

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import com.azizov.hamyon.logic.AppLanguage
import com.azizov.hamyon.logic.Language
import java.util.Locale

/**
 * Язык приложения на Android. Выбор лежит в настройках (`Settings.language`), а на Android 13 и новее ещё и в
 * системе («Настройки → Приложения → Язык»), чтобы оба места показывали одно. Язык в ходу — `Language.current`.
 */
object AppLocale {
    /** Даты и короткие числа. Английский — с регионом, где день стоит перед месяцем, а перед копейками запятая. */
    val locale: Locale get() = of(Language.current)

    fun of(language: AppLanguage): Locale = if (language == AppLanguage.En) Locale("en", "SE") else Locale("ru", "RU")

    private fun tags(list: LocaleList): List<String> = List(list.size()) { list[it].toLanguageTag() }

    /** Первый знакомый из языков телефона; незнакомые все — английский. */
    fun device(context: Context): AppLanguage {
        val system = if (Build.VERSION.SDK_INT >= 33) context.getSystemService(LocaleManager::class.java).systemLocales
        else Resources.getSystem().configuration.locales
        return AppLanguage.best(tags(system))
    }

    /** Выбранный для приложения на системной странице (Android 13+). */
    fun systemChoice(context: Context): AppLanguage? {
        if (Build.VERSION.SDK_INT < 33) return null
        val list = context.getSystemService(LocaleManager::class.java).applicationLocales
        return if (list.isEmpty) null else AppLanguage.best(tags(list))
    }

    /** Язык, на котором приложение должно говорить при сохранённом выборе [saved]. */
    fun resolve(context: Context, saved: String): AppLanguage = systemChoice(context) ?: AppLanguage.of(saved) ?: device(context)

    /** Записывает выбор в системные настройки приложения (Android 13+). */
    fun tellSystem(context: Context, saved: String) {
        if (Build.VERSION.SDK_INT < 33) return
        val manager = context.getSystemService(LocaleManager::class.java)
        manager.applicationLocales = if (saved.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList(Locale.forLanguageTag(saved))
    }

    /** Отличия от настроек [base], нужные для языка в ходу; null — язык уже тот. */
    fun override(base: Configuration): Configuration? {
        val language = Language.current
        if (base.locales.size() == 1 && base.locales[0].language == language.code) return null
        return Configuration().apply {
            // Ноль — «не задано»: иначе новый Configuration сбросил бы крупный шрифт к обычному.
            fontScale = 0f
            setLocales(LocaleList(of(language)))
        }
    }
}

/**
 * Контекст, чьи ресурсы на языке приложения: для уведомлений, виджетов и служб, где нет активити
 * (активити переводит свои ресурсы сама, см. `MainActivity.getResources`).
 */
fun Context.localized(): Context = AppLocale.override(resources.configuration)?.let { createConfigurationContext(it) } ?: this
