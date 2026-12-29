package com.azizov.hamyon.system

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Bundle
import android.text.TextPaint
import android.text.TextUtils
import android.view.View
import android.widget.RemoteViews
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import com.azizov.hamyon.HamyonApp
import com.azizov.hamyon.R
import com.azizov.hamyon.data.Settings
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.DateRange
import com.azizov.hamyon.logic.Language
import com.azizov.hamyon.logic.Period
import com.azizov.hamyon.logic.PeriodMode
import com.azizov.hamyon.logic.QuickAction
import com.azizov.hamyon.logic.Record
import com.azizov.hamyon.logic.RecordType
import com.azizov.hamyon.logic.allLoans
import com.azizov.hamyon.logic.category
import com.azizov.hamyon.logic.currencyOf
import com.azizov.hamyon.logic.forecast
import com.azizov.hamyon.logic.inBase
import com.azizov.hamyon.logic.nextDate
import com.azizov.hamyon.logic.startOfDay
import com.azizov.hamyon.logic.statRecords
import com.azizov.hamyon.logic.status
import com.azizov.hamyon.logic.summary
import com.azizov.hamyon.logic.totalBalance
import com.azizov.hamyon.ui.format.IconCatalog
import com.azizov.hamyon.ui.format.MoneyFormat
import com.azizov.hamyon.ui.theme.AppColors
import com.azizov.hamyon.ui.theme.quickColor
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Что нажали на виджете. */
sealed interface WidgetRequest {
    class Record(val type: String, val amount: String) : WidgetRequest
    class Quick(val action: QuickAction) : WidgetRequest
    class Screen(val route: String) : WidgetRequest

    companion object {
        const val ACTION_QUICK = "com.azizov.hamyon.widget.QUICK"
        const val ACTION_SCREEN = "com.azizov.hamyon.widget.SCREEN"
        const val EXTRA_VALUE = "value"
        private val screens = setOf("plans/planned", "plans/budgets")

        fun from(context: Context, intent: Intent): WidgetRequest? {
            val value = intent.getStringExtra(EXTRA_VALUE)
            return when (intent.action) {
                BalanceWidget.ACTION_RECORD -> {
                    val type = intent.getStringExtra(BalanceWidget.EXTRA_TYPE)?.takeIf { it == "expense" || it == "income" } ?: return null
                    // Сумму берём из своих настроек виджета, а не из намерения.
                    val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                    Record(type, BalanceWidget.amountFor(context, id))
                }
                ACTION_QUICK -> QuickAction.entries.firstOrNull { it.name == value }?.let { Quick(it) }
                ACTION_SCREEN -> value?.takeIf { it in screens }?.let { Screen(it) }
                else -> null
            }
        }
    }
}

/** Язык из настроек до того, как его прочтёт само приложение: иначе подписи и суммы разошлись бы. */
internal fun useLanguage(context: Context, settings: Settings) {
    Language.current = AppLocale.resolve(context, settings.language)
}

/** Перерисовывает все поставленные виджеты. */
suspend fun refreshWidgets(context: Context) {
    BalanceWidget.refresh(context)
    listOf(TrendWidget(), QuickWidget(), TodayWidget(), ForecastWidget(), PaymentsWidget(), BudgetsWidget(), AddWidget()).forEach { it.refresh(context) }
}

/**
 * Виджет, который целиком рисуется картинкой (так он выглядит как макет: свой шрифт и значки),
 * а нажатия ловят прозрачные зоны поверх неё. Текст картинки повторён в описании для TalkBack.
 */
