package com.azizov.hamyon.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azizov.hamyon.data.AppContainer
import com.azizov.hamyon.data.Settings
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.Entitlements
import com.azizov.hamyon.logic.Store

/** Контейнер приложения, доступный любому экрану. */
val LocalContainer = staticCompositionLocalOf<AppContainer> { error("Нет контейнера приложения") }

@Composable
fun bookState(): State<Book> = LocalContainer.current.store.book.collectAsStateWithLifecycle()

@Composable
fun settingsState(): State<Settings> {
    val repo = LocalContainer.current.settings.settings.collectAsStateWithLifecycle()
    return object : State<Settings> {
        override val value: Settings get() = repo.value ?: Settings()
    }
}

@Composable
fun store(): Store = LocalContainer.current.store

@Composable
fun entitlements(): Entitlements = LocalContainer.current.entitlements

/** Куда ведёт нажатие: экраны сообщают о переходах, корень знает маршруты. */
class Navigator(
    val openRecord: (id: String?, type: String?, accountId: String?) -> Unit,
    val openRoute: (String) -> Unit,
    val back: () -> Unit,
    val paywall: (feature: String?) -> Unit,
)

val LocalNavigator = staticCompositionLocalOf<Navigator> { error("Нет навигатора") }
