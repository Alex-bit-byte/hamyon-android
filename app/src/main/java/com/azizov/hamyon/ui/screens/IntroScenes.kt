package com.azizov.hamyon.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Language
import com.azizov.hamyon.ui.components.BrandIcon
import com.azizov.hamyon.ui.components.splashDestination
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.IconCatalog
import com.azizov.hamyon.ui.theme.AppColors
import com.azizov.hamyon.ui.theme.HamyonTheme
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Движущиеся картинки приветственных страниц (на iPhone `IntroScenes.swift`). */
internal enum class IntroScene(val glowA: Int, val glowB: Int) {
    Hello(6, 2), Accounts(2, 3), Records(1, 7), Budget(0, 6), Plans(3, 2), Goals(4, 1), Statistics(7, 3), Privacy(6, 0),
}

/** Картинки рисуются на квадрате с такой стороной и масштабируются под свободное место. */
private const val SIDE = 320f

private fun tag(index: Int) = AppColors.color(index, false)

private fun icon(name: String) = IconCatalog.vector(name)

private fun number(value: Float): String = NumberFormat.getIntegerInstance(Locale(Language.current.code)).format(value.roundToInt())

@Composable
internal fun IntroSceneView(scene: IntroScene, modifier: Modifier = Modifier) {
    val t = rememberSceneTime()
    BoxWithConstraints(modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        val scale = min(maxWidth.value, maxHeight.value) / SIDE
        val density = LocalDensity.current
        // Размер шрифта телефона картинку не меняет.
        CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
            Box(Modifier.requiredSize(SIDE.dp).graphicsLayer { scaleX = scale; scaleY = scale }, contentAlignment = Alignment.Center) {
                Glow(scene, t)
                when (scene) {
                    IntroScene.Hello -> HelloScene(t)
                    IntroScene.Accounts -> AccountsScene(t)
                    IntroScene.Records -> RecordsScene(t)
                    IntroScene.Budget -> BudgetScene(t)
                    IntroScene.Plans -> PlansScene(t)
                    IntroScene.Goals -> GoalsScene(t)
                    IntroScene.Statistics -> StatisticsScene(t)
                    IntroScene.Privacy -> PrivacyScene(t)
                }
            }
        }
    }
}

/** Два мягких пятна света, медленно гуляющие за картинкой. */
@Composable
private fun Glow(scene: IntroScene, t: State<Float>) {
    Canvas(Modifier.fillMaxSize()) {
        val now = t.value
        val shown = Motion.ease(now, 0f, 0.8f)
        fun light(color: Color, x: Float, y: Float) {
            val at = center + Offset(x.dp.toPx(), y.dp.toPx())
            val radius = 150.dp.toPx()
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.42f * shown), color.copy(alpha = 0f)), at, radius), radius, at)
        }
        light(tag(scene.glowA), -60f + 22f * sin(now * 0.6f), -45f + 18f * cos(now * 0.5f))
        light(tag(scene.glowB), 62f + 20f * cos(now * 0.45f), 55f + 22f * sin(now * 0.55f))
    }
}

// MARK: - Страницы

/** Значок приложения, вокруг него кружится то, на что уходят деньги. */
@Composable
private fun HelloScene(t: State<Float>) {
    val ink = MaterialTheme.colorScheme.onSurface
    Canvas(Modifier.fillMaxSize()) {
        fun ring(radius: Float, start: Float) {
            val shown = Motion.ease(t.value, start, 0.7f)
            if (shown <= 0f) return
            drawCircle(
                ink.copy(alpha = 0.12f * min(1f, shown * 1.6f)), (radius - 0.5f).dp.toPx() * shown,
                style = Stroke(1.dp.toPx() * shown, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 6.dp.toPx()))),
            )
        }
        ring(98f, 0.2f)
        ring(146f, 0.35f)
    }
    Orbit(t, listOf("cart.fill" to 0, "car.side.fill" to 3, "cup.and.saucer.fill" to 1), 98f, 40, 0.22f, 0.35f)
    Orbit(t, listOf("house.fill" to 2, "gift.fill" to 7, "airplane" to 6, "pawprint.fill" to 4, "heart.fill" to 5), 146f, 34, -0.15f, 0.55f)
    BrandIcon(112.dp, Modifier.splashDestination())
}