abstract class CanvasWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = inBackground(context) { refresh(context) }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        inBackground(context) { refresh(context) }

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

    suspend fun refresh(context: Context) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(app, javaClass))
        if (ids.isEmpty()) return
        val container = (app as HamyonApp).container
        val settings = container.settings.settings.filterNotNull().first()
        useLanguage(app, settings)
        val book = container.store.current.takeIf { container.store.blocked == null && it.isSetUp }
        ids.forEach { id ->
            val views = withContext(Dispatchers.Default) {
                val options = manager.getAppWidgetOptions(id)
                val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 } ?: defaultWidth
                val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: defaultHeight
                val scope = Scope(app.localized(), id, width.toFloat(), height.toFloat(), settings)
                scope.draw(book)
                scope.finish()
            }
            manager.updateAppWidget(id, views)
        }
    }

    protected open val defaultWidth: Int = 360
    protected open val defaultHeight: Int = 190

    /** Рисует виджет и назначает нажатия. `book` — null, пока приложение не настроено. */
    internal abstract fun Scope.draw(book: Book?)

    /** Холст одного виджета: координаты и размеры в dp. */
    internal inner class Scope(val context: Context, val id: Int, val width: Float, val height: Float, val settings: Settings) {
        val palette = Palette(context, settings)
        val hidden = settings.hideAmounts || settings.requireUnlock
        val money = MoneyFormat(settings.showDecimals, hidden)
        private val density = context.resources.displayMetrics.density
        private val bitmap = Bitmap.createBitmap((width * density).toInt().coerceAtLeast(1), (height * density).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap).apply { scale(this@Scope.density, this@Scope.density) }
        val views = RemoteViews(context.packageName, R.layout.widget_canvas)
        private val spoken = StringBuilder()
        private var requests = 0

        val card = if (palette.black) 0xFF14171C.toInt() else if (palette.dark) 0xFF171F29.toInt() else 0xFFFFFFFF.toInt()
        val background = if (palette.black) 0xFF000000.toInt() else if (palette.dark) 0xFF0C1117.toInt() else 0xFFF4F6F3.toInt()
        val line = if (palette.dark) 0xFF232D3A.toInt() else 0xFFEBEEF2.toInt()

        fun finish(): RemoteViews {
            views.setImageViewBitmap(R.id.image, bitmap)
            views.setContentDescription(R.id.image, spoken.toString())
            return views
        }

        fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

        fun box(left: Float, top: Float, right: Float, bottom: Float, radius: Float, color: Int) =
            canvas.drawRoundRect(RectF(left, top, right, bottom), radius, radius, fill(color))

        fun surface(color: Int = card) = box(0f, 0f, width, height, 28f, color)

        /** Строка текста от базовой линии; `align`: -1 слева от x, 0 по центру, 1 справа. Длинная обрезается многоточием. */
        fun text(value: String, x: Float, y: Float, size: Float, color: Int, weight: Int = 700, align: Int = -1, max: Float = width): Float {
            val paint = TextPaint(text(context, weight, size, color))
            val shown = TextUtils.ellipsize(value, paint, max.coerceAtLeast(0f), TextUtils.TruncateAt.END).toString()
            val w = paint.measureText(shown)
            canvas.drawText(shown, if (align < 0) x else if (align == 0) x - w / 2 else x - w, y, paint)
            spoken.append(value).append(". ")
            return w
        }

        /** Крупная сумма: уменьшается, пока не влезет в `max`. */
        fun big(value: String, x: Float, y: Float, size: Float, color: Int, max: Float) {
            val needed = text(context, 800, size, color).measureText(value)
            text(value, x, y, if (needed > max) size * max / needed else size, color, 800, max = max + 1)
        }

        fun icon(vector: ImageVector, centerX: Float, centerY: Float, size: Float, color: Int) {
            val paint = fill(color)
            canvas.save()
            canvas.translate(centerX - size / 2, centerY - size / 2)
            canvas.scale(size / vector.viewportWidth, size / vector.viewportHeight)
            fun walk(node: VectorNode) {
                when (node) {
                    is VectorPath -> canvas.drawPath(PathParser().addPathNodes(node.pathData).toPath().asAndroidPath(), paint)
                    is VectorGroup -> node.forEach { walk(it) }
                }
            }
            walk(vector.root)
            canvas.restore()
        }

        /** Круглый значок на бледной подложке своего цвета. */
        fun badge(vector: ImageVector, centerX: Float, centerY: Float, color: Int) {
            canvas.drawCircle(centerX, centerY, 15f, fill(color and 0x00FFFFFF or (0x22 shl 24)))
            icon(vector, centerX, centerY, 17f, color)
        }

        /** Картинка, нарисованная в пикселях (шапка, график), в прямоугольнике dp. */
        fun picture(image: Bitmap, left: Float, top: Float, w: Float, h: Float) =
            canvas.drawBitmap(image, null, RectF(left, top, left + w, top + h), Paint(Paint.FILTER_BITMAP_FLAG))

        private fun pending(intent: Intent) = activity(context, id * 16 + requests++, intent)

        fun openApp() = pending(Intent(context, LauncherIcon.activity(context)))

        fun request(action: String, value: String) = pending(
            Intent(context, LauncherIcon.activity(context)).setAction(action)
                .setData(Uri.parse("hamyon://widget/$id/${Uri.encode(value)}"))
                .putExtra(WidgetRequest.EXTRA_VALUE, value),
        )

        fun record(type: String) = pending(
            Intent(context, LauncherIcon.activity(context)).setAction(BalanceWidget.ACTION_RECORD)
                .setData(Uri.parse("hamyon://widget/$id/$type"))
                .putExtra(BalanceWidget.EXTRA_TYPE, type),
        )

        /** Пустой список или ненастроенное приложение: короткое пояснение по центру. */
        fun message(value: Int, y: Float = height / 2 + 5) = text(context.getString(value), width / 2, y, 13f, palette.mute, 600, 0, width - 32)
    }
}

