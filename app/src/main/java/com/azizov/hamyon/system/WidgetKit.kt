package com.azizov.hamyon.system

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.azizov.hamyon.BuildConfig
import com.azizov.hamyon.R
import com.azizov.hamyon.data.Settings
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.AppearanceMode
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.Entitlements
import com.azizov.hamyon.logic.Period
import com.azizov.hamyon.logic.ThemeColor
import com.azizov.hamyon.logic.PeriodMode
import com.azizov.hamyon.logic.balanceTrend
import com.azizov.hamyon.logic.changeAgainst
import com.azizov.hamyon.logic.forecast
import com.azizov.hamyon.logic.totalBalance
import com.azizov.hamyon.ui.format.shortDayMonth
import com.azizov.hamyon.ui.theme.accentOf
import com.azizov.hamyon.ui.theme.strongOf
import java.time.Instant
import java.util.Locale

// Общее для всех виджетов: цвета темы приложения, шрифт, шапка с суммой, график и открытие приложения.

/** Нажатие на «глаз»: переключает тот же режим «скрыть суммы», что и в приложении. */
internal fun eyeToggle(context: Context, id: Int): PendingIntent {
    val intent = Intent(context, BalanceWidget::class.java).setAction(BalanceWidget.ACTION_EYE)
        .setData(android.net.Uri.parse("hamyon://widget/$id/eye"))
    return PendingIntent.getBroadcast(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
}

/** Цвета виджета по настройкам приложения: те же правила прав и тем, что в `AppRoot`. */
internal fun activity(context: Context, code: Int, intent: Intent): PendingIntent = PendingIntent.getActivity(
    context, code, intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
)

internal class Palette(context: Context, settings: Settings) {
    private val rights = Entitlements(BuildConfig.TEST_PLUS || (BuildConfig.DEBUG && settings.debugPlus) || settings.plusPurchased)
    private val color = if (rights.allows(settings.themeColor)) settings.themeColor else Entitlements.FREE_COLOR
    private val appearance = if (rights.allows(settings.appearance)) settings.appearance else AppearanceMode.Dark
    val black = appearance == AppearanceMode.Black
    val dark = when (appearance) {
        AppearanceMode.System -> context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        AppearanceMode.Light -> false
        AppearanceMode.Dark, AppearanceMode.Black -> true
    }
    val accent = accentOf(color, dark).toArgb()
    val text = if (dark) 0xFFF1F4F8.toInt() else 0xFF0E1726.toInt()
    val mute = if (dark) 0xFF8C97A8.toInt() else 0xFF737E8F.toInt()
    private val card = if (black) 0xFF14171C.toInt() else if (dark) 0xFF171F29.toInt() else 0xFFFFFFFF.toInt()
    private val white = color == ThemeColor.White
    /** Шапка с суммой; у белой темы это обычная карточка с тёмным (в тёмной — светлым) текстом, как на iPhone. */
    val hero = if (white) intArrayOf(card, card, card)
    else strongOf(color).let { intArrayOf(lerp(it, Color.Black, 0.35f).toArgb(), it.toArgb(), lerp(it, Color.White, 0.12f).toArgb()) }
    val heroInk = if (white) text else 0xFFFFFFFF.toInt()
    /** Заливка под белый значок или текст и два цвета градиента «+». */
    val button = if (white) strongOf(color).toArgb() else accent
    val fab = if (white) intArrayOf(strongOf(color).toArgb(), 0xFF667282.toInt()) else intArrayOf(hero[1], accent)
    val background = if (black) R.drawable.widget_bg_black else if (dark) R.drawable.widget_bg_dark else R.drawable.widget_bg_light
    val key = if (black) R.drawable.widget_key_black else if (dark) R.drawable.widget_key_dark else R.drawable.widget_key_light
}

internal fun header(context: Context, width: Int, density: Float, palette: Palette, amount: String, compact: Boolean = false): Bitmap {
    val w = (width * density).toInt().coerceAtLeast(1)
    val h = ((if (compact) 66 else 78) * density).toInt()
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = LinearGradient(0f, 0f, w.toFloat(), 0f, palette.hero, floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
    val top = 28 * density
    val bottom = 24 * density
    val path = Path().apply {
        addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), floatArrayOf(top, top, top, top, bottom, bottom, bottom, bottom), Path.Direction.CW)
    }
    canvas.drawPath(path, paint)

    val left = 18 * density
    val soft = palette.heroInk and 0x00FFFFFF or (0xC4 shl 24)
    val text = text(context, 700, 12 * density, soft)
    canvas.drawText(context.getString(R.string.total_balance), left, (if (compact) 22 else 27) * density, text)

    // Копейки и валюта мельче целой части.
    val tail = amount.indexOf(',').takeIf { it >= 0 } ?: amount.lastIndexOf(' ').takeIf { it >= 0 } ?: amount.length
    val big = text(context, 800, (if (compact) 30 else 34) * density, palette.heroInk)
    val small = text(context, 800, 19 * density, soft)
    val head = amount.substring(0, tail)
    val rest = amount.substring(tail)
    val room = w - 2 * left
    val needed = big.measureText(head) + small.measureText(rest)
    if (needed > room) {
        big.textSize *= room / needed
        small.textSize *= room / needed
    }
    val baselineY = (if (compact) 54 else 63) * density
    canvas.drawText(head, left, baselineY, big)
    canvas.drawText(rest, left + big.measureText(head), baselineY, small)
    return bitmap
}