@Composable
private fun Orbit(t: State<Float>, items: List<Pair<String, Int>>, radius: Float, size: Int, speed: Float, start: Float) {
    items.forEachIndexed { i, (name, color) ->
        fun out() = Motion.pop(t.value, start + i * 0.1f, 0.8f)
        fun angle() = i.toFloat() / items.size * 2f * PI.toFloat() - PI.toFloat() / 2f + t.value * speed
        SceneBadge(
            icon(name), tag(color), size.dp,
            Modifier.moved({ cos(angle()) * radius * out() }, { sin(angle()) * radius * out() }).popIn { out() }
                // Самолётик Material смотрит вверх, на iPhone — вправо.
                .graphicsLayer { rotationZ = if (name == "airplane") 90f else 0f },
        )
    }
}

/** Три счёта веером и общий баланс; рубли пересчитываются в основную валюту, доллары. */
@Composable
private fun AccountsScene(t: State<Float>) {
    val converted by remember { derivedStateOf { t.value % 5f > 3.2f } }
    val total by remember { derivedStateOf { number(2650f * Motion.ease(t.value, 0.9f, 1.4f)) + " $" } }
    AccountCard(t, stringResource(R.string.scene_cash), "banknote.fill", "850 $", 0xFF1F8556, 0xFF35A56F, 0)
    AccountCard(t, stringResource(R.string.scene_card), "creditcard.fill", if (converted) "≈ 600 $" else "48 000 ₽", 0xFF2F6BC4, 0xFF5B95E6, 1)
    AccountCard(t, stringResource(R.string.scene_deposit), "", "1 200 $", 0xFF6A4BC4, 0xFF9A7BEA, 2)
    Column(
        Modifier.moved(y = { 118f + Motion.sway(t.value, 3f) }).popIn { Motion.pop(t.value, 0.7f) }
            .scenePanel(22.dp).padding(horizontal = 26.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        SceneText(stringResource(R.string.scene_total), 13f, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SceneText(total, 28f, weight = FontWeight.Bold)
    }
}

@Composable
private fun AccountCard(t: State<Float>, name: String, symbol: String, sum: String, from: Long, to: Long, order: Int) {
    val i = order.toFloat()
    fun shown() = Motion.pop(t.value, 0.1f + i * 0.16f, 0.8f)
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .graphicsLayer {
                val now = t.value
                translationX = ((i - 1f) * 10f).dp.toPx()
                translationY = ((1f - shown()) * 180f - 92f + i * 54f + Motion.sway(now, 3f, shift = i * 0.9f)).dp.toPx()
                rotationZ = (i - 1f) * -5f * shown() + Motion.sway(now, 0.8f, shift = i)
                alpha = min(1f, shown() * 2f)
                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
            }
            .size(236.dp, 128.dp)
            .shadow(10.dp, shape)
            .background(Brush.linearGradient(listOf(Color(from), Color(to))), shape)
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(if (symbol.isEmpty()) Icons.Rounded.MonetizationOn else icon(symbol), null, tint = Color.White, modifier = Modifier.size(20.dp))
            SceneText(name, 15f, color = Color.White)
            Spacer(Modifier.weight(1f))
            SceneText(sum, 17f, color = Color.White, weight = FontWeight.Bold)
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.alpha(0.6f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(4) { Box(Modifier.size(5.dp).background(Color.White, CircleShape)) }
        }
    }
}

private class Everyday(val name: Int, val icon: String, val sum: String, val currency: String, val color: Int)

private val everyday = listOf(
    Everyday(R.string.scene_coffee, "cup.and.saucer.fill", "4", "$", 1), Everyday(R.string.scene_taxi, "car.side.fill", "350", "₽", 3),
    Everyday(R.string.scene_groceries, "cart.fill", "45", "$", 0), Everyday(R.string.scene_gifts, "gift.fill", "1500", "₽", 7),
)

private const val TURN = 2.6f

/** Вводится сумма, загорается категория, галочка: три обычные записи по очереди. */
@Composable
private fun RecordsScene(t: State<Float>) {
    fun time() = max(0f, t.value - 0.6f)
    fun step() = time() % TURN
    val index by remember { derivedStateOf { (time() / TURN).toInt() % everyday.size } }
    val item = everyday[index]
    val length by remember(index) { derivedStateOf { min(item.sum.length, (max(0f, step() - 0.15f) / 0.18f).toInt()) } }
    val chosen by remember { derivedStateOf { step() > 1f } }
    val typed = item.sum.take(length)
    val c = HamyonTheme.colors
    val note = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier.moved(y = { Motion.sway(t.value, 3f) }).popIn { 0.6f + 0.4f * Motion.pop(t.value, 0f, 0.6f) },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            Modifier.width(290.dp).scenePanel().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SceneBadge(
                icon(if (chosen) item.icon else "questionmark"), tag(if (chosen) item.color else 11), 50.dp,
                Modifier.graphicsLayer {
                    val scale = if (step() > 1f) 0.6f + 0.4f * Motion.pop(step(), 1f, 0.4f) else 1f
                    scaleX = scale
                    scaleY = scale
                },
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                SceneText(stringResource(if (chosen) item.name else R.string.scene_expense), 14f, color = note)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    SceneText(typed.ifEmpty { "0" }, 34f, Modifier.alpha(if (typed.isEmpty()) 0.3f else 1f), weight = FontWeight.Bold)
                    if (!chosen) Box(Modifier.fade { if (sin(t.value * 9f) > -0.2f) 1f else 0.1f }.size(3.dp, 30.dp).background(c.accent, CircleShape))
                    SceneText(item.currency, 18f, Modifier.padding(start = 3.dp), color = note, weight = FontWeight.Bold)
                }
            }
            Box(Modifier.popIn { if (step() > 1.5f) Motion.pop(step(), 1.5f, 0.45f) else 0f }.size(38.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(20.dp).background(Color.White, CircleShape))
                Icon(Icons.Rounded.CheckCircle, null, tint = c.income, modifier = Modifier.size(38.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            everyday.forEachIndexed { i, entry ->
                val on = chosen && i == index
                val color = tag(entry.color)
                Column(
                    Modifier.popIn { Motion.pop(t.value, 0.2f + i * 0.08f) }
                        // Нажимается, как пальцем.
                        .graphicsLayer {
                            val scale = if (on) 0.9f + 0.14f * Motion.pop(step(), 1f, 0.35f) else 1f
                            scaleX = scale
                            scaleY = scale
                        }
                        .size(65.dp, 86.dp).scenePanel(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterVertically),
                ) {
                    Box(Modifier.size(44.dp).background(if (on) color else color.copy(alpha = 0.16f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(icon(entry.icon), null, tint = if (on) Color.White else color, modifier = Modifier.size(24.dp))
                    }
                    SceneText(stringResource(entry.name), 10.5f, Modifier.padding(horizontal = 2.dp).shrinkToFit())
                }
            }
        }
    }
}

/** Месячный лимит заполняется вокруг того, что ещё можно потратить. */
@Composable
private fun BudgetScene(t: State<Float>) {
    fun part() = 0.64f * Motion.ease(t.value, 0.3f, 1.5f)
    val left by remember { derivedStateOf { number(1000f * (1f - part())) } }
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val note = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier.moved(y = { Motion.sway(t.value, 3f) }),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Box(Modifier.popIn { 0.5f + 0.5f * Motion.pop(t.value, 0f, 0.6f) }.size(176.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val done = part()
                drawCircle(track, style = Stroke(20.dp.toPx()))
                rotate(-90f) {
                    drawArc(
                        Brush.sweepGradient(0f to tag(6), 0.333f to tag(0), 0.667f to tag(8), 0.85f to tag(8), 0.95f to tag(6), 1f to tag(6)),
                        0f, done * 360f, false, style = Stroke(20.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                rotate(done * 360f) { drawCircle(Color.White, 4.5.dp.toPx(), center - Offset(0f, 88.dp.toPx())) }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                SceneText(stringResource(R.string.scene_left), 13f, color = note)
                SceneText(left, 36f, weight = FontWeight.Bold)
                SceneText(stringResource(R.string.scene_of_limit), 13f, color = note, weight = FontWeight.Medium)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Limit(t, "cart.fill", stringResource(R.string.scene_groceries), 0, 0.72f, 0.8f)
            Limit(t, "fork.knife", stringResource(R.string.scene_cafe), 1, 0.46f, 1f)
        }
    }
}

@Composable
private fun Limit(t: State<Float>, symbol: String, name: String, color: Int, value: Float, start: Float) {
    val tint = tag(color)
    Column(
        Modifier.popIn { Motion.pop(t.value, start - 0.3f) }.scenePanel(20.dp).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon(symbol), null, tint = tint, modifier = Modifier.size(16.dp))
            SceneText(name, 13f)
        }
        Canvas(Modifier.size(106.dp, 8.dp)) {
            val radius = CornerRadius(size.height / 2)
            drawRoundRect(tint.copy(alpha = 0.18f), cornerRadius = radius)
            drawRoundRect(tint, size = Size(max(size.height, size.width * value * Motion.ease(t.value, start + 0.2f, 1.1f)), size.height), cornerRadius = radius)
        }
    }
}

private val marks = mapOf(4 to ("wifi" to 6), 10 to ("house.fill" to 2), 17 to ("creditcard.fill" to 5), 23 to ("person.2.fill" to 3))

/** Месяц с отмеченными платежами и напоминание, спускающееся заранее. */
@Composable
private fun PlansScene(t: State<Float>) {
    // Напоминание приходит, держится и уходит снова и снова.
    fun loop() = max(0f, t.value - 1.1f) % 5.2f
    fun shown() = if (t.value < 1.1f) 0f else Motion.pop(loop(), 0f, 0.6f) * (1f - Motion.ease(loop(), 4.5f, 0.5f))
    val c = HamyonTheme.colors
    val note = MaterialTheme.colorScheme.onSurfaceVariant
    Box(Modifier.moved(y = { Motion.sway(t.value, 2.5f) }), contentAlignment = Alignment.Center) {
        Column(
            Modifier.moved(y = { 28f }).popIn { 0.7f + 0.3f * Motion.pop(t.value, 0f, 0.6f) }.width(284.dp).scenePanel().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.width(248.dp), verticalAlignment = Alignment.CenterVertically) {
                SceneText(stringResource(R.string.scene_month), 17f, weight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Icon(icon("calendar"), null, tint = c.accent, modifier = Modifier.size(20.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                for (week in 0 until 4) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (day in week * 7 until week * 7 + 7) DayCell(t, day)
                    }
                }
            }
        }
        Row(
            Modifier.graphicsLayer {
                translationY = (-122f - 40f * (1f - shown())).dp.toPx()
                alpha = min(1f, shown() * 1.5f)
                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
            }.width(252.dp).scenePanel(22.dp).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SceneBadge(
                Glyphs.Bell, tag(4), 40.dp,
                Modifier.graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    rotationZ = sin(loop() * 22f) * 16f * max(0f, 1f - loop() / 1.5f)
                },
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                SceneText(stringResource(R.string.scene_due), 15f, weight = FontWeight.Bold)
                SceneText(stringResource(R.string.scene_due_note), 13f, color = note, weight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun DayCell(t: State<Float>, day: Int) {
    val mark = marks[day]
    Box(Modifier.size(31.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), RoundedCornerShape(9.dp)))
        if (mark != null) {
            Box(
                Modifier.fillMaxSize().popIn { Motion.pop(t.value, 0.6f + day * 0.03f) }.background(tag(mark.second), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center,
            ) { Icon(icon(mark.first), null, tint = Color.White, modifier = Modifier.size(17.dp)) }
        } else {
            SceneText("${day + 1}", 12f, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private const val GAP = 0.9f
private const val COINS = 5

/** Монеты падают одна за другой, и кольцо вокруг мечты замыкается. */
@Composable
private fun GoalsScene(t: State<Float>) {
    fun loop() = max(0f, t.value - 0.5f) % (GAP * COINS + 2.6f)
    fun part(): Float {
        var sum = 0f
        for (i in 0 until COINS) sum += Motion.ease(loop(), i * GAP + 0.55f, 0.5f)
        return sum / COINS
    }
    val done by remember { derivedStateOf { part() > 0.999f } }
    val percent by remember { derivedStateOf { "${(part() * 100).roundToInt()} %" } }
    val c = HamyonTheme.colors
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    repeat(10) { i ->
        fun burst() = if (done) Motion.ease(loop(), (COINS - 1) * GAP + 1.05f, 0.9f) else 0f
        val angle = i / 10f * 2f * PI.toFloat()
        val place = Modifier
            .moved({ cos(angle) * (90f + 58f * burst()) }, { sin(angle) * (90f + 58f * burst()) + 14f })
            .fade { if (burst() > 0f) 1f - burst() * 0.75f else 0f }
        if (i % 2 == 0) Icon(icon("star.fill"), null, tint = tag(i), modifier = place.size(17.dp))
        else Box(place.size(7.dp).background(tag(i), CircleShape))
    }
    Box(
        Modifier.moved(y = { 14f })
            .popIn { (0.6f + 0.4f * Motion.pop(t.value, 0f, 0.6f)) * if (done) 1.04f else 1f }
            .size(196.dp)
            .shadow(10.dp, CircleShape)
            .background(c.card, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize().padding(14.dp)) {
            drawCircle(track, style = Stroke(16.dp.toPx()))
            // Кольцо повёрнуто на четверть: переход «сверху вниз» идёт слева направо.
            val ring = Brush.horizontalGradient(listOf(tag(4), tag(1)))
            val sweep = part() * 360f
            if (sweep > 0f) drawArc(ring, -90f, sweep, false, style = Stroke(16.dp.toPx(), cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon("airplane"), null, tint = tag(2), modifier = Modifier.graphicsLayer { rotationZ = -18f + Motion.sway(t.value, 5f) + 90f }.size(48.dp))
            SceneText(percent, 28f, weight = FontWeight.Bold)
            SceneText(stringResource(R.string.scene_vacation), 13f, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    repeat(COINS) { i ->
        fun fall() = ((loop() - i * GAP) / 0.6f).coerceIn(0f, 1f)
        Box(
            Modifier.graphicsLayer {
                val f = fall()
                translationX = ((i - 2) * 16f * (1f - f)).dp.toPx()
                translationY = (-160f + 92f * f * f).dp.toPx()
                // Переворачивается в падении всё быстрее.
                scaleX = 0.35f + 0.65f * abs(cos(f * 5f))
                alpha = if (t.value < 0.5f || f <= 0f || f >= 1f) 0f else min(1f, f * 6f)
            }
                .size(34.dp)
                .background(Brush.linearGradient(listOf(Color(0xFFFFE08A), Color(0xFFF0B429))), CircleShape)
                .border(1.5.dp, Color(0xFFD99A12), CircleShape),
            contentAlignment = Alignment.Center,
        ) { SceneText(if (i % 2 == 0) "$" else "₽", 17f, color = Color(0xFF7A4E00), weight = FontWeight.ExtraBold) }
    }
}

private class Slice(val part: Float, val color: Int, val name: Int)

private val slices = listOf(
    Slice(0.38f, 0, R.string.scene_groceries), Slice(0.26f, 2, R.string.scene_housing),
    Slice(0.2f, 1, R.string.scene_cafe), Slice(0.16f, 7, R.string.scene_shopping),
)
private val curve = floatArrayOf(0.75f, 0.55f, 0.65f, 0.35f, 0.48f, 0.2f, 0.08f)

/** Кольцо расходов рисуется по долям, линия баланса под ним — слева направо. */
@Composable
private fun StatisticsScene(t: State<Float>) {
    // Доли по очереди выделяются.
    val raised by remember { derivedStateOf { if (t.value > 2.2f) ((t.value - 2.2f) / 1.3f).toInt() % slices.size else -1 } }
    val percent = if (raised < 0) "100 %" else "${(slices[raised].part * 100).roundToInt()} %"
    val chart = HamyonTheme.colors.chart
    Column(
        Modifier.moved(y = { Motion.sway(t.value, 3f) }),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            Modifier.popIn { 0.7f + 0.3f * Motion.pop(t.value, 0f, 0.6f) }.width(288.dp).scenePanel().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
        ) {
            Box(Modifier.size(124.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize().padding(13.dp)) {
                    val now = t.value
                    val drawn = Motion.ease(now, 0.3f, 1.5f)
                    var from = 0f
                    slices.forEachIndexed { i, slice ->
                        var width = 20f
                        if (now > 2.2f) {
                            val turn = ((now - 2.2f) / 1.3f).toInt()
                            val change = FastOutSlowInEasing.transform(((now - 2.2f) % 1.3f / 0.3f).coerceIn(0f, 1f))
                            if (i == turn % slices.size) width = 20f + 6f * change
                            else if (turn > 0 && i == (turn - 1) % slices.size) width = 26f - 6f * change
                        }
                        val start = min(drawn, from + 0.008f)
                        val end = min(drawn, from + slice.part - 0.008f)
                        if (end > start) drawArc(tag(slice.color), start * 360f - 90f, (end - start) * 360f, false, style = Stroke(width.dp.toPx()))
                        from += slice.part
                    }
                }
                SceneText(percent, 20f, weight = FontWeight.Bold)
            }
            Column(Modifier.width(92.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                slices.forEachIndexed { i, slice ->
                    fun shown() = Motion.ease(t.value, 0.5f + i * 0.22f, 0.5f)
                    Row(
                        Modifier.moved(x = { 14f * (1f - shown()) }).fade { shown() },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(Modifier.size(9.dp).background(tag(slice.color), CircleShape))
                        SceneText(stringResource(slice.name), 12.5f)
                    }
                }
            }
        }
        Box(Modifier.popIn { Motion.pop(t.value, 0.35f) }.scenePanel().padding(18.dp)) {
            val line = remember { Path() }
            val area = remember { Path() }
            val part = remember { Path() }
            val measure = remember { PathMeasure() }
            Canvas(Modifier.size(252.dp, 74.dp)) {
                val now = t.value
                fun point(i: Int) = Offset(size.width * i / (curve.size - 1), size.height * curve[i])
                line.reset()
                line.moveTo(point(0).x, point(0).y)
                for (i in 1 until curve.size) {
                    val a = point(i - 1)
                    val b = point(i)
                    val middle = (a.x + b.x) / 2
                    line.cubicTo(middle, a.y, middle, b.y, b.x, b.y)
                }
                measure.setPath(line, false)
                val length = measure.length * max(0.001f, Motion.ease(now, 0.8f, 1.6f))
                part.reset()
                measure.getSegment(0f, length, part, true)
                val end = measure.getPosition(length)
                area.reset()
                area.addPath(part)
                area.lineTo(end.x, size.height)
                area.lineTo(point(0).x, size.height)
                area.close()
                drawPath(area, Brush.verticalGradient(listOf(chart.copy(alpha = 0.3f), chart.copy(alpha = 0f)), 0f, size.height))
                drawPath(part, chart, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(chart.copy(alpha = 0.25f), (20f + Motion.sway(now, 4f, speed = 4f)).dp.toPx() / 2, end)
                drawCircle(chart, 5.dp.toPx(), end)
            }
        }
    }
}

/** Телефон запирается, деньги остаются внутри, вокруг расходятся волны защиты. */
@Composable
private fun PrivacyScene(t: State<Float>) {
    val locked by remember { derivedStateOf { t.value > 1f } }
    val c = HamyonTheme.colors
    Canvas(Modifier.fillMaxSize()) {
        if (t.value <= 1f) return@Canvas
        repeat(3) { i ->
            val wave = ((t.value - 1f) / 3.6f + i / 3f) % 1f
            val width = (138f + 150f * wave - 2f).dp.toPx()
            val height = (226f + 90f * wave - 2f).dp.toPx()
            drawRoundRect(
                c.accent.copy(alpha = 0.4f * (1f - wave)), center - Offset(width / 2, height / 2), Size(width, height),
                CornerRadius((34f + 40f * wave).dp.toPx()), style = Stroke(2.dp.toPx()),
            )
        }
    }
    Column(
        Modifier.popIn { 0.6f + 0.4f * Motion.pop(t.value, 0f, 0.6f) }.size(138.dp, 226.dp).scenePanel(34.dp).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(40.dp, 6.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f), CircleShape))
        Spacer(Modifier.weight(1f))
        Box(
            Modifier.graphicsLayer {
                val scale = if (t.value > 1f) 0.8f + 0.2f * Motion.pop(t.value, 1f, 0.45f) else 1f
                scaleX = scale
                scaleY = scale
            }.size(78.dp).background(Brush.linearGradient(listOf(c.accentStrong, lerp(c.accentStrong, c.accent, 0.6f))), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(if (locked) Glyphs.Lock else Glyphs.LockOpen, null, tint = Color.White, modifier = Modifier.size(40.dp)) }
        val blurred by remember { derivedStateOf { (12 * Motion.ease(t.value, 1f, 0.5f)).roundToInt() / 2f } }
        // До Android 12 размытия нет: сумма просто гаснет.
        val canBlur = android.os.Build.VERSION.SDK_INT >= 31
        SceneText(
            number(2650f) + " $", 17f,
            when {
                canBlur && blurred > 0f -> Modifier.blur(blurred.dp, androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded)
                canBlur -> Modifier
                else -> Modifier.fade { 1f - 0.8f * Motion.ease(t.value, 1f, 0.5f) }
            },
            weight = FontWeight.Bold,
        )
        Spacer(Modifier.weight(1f))
    }
    Chip(t, icon("lock.shield.fill"), stringResource(R.string.scene_lock), 3, 1.3f, -82f, -74f, 0f)
    Chip(t, Icons.Rounded.Block, stringResource(R.string.scene_no_ads), 5, 1.5f, 94f, 46f, 2f)
    Chip(t, Icons.AutoMirrored.Rounded.InsertDriveFile, stringResource(R.string.scene_backup), 2, 1.7f, -74f, 96f, 4f)
}

@Composable
private fun Chip(t: State<Float>, symbol: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: Int, start: Float, x: Float, y: Float, shift: Float) {
    Row(
        Modifier.moved({ x }, { y + Motion.sway(t.value, 4f, shift = shift) }).popIn { Motion.pop(t.value, start) }
            .scenePanel(18.dp).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(symbol, null, tint = tag(color), modifier = Modifier.size(16.dp))
        SceneText(text, 12.5f, weight = FontWeight.Bold)
    }
}
