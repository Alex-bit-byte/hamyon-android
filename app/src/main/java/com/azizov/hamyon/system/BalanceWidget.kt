package com.azizov.hamyon.system

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.view.View
import android.widget.RemoteViews
import com.azizov.hamyon.HamyonApp
import com.azizov.hamyon.R
import com.azizov.hamyon.data.Settings
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.Calculator
import com.azizov.hamyon.logic.totalBalance
import com.azizov.hamyon.ui.format.MoneyFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Виджет «Баланс и калькулятор». Цифры и график — те же расчёты, что на главной; калькулятор — `Calculator`.
 * Набранное хранится отдельно для каждого виджета; «Расход» и «Доход» открывают форму записи с этой суммой.
 */
class BalanceWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = inBackground(context) { refresh(context) }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        inBackground(context) { refresh(context) }

    override fun onDeleted(context: Context, ids: IntArray) {
        prefs(context).edit().apply { ids.forEach { remove("calc$it") } }.apply()
    }

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        when (intent.action) {
            ACTION_KEY -> {
                if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
                val key = intent.getStringExtra(EXTRA_KEY) ?: return
                prefs(context).edit().putString("calc$id", Calculator.press(typed(context, id), key)).apply()
                // Только окошко калькулятора: пересчитывать баланс и график на каждое нажатие незачем.
                val views = RemoteViews(context.packageName, R.layout.widget_balance)
                showCalculator(context, views, id)
                AppWidgetManager.getInstance(context).partiallyUpdateAppWidget(id, views)
            }
            // Настройки сначала дочитываются с диска: иначе правка записала бы поверх них значения по умолчанию.
            ACTION_EYE -> inBackground(context) {
                val container = (context.applicationContext as HamyonApp).container
                container.settings.settings.filterNotNull().first()
                container.settings.update { it.copy(hideAmounts = !it.hideAmounts) }
                refreshWidgets(context)
            }
            else -> super.onReceive(context, intent)
        }
    }

    private fun inBackground(context: Context, work: suspend () -> Unit) {
        val pending = goAsync()
        (context.applicationContext as HamyonApp).container.scope.launch {
            try {
                work()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        /** Открыть новую запись с суммой из калькулятора; значения проверяет `MainActivity`. */
        const val ACTION_RECORD = "com.azizov.hamyon.widget.RECORD"
        const val EXTRA_TYPE = "type"
        private const val ACTION_KEY = "com.azizov.hamyon.widget.KEY"
        const val ACTION_EYE = "com.azizov.hamyon.widget.EYE"
        private const val EXTRA_KEY = "key"

        /** В порядке клавиш разметки `widget_balance`. */
        private val keys = listOf("C", "⌫", "%", "÷", "7", "8", "9", "×", "4", "5", "6", "−", "1", "2", "3", "+", "00", "0", ",", "=")
        private val keyIds = intArrayOf(
            R.id.key0, R.id.key1, R.id.key2, R.id.key3, R.id.key4, R.id.key5, R.id.key6, R.id.key7, R.id.key8, R.id.key9,
            R.id.key10, R.id.key11, R.id.key12, R.id.key13, R.id.key14, R.id.key15, R.id.key16, R.id.key17, R.id.key18, R.id.key19,
        )

        private fun prefs(context: Context) = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)
        private fun typed(context: Context, id: Int): String = prefs(context).getString("calc$id", "").orEmpty()

        /** Перерисовывает все поставленные виджеты; если их нет, ничего не считает. */
        suspend fun refresh(context: Context) {
            val app = context.applicationContext
            val manager = AppWidgetManager.getInstance(app) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(app, BalanceWidget::class.java))
            if (ids.isEmpty()) return
            val container = (app as HamyonApp).container
            val settings = container.settings.settings.filterNotNull().first()
            useLanguage(app, settings)
            val book = container.store.current
            val blocked = container.store.blocked != null
            ids.forEach { id ->
                val views = withContext(Dispatchers.Default) {
                    render(app.localized(), id, manager.getAppWidgetOptions(id), book.takeIf { !blocked && it.isSetUp }, settings)
                }
                manager.updateAppWidget(id, views)
            }
        }

        private fun render(context: Context, id: Int, options: Bundle, book: Book?, settings: Settings): RemoteViews {
            val palette = Palette(context, settings)
            val views = RemoteViews(context.packageName, R.layout.widget_balance)
            val density = context.resources.displayMetrics.density
            val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 } ?: 360
            val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: 540

            views.setInt(android.R.id.background, "setBackgroundResource", palette.background)
            views.setTextColor(R.id.expression, palette.mute)
            views.setTextColor(R.id.result, palette.text)
            keyIds.forEachIndexed { index, view ->
                val key = keys[index]
                if (key != "=") {
                    views.setInt(view, "setBackgroundResource", palette.key)
                    views.setTextColor(view, when (key) { "÷", "×", "−", "+" -> palette.accent; "C", "⌫", "%" -> palette.mute; else -> palette.text })
                }
                views.setOnClickPendingIntent(view, broadcast(context, id, ACTION_KEY, key))
            }
            views.setInt(R.id.eq_bg, "setColorFilter", palette.button)
            views.setInt(R.id.eye_icon, "setColorFilter", palette.heroInk)
            showCalculator(context, views, id)

            // При входе по отпечатку суммы на рабочем столе не показываются.
            val hidden = settings.hideAmounts || settings.requireUnlock
            val open = activity(context, id * 4, Intent(context, LauncherIcon.activity(context)))
            views.setOnClickPendingIntent(R.id.header, open)
            views.setOnClickPendingIntent(R.id.eye_icon, if (settings.requireUnlock) open else broadcast(context, id, ACTION_EYE, null))

            val amount = typed(context, id)
            listOf(R.id.use_expense to "expense", R.id.use_income to "income").forEachIndexed { index, (view, type) ->
                val record = Intent(context, LauncherIcon.activity(context)).setAction(ACTION_RECORD)
                    .setData(Uri.parse("hamyon://widget/$id/$type"))
                    .putExtra(EXTRA_TYPE, type)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                views.setOnClickPendingIntent(view, activity(context, id * 4 + 1 + index, record))
            }

            // Стрелки в системном шрифте мелкие: увеличиваем только первый знак.
            listOf(R.id.use_expense to R.string.widget_expense, R.id.use_income to R.string.widget_income).forEach { (view, title) ->
                views.setTextViewText(view, SpannableString(context.getString(title)).apply { setSpan(RelativeSizeSpan(1.4f), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) })
            }

            /** Шапка — картинка: только так сумма набрана шрифтом приложения. Для TalkBack тот же текст в описании. */
            fun showHeader(amount: String) {
                views.setImageViewBitmap(R.id.header_bg, header(context, width, density, palette, amount))
                views.setContentDescription(R.id.header, context.getString(R.string.total_balance) + ": " + amount)
            }

            if (book == null) {
                showHeader(context.getString(R.string.widget_open_app))
                views.setViewVisibility(R.id.chart, View.GONE)
                return views
            }
            val format = MoneyFormat(settings.showDecimals, hidden)
            showHeader(format.money(book.totalBalance(), book.baseCurrency))
            // В низком виджете клавиши важнее графика.
            val chart = if (height >= 440) chart(context, book, width - 32, density, palette) else null
            views.setViewVisibility(R.id.chart, if (chart == null) View.GONE else View.VISIBLE)
            if (chart != null) views.setImageViewBitmap(R.id.chart, chart)
            return views
        }

        private fun showCalculator(context: Context, views: RemoteViews, id: Int) {
            val typed = typed(context, id)
            val value = Calculator.value(typed)
            val result = when {
                value != null -> Calculator.pretty(Calculator.plain(value)).trim()
                typed.isEmpty() -> "0"
                else -> context.getString(R.string.widget_error)
            }
            views.setTextViewText(R.id.expression, Calculator.pretty(typed))
            views.setTextViewText(R.id.result, result)
        }

        private fun broadcast(context: Context, id: Int, action: String, key: String?): PendingIntent {
            // Разные data: иначе система сочтёт все клавиши одним и тем же намерением.
            val intent = Intent(context, BalanceWidget::class.java).setAction(action)
                .setData(Uri.parse("hamyon://widget/$id/${Uri.encode(key ?: "eye")}"))
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra(EXTRA_KEY, key)
            return PendingIntent.getBroadcast(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        /** Что набрано в калькуляторе этого виджета, для формы записи: положительная сумма или пусто. */
        fun amountFor(context: Context, id: Int): String =
            Calculator.amountForRecord(typed(context, id)).orEmpty()
    }
}