internal fun text(context: Context, weight: Int, size: Float, color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    typeface = context.resources.getFont(R.font.manrope)
    fontVariationSettings = "'wght' $weight"
    fontFeatureSettings = "tnum"
    textSize = size
    this.color = color
}

/** Изменение с начала месяца, факт сплошной линией, прогноз пунктиром и подписи — как на главной. */
internal fun chart(context: Context, book: Book, width: Int, density: Float, palette: Palette, height: Int = 80): Bitmap? {
    val month = Period(PeriodMode.Month, Instant.now())
    val range = month.range(AppCalendar.current)
    val points = book.balanceTrend(month)
    if (points.size < 2) return null
    val forecastEnd = book.forecast(range)?.end

    val w = width * density
    val h = height * density
    val bitmap = Bitmap.createBitmap(w.toInt().coerceAtLeast(1), h.toInt(), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val label = text(context, 700, 11 * density, palette.mute)

    changeAgainst(book.totalBalance(), book.totalBalance(range.start))?.takeIf { it.isFinite() }?.let { change ->
        val value = String.format(com.azizov.hamyon.system.AppLocale.locale, "%.1f", kotlin.math.abs(change)).replace(",0", "")
        label.color = if (change >= 0) 0xFF23996A.toInt() else 0xFFDC5845.toInt()
        label.textSize = 12 * density
        canvas.drawText((if (change >= 0) "↑ " else "↓ ") + context.getString(R.string.change_since_month_start, value), 2 * density, 16 * density, label)
        label.textSize = 11 * density
    }

    val values = points.map { it.balance } + listOfNotNull(forecastEnd)
    val min = values.min()
    val span = (values.max() - min).coerceAtLeast(1L).toFloat()
    val length = java.time.Duration.between(range.start, range.end).toMillis().coerceAtLeast(1L).toFloat()
    fun x(date: Instant) = (java.time.Duration.between(range.start, date).toMillis() / length).coerceIn(0f, 1f) * w
    val top = 28 * density
    val bottom = (height - 25) * density
    val floor = (height - 18) * density
    fun y(v: Long) = bottom - (v - min) / span * (bottom - top)

    var px = x(points.first().date)
    var py = y(points.first().balance)
    val line = Path().apply { moveTo(px, py) }
    points.drop(1).forEach { p ->
        val nx = x(p.date)
        val ny = y(p.balance)
        val mid = (px + nx) / 2
        line.cubicTo(mid, py, mid, ny, nx, ny)
        px = nx
        py = ny
    }
    val area = Path(line).apply { lineTo(px, floor); lineTo(x(points.first().date), floor); close() }
    val clear = palette.accent and 0x00FFFFFF
    paint.shader = LinearGradient(0f, top, 0f, floor, clear or (0x47 shl 24), clear, Shader.TileMode.CLAMP)
    canvas.drawPath(area, paint)
    paint.shader = null

    paint.style = Paint.Style.STROKE
    paint.strokeCap = Paint.Cap.ROUND
    paint.strokeWidth = 2.5f * density
    paint.color = palette.accent
    canvas.drawPath(line, paint)
    if (forecastEnd != null) {
        val ey = y(forecastEnd)
        val mid = (px + w) / 2
        paint.strokeWidth = 2 * density
        paint.alpha = 190
        paint.pathEffect = DashPathEffect(floatArrayOf(2 * density, 6 * density), 0f)
        canvas.drawPath(Path().apply { moveTo(px, py); cubicTo(mid, py, mid, ey, w - density, ey) }, paint)
        paint.pathEffect = null
    }
    paint.style = Paint.Style.FILL
    val dot = px.coerceIn(9 * density, w - 9 * density)
    paint.color = clear or (0x2E shl 24)
    canvas.drawCircle(dot, py, 9 * density, paint)
    paint.color = palette.accent
    canvas.drawCircle(dot, py, 4 * density, paint)

    val start = shortDayMonth(range.start)
    val end = shortDayMonth(range.end.minusSeconds(1))
    val today = context.getString(R.string.axis_today)
    label.color = palette.mute
    val baseline = (height - 5) * density
    val startWidth = label.measureText(start)
    val endWidth = label.measureText(end)
    canvas.drawText(start, 2 * density, baseline, label)
    canvas.drawText(end, w - endWidth - 2 * density, baseline, label)
    label.color = palette.accent
    val todayWidth = label.measureText(today)
    val at = px - todayWidth / 2
    if (at > startWidth + 8 * density && at + todayWidth + 8 * density < w - endWidth) canvas.drawText(today, at, baseline, label)
    return bitmap
}