/** 1. Баланс и график месяца. */
class TrendWidget : CanvasWidget() {
    override fun Scope.draw(book: Book?) {
        surface(background)
        val density = context.resources.displayMetrics.density
        val amount = if (book == null) context.getString(R.string.widget_open_app) else money.money(book.totalBalance(), book.baseCurrency)
        // В низком виджете шапка меньше; в высоком график растягивается, а под ним появляется прогноз.
        val compact = height < 200
        val top = if (compact) 66f else 78f
        picture(header(context, width.toInt(), density, palette, amount, compact), 0f, 0f, width, top)
        icon(Icons.Rounded.Visibility, width - 30, if (compact) 22f else 26f, 20f, palette.heroInk)
        text(context.getString(R.string.total_balance) + ": " + amount, 0f, -20f, 1f, 0)
        if (book != null) {
            val forecast = if (height >= 250) book.forecast(Period(PeriodMode.Month, Instant.now()).range(AppCalendar.current)) else null
            val footer = if (forecast != null) 58f else 0f
            val chartHeight = (height - top - footer - 12).toInt()
            if (chartHeight >= 56) chart(context, book, width.toInt() - 32, density, palette, chartHeight)?.let {
                picture(it, 16f, top + 6, width - 32, chartHeight.toFloat())
            }
            if (forecast != null) {
                val whole = MoneyFormat(showDecimals = false, hidden = hidden)
                val y = height - footer
                canvas.drawRect(16f, y, width - 16, y + 1, fill(line))
                text(context.getString(R.string.hero_end_of_month), 16f, y + 22, 11f, palette.mute, max = width / 2 - 24)
                big("≈ " + whole.plain(forecast.end), 16f, y + 44, 18f, if (forecast.end < 0) 0xFFDC5845.toInt() else palette.text, width / 2 - 24)
                val savings = forecast.savings.takeIf { forecast.daysLeft > 0 && it > 0 }
                text(context.getString(R.string.hero_can_save), width / 2 + 8, y + 22, 11f, palette.mute, max = width / 2 - 24)
                big(savings?.let { "≈ " + whole.plain(it) } ?: "—", width / 2 + 8, y + 44, 18f, palette.accent, width / 2 - 24)
            }
        }
        val open = openApp()
        views.setOnClickPendingIntent(android.R.id.background, open)
        views.setViewVisibility(R.id.zone_eye, View.VISIBLE)
        views.setOnClickPendingIntent(R.id.zone_eye, if (settings.requireUnlock) open else eyeToggle(context, id))
    }
}

/** 2. Быстрая запись: расход, доход, перевод, долг. */
class QuickWidget : CanvasWidget() {
    override val defaultHeight = 100

