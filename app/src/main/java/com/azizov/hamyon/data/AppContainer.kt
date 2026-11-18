package com.azizov.hamyon.data

import android.content.Context
import com.azizov.hamyon.logic.Entitlements
import com.azizov.hamyon.logic.NoticeInbox
import com.azizov.hamyon.logic.NoticeStorage
import com.azizov.hamyon.logic.Store
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Всё, что живёт, пока живёт приложение: книга, настройки, уведомления, права. Создаётся один раз в `HamyonApp`. */
class AppContainer(context: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val settings = SettingsRepository(context, scope)

    val photos = PhotoRepository(File(context.filesDir, "photos"))

    val store: Store = Store(File(context.filesDir, "hamyon.json"), photos = photos)

    val inbox = NoticeInbox(object : NoticeStorage {
        private val file = File(context.filesDir, "inbox.json")
        override fun load(): String? = if (file.exists()) file.readText() else null
        override fun save(text: String) = file.writeText(text)
    })

    /** Права: решает, что разрешено. Экраны спрашивают у него, а не «куплено ли». */
    val entitlements = Entitlements()

    /** Подписка куплена через Google Play (заполнит этап подписки). */
    @Volatile var billingPlus: Boolean = false
}