    override fun Scope.draw(book: Book?) {
        surface()
        val actions = listOf(
            Triple(QuickAction.Expense, Icons.Rounded.NorthEast, R.string.type_expense),
            Triple(QuickAction.Income, Icons.Rounded.SouthWest, R.string.type_income),
            Triple(QuickAction.Transfer, Icons.Rounded.SwapHoriz, R.string.type_transfer),
            Triple(QuickAction.Debt, Icons.Rounded.Handshake, R.string.quick_debt),
        )
        val cell = width / actions.size
        val radius = minOf(30f, height / 2 - 18, cell / 2 - 10)
        val top = (height - radius * 2 - 18) / 2
        val zones = listOf(R.id.zone0, R.id.zone1, R.id.zone2, R.id.zone3)
        views.setViewVisibility(R.id.zones, View.VISIBLE)
        actions.forEachIndexed { index, (action, vector, title) ->
            val x = cell * index + cell / 2
            canvas.drawCircle(x, top + radius, radius, fill(quickColor(action).toArgb()))
            icon(vector, x, top + radius, radius, 0xFFFFFFFF.toInt())
            text(context.getString(title), x, top + radius * 2 + 16, 11f, palette.text, 700, 0, cell)
            views.setContentDescription(zones[index], context.getString(title))
            views.setOnClickPendingIntent(zones[index], request(WidgetRequest.ACTION_QUICK, action.name))
        }
    }
}

/** 3. Сколько потрачено сегодня и кнопка «+ Расход». */
class TodayWidget : CanvasWidget() {
    override val defaultWidth = 172

    override fun Scope.draw(book: Book?) {
        surface()
        big(context.getString(R.string.widget_today), 16f, 28f, 12f, palette.mute, width - 32)
        if (book != null) {
            val calendar = AppCalendar.current
            val start = Instant.now().startOfDay
            val range = DateRange(start, calendar.plus(start, 1, ChronoUnit.DAYS))
            val spent = book.statRecords(range).filter { it.type == RecordType.Expense }.sortedByDescending { it.date }
            big(money.money(spent.sumOf { book.inBase(it) }, book.baseCurrency), 16f, 62f, 30f, palette.text, width - 32)
            if (height >= 136) text(context.resources.getQuantityString(R.plurals.widget_records, spent.size, spent.size), 16f, 80f, 11f, palette.mute, max = width - 32)

            // Свободное место занимают сегодняшние траты и сумма за месяц.
            var y = 90f
            val end = height - 64
            val month = height >= 200
            val listEnd = if (month) end - 42 else end
            val room = ((listEnd - y) / 22).toInt().coerceAtLeast(0)
            val shown = if (spent.size <= room) spent.size else (room - 1).coerceAtLeast(0)
            fun row(record: Record) {
                y += 22
                val used = text(money.plain(book.inBase(record)), width - 16, y, 11.5f, palette.text, 800, 1)
                text(book.category(record.categoryID)?.name ?: context.getString(R.string.type_expense), 16f, y, 11.5f, palette.text, 600, max = width - 40 - used)
            }
            if (room > 0 && spent.isNotEmpty()) canvas.drawRect(16f, y, width - 16, y + 1, fill(line))
            spent.take(shown).forEach { row(it) }
            if (room > 0 && spent.size > shown) {
                y += 22
                text(context.getString(R.string.widget_more, spent.size - shown), 16f, y, 11f, palette.mute, 600, max = width - 32)
            }
            // Если сегодняшних трат мало, ниже — прошлые, чтобы место не пустовало.
            val free = ((listEnd - y) / 22).toInt()
            if (free >= 2) {
                val earlier = book.records.filter { it.type == RecordType.Expense && it.date < start }.sortedByDescending { it.date }.take(free - 1)
                if (earlier.isNotEmpty()) {
                    y += 22
                    canvas.drawRect(16f, y - 16, width - 16, y - 15, fill(line))
                    text(context.getString(R.string.widget_earlier), 16f, y, 11f, palette.mute, max = width - 32)
                    earlier.forEach { row(it) }
                }
            }
            if (month) {
                val total = book.statRecords(Period(PeriodMode.Month, Instant.now()).range(calendar))
                    .filter { it.type == RecordType.Expense }.sumOf { book.inBase(it) }
                text(context.getString(R.string.widget_month), 16f, end - 22, 11f, palette.mute, max = width - 32)
                big(money.money(total, book.baseCurrency), 16f, end - 2, 17f, palette.text, width - 32)
            }
        } else {
            message(R.string.widget_open_app, 62f)
        }
        val top = height - 52
        box(16f, top, width - 16, top + 40, 20f, palette.button)
        val label = context.getString(R.string.type_expense)
        val labelWidth = text(context, 800, 13f, 0).measureText(label)
        icon(Icons.Rounded.Add, width / 2 - labelWidth / 2 - 6, top + 20, 18f, 0xFFFFFFFF.toInt())
        text(label, width / 2 - labelWidth / 2 + 6, top + 25, 13f, 0xFFFFFFFF.toInt(), 800)
        views.setOnClickPendingIntent(android.R.id.background, openApp())
        views.setViewVisibility(R.id.zone_bottom, View.VISIBLE)
        views.setContentDescription(R.id.zone_bottom, label)
        views.setOnClickPendingIntent(R.id.zone_bottom, record("expense"))
    }
}

/** 4. Прогноз: остаток к концу месяца и сколько можно отложить. */
class ForecastWidget : CanvasWidget() {
    override val defaultWidth = 172

    override fun Scope.draw(book: Book?) {
        surface()
        views.setOnClickPendingIntent(android.R.id.background, openApp())
        val forecast = book?.forecast(Period(PeriodMode.Month, Instant.now()).range(AppCalendar.current))
        if (book == null) {
            message(R.string.widget_open_app)
            return
        }
        // Без копеек: это оценка.
        val whole = MoneyFormat(showDecimals = false, hidden = hidden)
        val rows = if (height >= 230) 3 else 2
        val step = height / rows
        fun cell(index: Int, title: Int, value: String, color: Int) {
            val middle = step * index + step / 2
            if (index > 0) canvas.drawRect(16f, step * index, width - 16, step * index + 1, fill(line))
            big(context.getString(title), 16f, middle - 8, 12f, palette.mute, width - 32)
            big(value, 16f, middle + 21, 24f, color, width - 32)
        }
        if (rows == 3) cell(0, R.string.total_balance, whole.plain(book.totalBalance()), palette.text)
        cell(rows - 2, R.string.hero_end_of_month, forecast?.let { "≈ " + whole.plain(it.end) } ?: "—", if ((forecast?.end ?: 0) < 0) 0xFFDC5845.toInt() else palette.text)
        val savings = forecast?.takeIf { it.daysLeft > 0 && it.savings > 0 }?.savings
        cell(rows - 1, R.string.hero_can_save, savings?.let { "≈ " + whole.plain(it) } ?: "—", palette.accent)
    }
}

/** 6. Ближайшие платежи: плановые расходы и переводы и платежи по кредитам. */
class PaymentsWidget : CanvasWidget() {
    private class Due(val name: String, val date: Instant, val amount: Long, val currency: String, val vector: ImageVector, val color: Int)

    override fun Scope.draw(book: Book?) {
        surface()
        views.setOnClickPendingIntent(android.R.id.background, request(WidgetRequest.ACTION_SCREEN, "plans/planned"))
        text(context.getString(R.string.widget_payments), 16f, 30f, 13f, palette.text, 800)
        text(context.getString(R.string.widget_all), width - 16, 30f, 13f, palette.accent, 700, 1)
        if (book == null) {
            message(R.string.widget_open_app)
            return
        }
        val planned = book.planned.filter { it.type != RecordType.Income }.mapNotNull { payment ->
            val date = book.nextDate(payment) ?: return@mapNotNull null
            val category = book.category(payment.categoryID)
            Due(
                payment.name, date, payment.amount, book.currencyOf(payment.accountID),
                IconCatalog.vector(category?.icon ?: "calendar.badge.clock"), AppColors.color(category?.color ?: 9, palette.dark).toArgb(),
            )
        }
        val loans = book.allLoans.mapNotNull { loan ->
            val next = book.summary(loan).nextInstallment ?: return@mapNotNull null
            Due(loan.name, next.date, next.payment, book.currencyOf(loan.accountID), Icons.Rounded.Percent, 0xFFD9604E.toInt())
        }
        val all = (planned + loans).sortedBy { it.date }
        if (all.isEmpty()) {
            message(R.string.widget_no_payments, height / 2 + 14)
            return
        }
        val rows = ((height - 46) / 42).toInt().coerceIn(1, all.size)
        val today = Instant.now().startOfDay
        val calendar = AppCalendar.current
        all.take(rows).forEachIndexed { index, due ->
            val y = 44f + 42 * index
            badge(due.vector, 31f, y + 21, due.color)
            val amount = money.money(due.amount, due.currency)
            val amountWidth = text(amount, width - 16, y + 25, 13f, palette.text, 800, 1)
            val room = width - 56 - 24 - amountWidth
            text(due.name, 56f, y + 19, 13f, palette.text, 700, max = room)
            val date = calendar.at(due.date).format(java.time.format.DateTimeFormatter.ofPattern("EE, d MMMM", com.azizov.hamyon.system.AppLocale.locale))
            val overdue = due.date.startOfDay < today
            text(if (overdue) context.getString(R.string.widget_overdue, date) else date, 56f, y + 34, 10.5f, if (overdue) 0xFFDC5845.toInt() else palette.mute, 600, max = room)
        }
    }
}

/** 7. Бюджеты: самые израсходованные сверху. */
class BudgetsWidget : CanvasWidget() {
    override fun Scope.draw(book: Book?) {
        surface()
        views.setOnClickPendingIntent(android.R.id.background, request(WidgetRequest.ACTION_SCREEN, "plans/budgets"))
        text(context.getString(R.string.widget_home_budgets), 16f, 30f, 13f, palette.text, 800)
        text(context.getString(R.string.widget_all), width - 16, 30f, 13f, palette.accent, 700, 1)
        if (book == null) {
            message(R.string.widget_open_app)
            return
        }
        val budgets = book.budgets.map { it to book.status(it) }.sortedByDescending { it.second.progress }
        if (budgets.isEmpty()) {
            message(R.string.widget_no_budgets, height / 2 + 14)
            return
        }
        val rows = ((height - 46) / 40).toInt().coerceIn(1, budgets.size)
        budgets.take(rows).forEachIndexed { index, (budget, status) ->
            val y = 46f + 44 * index - if (rows > 3) 4 * index else 0
            val over = status.remaining < 0
            val color = when {
                status.progress > 1 -> 0xFFDC5845.toInt()
                status.progress >= budget.alertPercent / 100.0 -> 0xFFC48A1E.toInt()
                else -> palette.accent
            }
            val note = context.getString(if (over) R.string.widget_budget_over else R.string.widget_budget_left, money.money(kotlin.math.abs(status.remaining), book.baseCurrency))
            val noteWidth = text(note, width - 16, y + 12, 11f, if (over) 0xFFDC5845.toInt() else palette.mute, 700, 1)
            text(budget.name, 16f, y + 12, 12.5f, palette.text, 700, max = width - 40 - noteWidth)
            box(16f, y + 20, width - 16, y + 28, 4f, line)
            if (status.progress > 0) box(16f, y + 20, 16f + ((width - 32) * status.progress.coerceAtMost(1.0).toFloat()).coerceAtLeast(8f), y + 28, 4f, color)
        }
    }
}

/** 9. Кнопка «+»: новый расход. */
class AddWidget : CanvasWidget() {
    override val defaultWidth = 80
    override val defaultHeight = 80

    override fun Scope.draw(book: Book?) {
        val side = minOf(width, height)
        val left = (width - side) / 2
        val top = (height - side) / 2
        val paint = fill(palette.button)
        paint.shader = LinearGradient(left, top, left + side, top + side, palette.fab[0], palette.fab[1], Shader.TileMode.CLAMP)
        canvas.drawRoundRect(RectF(left, top, left + side, top + side), side * 0.32f, side * 0.32f, paint)
        icon(Icons.Rounded.Add, width / 2, height / 2, side * 0.45f, 0xFFFFFFFF.toInt())
        text(context.getString(R.string.widget_add), 0f, -20f, 1f, 0)
        views.setOnClickPendingIntent(android.R.id.background, record("expense"))
    }
}
