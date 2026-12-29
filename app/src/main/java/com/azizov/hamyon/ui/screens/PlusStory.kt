package com.azizov.hamyon.ui.screens

import android.graphics.BlurMaskFilter
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.PlusFeature
import com.azizov.hamyon.ui.format.IconCatalog
import com.azizov.hamyon.ui.theme.AppColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** Наименьшая (и обычная) высота карточки с историей. */
internal val PLUS_STORY_HEIGHT = 410.dp

private const val LENGTH = 3.6f
/** Сколько секунд волна идёт от верха карточки до низа. */
private const val SWEEP = 1.3f

internal fun plusTag(index: Int) = AppColors.color(index, false)

/** Что улучшает подписка, по одному: порядок тот же, что на iPhone. [a] и [b] — свет фона и цвет слов на белой капсуле. */
internal enum class PlusStep(
    val a: Int, val b: Int, val tint: Int, val icon: String,
    val word: Int, val title: Int, val free: Int, val plus: Int,
) {
    Accounts(6, 2, 6, "wallet.bifold.fill", R.string.plus_story_accounts_word, R.string.plus_story_accounts, R.string.plus_free_accounts, R.string.plus_more_unlimited),
    Plans(3, 7, 1, "flag.fill", R.string.plus_story_plans_word, R.string.plus_story_plans, R.string.plus_free_plans, R.string.plus_more_unlimited),
    Charts(2, 3, 2, "chart.pie.fill", R.string.plus_story_charts_word, R.string.plus_story_charts, R.string.plus_free_charts, R.string.plus_more_charts),
    SmartBudget(7, 1, 7, "wand.and.stars", R.string.plus_story_budget_word, R.string.plus_story_budget, R.string.plus_free_budget, R.string.plus_more_budget),
    Theme(6, 3, 3, "paintpalette.fill", R.string.plus_story_theme_word, R.string.plus_story_theme, R.string.plus_free_theme, R.string.plus_more_theme),
    Photos(1, 5, 5, "photo.on.rectangle", R.string.plus_story_photos_word, R.string.plus_story_photos, R.string.plus_free_photos, R.string.plus_more_photos),
    Records(0, 6, 0, "magnifyingglass", R.string.plus_story_records_word, R.string.plus_story_records, R.string.plus_free_records, R.string.plus_more_records);

    companion object {
        fun of(feature: PlusFeature): PlusStep = when (feature) {
            PlusFeature.Accounts -> Accounts
            PlusFeature.Budgets, PlusFeature.Payments, PlusFeature.Goals, PlusFeature.Debts, PlusFeature.Loans -> Plans
            PlusFeature.Charts, PlusFeature.Overview -> Charts
            PlusFeature.SmartBudget -> SmartBudget
            PlusFeature.Theme -> Theme
            PlusFeature.Photos -> Photos
            PlusFeature.Subcategories, PlusFeature.AmountSearch, PlusFeature.Csv -> Records
        }
    }
}

/**
 * Что улучшает подписка, по одному: маленькая живая картинка и «бесплатно → Плюс» под ней. После последнего всё
 * собирается вместе значками. Касание листает, удержание ставит на паузу. Общая для экрана подписки и вступления.
 * [first] — возможность, ради которой открыли экран: она идёт первой; [onFinale] — перед самым финалом.
 */
@Composable
internal fun PlusStory(modifier: Modifier = Modifier, first: PlusFeature? = null, onFinale: () -> Unit = {}) {
    val steps = remember(first) {
        val all = PlusStep.entries
        val place = first?.let { PlusStep.of(it).ordinal } ?: 0
        all.drop(place) + all.take(place)
    }
    val reduce = rememberReduceMotion()
    // Секунды истории; касание переводит их на начало шага.
    val elapsed = remember { mutableFloatStateOf(0f) }
    var paused by remember { mutableStateOf(false) }
    var finaleShown by remember { mutableStateOf(false) }
    val finale by rememberUpdatedState(onFinale)
    LaunchedEffect(reduce) {
        if (reduce) return@LaunchedEffect
        var before = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                if (!paused) elapsed.floatValue += (now - before) / 1_000_000_000f
                before = now
            }
            if (!finaleShown && elapsed.floatValue >= steps.size * LENGTH - 0.55f) {
                finaleShown = true
                finale()
            }
        }
    }
    val place by remember(steps) {
        derivedStateOf { if (reduce) steps.size else min(steps.size, (elapsed.floatValue / LENGTH).toInt()) }
    }
    // Секунды с начала нынешнего шага.
    val local: () -> Float = { if (reduce) 10f else elapsed.floatValue - place * LENGTH }

    val opens = stringResource(R.string.plus_story_label)
    val items = steps.map { stringResource(R.string.plus_story_item, stringResource(it.title), stringResource(it.free), stringResource(it.plus)) }
    val label = "$opens ${items.joinToString("; ")}"
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, 1f), LocalContentColor provides Color.White) {
        BoxWithConstraints(
            modifier.fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .pointerInput(reduce, steps) {
                    if (reduce) return@pointerInput
                    var pressedAt = 0L
                    detectTapGestures(
                        onPress = {
                            pressedAt = System.currentTimeMillis()
                            paused = true
                            tryAwaitRelease()
                            paused = false
                        },
                        onTap = {
                            // Отпускание после удержания — не касание.
                            if (System.currentTimeMillis() - pressedAt <= 300) {
                                val next = if (place == steps.size) 0 else place + 1
                                elapsed.floatValue = next * LENGTH
                                finaleShown = false
                            }
                        },
                    )
                }
                .clearAndSetSemantics { contentDescription = label },
        ) {
            val width = maxWidth
            val height = maxHeight
            Backdrop(steps, place, local, clock = { if (reduce) 0f else elapsed.floatValue })
            Column(
                Modifier.fillMaxSize().padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Progress(steps.size) { if (reduce) steps.size.toFloat() else elapsed.floatValue / LENGTH }
                if (place < steps.size) {
                    androidx.compose.runtime.key(place) { Page(steps[place], local, width, height, Modifier.weight(1f)) }
                } else {
                    Summary(steps, local, width, height)
                }
            }
            if (place == steps.size && !reduce) WaveOfLight(local)
        }
    }
}

@Composable
private fun Progress(count: Int, done: () -> Float) {
    Canvas(Modifier.fillMaxWidth().height(4.dp)) {
        val gap = 5.dp.toPx()
        val width = (size.width - gap * (count - 1)) / count
        val radius = androidx.compose.ui.geometry.CornerRadius(size.height / 2)
        for (i in 0 until count) {
            val at = Offset(i * (width + gap), 0f)
            drawRoundRect(Color.White.copy(alpha = 0.22f), at, androidx.compose.ui.geometry.Size(width, size.height), radius)
            val part = (done() - i).coerceIn(0f, 1f)
            if (part > 0f) drawRoundRect(Color.White, at, androidx.compose.ui.geometry.Size(width * part, size.height), radius)
        }
    }
}

/** Медленные волны света в цветах шага; цвета следующего втекают. */
@Composable
private fun Backdrop(steps: List<PlusStep>, place: Int, local: () -> Float, clock: () -> Float) {
    Canvas(Modifier.fillMaxSize()) {
        val t = local()
        fun pair(i: Int): Pair<Color, Color> {
            if (i < 0) return plusTag(steps[0].a) to plusTag(steps[0].b)
            if (i >= steps.size) return plusTag(6) to plusTag(3)
            // Шаг про цвета пробует их на всей карточке.
            if (steps[i] == PlusStep.Theme && i == place) return triedColor(t).let { it to it }
            return plusTag(steps[i].a) to plusTag(steps[i].b)
        }
        val mix = Motion.ease(t, 0f, 0.7f)
        val a = lerp(pair(place - 1).first, pair(place).first, mix)
        val b = lerp(pair(place - 1).second, pair(place).second, mix)
        val deep = lerp(a, Color.Black, 0.62f)
        val dark = lerp(b, Color.Black, 0.5f)
        val now = clock()
        val x = 0.5f + 0.22f * sin(now * 0.9f)
        val y = 0.42f + 0.16f * cos(now * 0.7f)
        drawRect(deep)
        fun light(color: Color, at: Offset, radius: Float) {
            drawCircle(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), at, radius), radius, at)
        }
        val reach = max(size.width, size.height)
        light(dark, Offset(size.width * 0.5f, 0f), reach * 0.42f)
        light(dark, Offset(size.width, size.height), reach * 0.45f)
        light(lerp(b, Color.Black, 0.3f), Offset(size.width, size.height * 0.5f), reach * 0.48f)
        light(lerp(a, Color.Black, 0.08f), Offset(size.width * x, size.height * y), reach * 0.55f)
    }
}

@Composable
private fun Page(step: PlusStep, t: () -> Float, width: Dp, height: Dp, modifier: Modifier) {
    // Всё, кроме картинки, занимает около 164.
    val scale = max(0.5f, min(width.value / 318f, (height.value - 164f) / 246f))
    fun enter() = Motion.ease(t(), 0f, 0.5f)
    fun leave() = Motion.ease(t(), LENGTH - 0.3f, 0.3f)
    Column(
        modifier.fillMaxWidth().graphicsLayer {
            val blur = (9f * (1f - enter()) + 9f * leave()).dp.toPx()
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                renderEffect = if (blur > 0.5f) androidx.compose.ui.graphics.BlurEffect(blur, blur, androidx.compose.ui.graphics.TileMode.Decal) else null
            }
            alpha = enter() * (1f - leave())
        },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.requiredSize(300.dp, 246.dp).graphicsLayer {
                    val value = scale * (0.86f + 0.14f * enter() + 0.12f * leave())
                    scaleX = value
                    scaleY = value
                },
                contentAlignment = Alignment.Center,
            ) { PlusPicture(step, t) }
        }
        Text(
            stringResource(step.title), Modifier.shrinkToFit().moved(y = { 16f * (1f - Motion.ease(t(), 0.15f, 0.5f)) }),
            fontSize = 21.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
        )
        Row(Modifier.shrinkToFit(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SceneText(
                stringResource(step.free), 15f,
                Modifier.drawWithContent {
                    drawContent()
                    val part = Motion.ease(t(), 0.9f, 0.35f)
                    if (part > 0f) {
                        drawLine(Color.White.copy(alpha = 0.8f), Offset(0f, size.height / 2), Offset(size.width * part, size.height / 2), 1.5.dp.toPx(), StrokeCap.Round)
                    }
                },
                color = Color.White.copy(alpha = 0.7f),
            )
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.fade { Motion.ease(t(), 1.05f, 0.3f) }.size(18.dp))
            Box(contentAlignment = Alignment.Center) {
                Sparks({ t() - 1.2f }, 16, 85f, Modifier.matchParentSize())
                Box(Modifier.popIn { Motion.pop(t(), 1.15f) }.background(Color.White, CircleShape).padding(horizontal = 14.dp, vertical = 7.dp)) {
                    SceneText(stringResource(step.plus), 15f, color = lerp(plusTag(step.a), Color.Black, 0.45f))
                }
            }
        }
    }
}

/** Всё вместе: яркие значки выпрыгивают из волны, между ними бежит свет. */
@Composable
private fun Summary(steps: List<PlusStep>, t: () -> Float, width: Dp, height: Dp) {
    val fieldW = width.value - 36f
    val fieldH = height.value - 36f - 16f - 58f
    val badge = min(92f, min(fieldH / 3f - 34f, fieldW / 3f - 18f))
    fun shown(y: Float) = SWEEP * (y + 40f) / (height.value + 80f)
    // Два, три и два в ряду.
    fun spot(i: Int): Offset {
        val row = if (i < 2) 0 else if (i < 5) 1 else 2
        val column = (if (i < 2) i else if (i < 5) i - 2 else i - 5) - (if (row == 1) 1f else 0.5f)
        return Offset(fieldW / 2f + column * fieldW / 3f, fieldH * (row + 0.5f) / 3f)
    }
    fun start(i: Int) = shown(100f + spot(i).y) + (i % 3) * 0.07f
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.height(58.dp).popIn { 0.6f + 0.4f * Motion.pop(t(), shown(40f)) }.fade { Motion.ease(t(), shown(40f), 0.35f) },
            contentAlignment = Alignment.Center,
        ) { Text(stringResource(R.string.plus_story_all), Modifier.shrinkToFit(), fontSize = 23.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
        Box(Modifier.size(fieldW.dp, fieldH.dp)) {
            Threads(steps.size, ::spot, t)
            steps.forEachIndexed { i, step ->
                val at = spot(i)
                fun out() = Motion.pop(t(), start(i), 0.75f)
                // Когда всё встало на место, каждый по очереди загорается.
                fun beat(): Float {
                    val since = t() - SWEEP - 0.9f - i * 0.28f
                    return if (since > 0f) max(0f, sin(since * 3.2f)) else 0f
                }
                val tint = plusTag(step.tint)
                val column = fieldW / 3f
                Column(
                    Modifier.offset((at.x - column / 2).dp, (at.y - (badge + 26f) / 2).dp).width(column.dp)
                        .moved(
                            { Motion.sway(t(), 3f, 1.3f, i * 1.4f) },
                            { Motion.sway(t(), 4f, 1.6f, i * 0.9f) - 34f * (1f - min(1f, out())) },
                        )
                        .popIn { out() },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Sparks({ t() - start(i) - 0.1f }, 16, badge * 1.05f, Modifier.size(badge.dp))
                        Canvas(Modifier.size(badge.dp)) {
                            val glow = (badge / 2 + 10f + 12f * beat()).dp.toPx()
                            drawCircle(
                                Brush.radialGradient(0.55f to tint.copy(alpha = 0.5f + 0.5f * beat()), 1f to tint.copy(alpha = 0f), center = center, radius = glow),
                                glow, center,
                            )
                        }
                        SceneBadge(
                            IconCatalog.vector(step.icon), tint, badge.dp,
                            Modifier.graphicsLayer {
                                val value = 1f + 0.07f * beat()
                                scaleX = value
                                scaleY = value
                                rotationZ = -50f * (1f - min(1f, out()))
                            },
                        )
                        Canvas(Modifier.size(badge.dp)) {
                            val value = 1f + 0.07f * beat()
                            drawCircle(Color.White.copy(alpha = 0.35f + 0.5f * beat()), size.width / 2 * value - 0.75.dp.toPx(), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
                        }
                    }
                    SceneText(stringResource(step.word), 14f, weight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Нити от среднего значка к остальным, по каждой бежит искра. */
@Composable
private fun Threads(count: Int, spot: (Int) -> Offset, t: () -> Float) {
    Canvas(Modifier.fillMaxSize()) {
        val start = SWEEP + 0.1f
        val drawn = Motion.ease(t(), start, 0.8f)
        if (drawn <= 0f) return@Canvas
        val middle = spot(3)
        for (i in 0 until count) {
            if (i == 3) continue
            val end = spot(i)
            fun along(part: Float) = Offset(
                (middle.x + (end.x - middle.x) * part).dp.toPx(),
                (middle.y - 12f + (end.y - middle.y) * part).dp.toPx(),
            )
            drawLine(
                Color.White.copy(alpha = 0.28f), along(0f), along(drawn), 2.dp.toPx(), StrokeCap.Round,
                PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 7.dp.toPx())),
            )
            if (t() <= start + 0.8f) continue
            val run = ((t() - start) * 0.55f + i * 0.17f) % 1f
            val light = sin(run * PI.toFloat()).coerceIn(0f, 1f)
            val at = along(run)
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = light * 0.8f), Color.Transparent), at, 9.dp.toPx()), 9.dp.toPx(), at)
            drawCircle(Color.White.copy(alpha = light), 3.5.dp.toPx(), at)
        }
    }
}

/** Гребень света, один раз прокатывающийся по карточке. */
@Composable
private fun WaveOfLight(t: () -> Float) {
    val band = remember { Path() }
    Canvas(Modifier.fillMaxSize()) {
        val now = t()
        if (now >= SWEEP + 0.3f) return@Canvas
        val height = size.height / density
        val front = -40f + (height + 80f) * now / SWEEP
        for ((depth, light) in listOf(150f to 0.16f, 80f to 0.24f, 26f to 0.5f)) {
            fun edge(x: Float) = front + 15f * sin(x / 58f + now * 5f) + 7f * sin(x / 27f - now * 4f)
            val width = size.width / density
            band.reset()
            band.moveTo(0f, edge(0f).dp.toPx())
            var x = 0f
            while (x <= width + 6f) {
                band.lineTo(x.dp.toPx(), edge(x).dp.toPx())
                x += 6f
            }
            band.lineTo((width + 6f).dp.toPx(), (front - depth - 30f).dp.toPx())
            band.lineTo(0f, (front - depth - 30f).dp.toPx())
            band.close()
            drawPath(
                band,
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = light)), (front - depth).dp.toPx(), (front + 12f).dp.toPx()),
                blendMode = BlendMode.Plus,
            )
        }
    }
}

/** Вспышка света, разлетающаяся и чуть опадающая; [t] — секунды с вспышки. */
@Composable
internal fun Sparks(t: () -> Float, count: Int, reach: Float, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val now = t()
        if (now <= 0f || now >= 1.6f) return@Canvas
        for (i in 0 until count) {
            // Разброс каждый раз один и тот же, без хранимой случайности.
            val turn = i * 2.399963f
            val far = 0.45f + 0.55f * abs(sin(i * 12.9898f))
            val out = Motion.ease(now, 0f, 1.1f) * reach * far
            val side = (1f - now / 1.6f) * (3f + 5f * abs(cos(i * 4.1f)))
            val at = center + Offset((cos(turn) * out).dp.toPx(), (sin(turn) * out * 0.8f + 26f * now * now).dp.toPx())
            val color = if (i % 3 == 0) Color.White else lerp(plusTag(intArrayOf(1, 2, 6, 7, 4)[i % 5]), Color.White, 0.45f)
            drawCircle(color.copy(alpha = 1f - now / 1.6f), side.dp.toPx() / 2, at)
        }
    }
}

@Composable
internal fun plusTitleStyle(size: Float): TextStyle =
    LocalTextStyle.current.copy(fontSize = size.sp, lineHeight = (size * 1.36f).sp, fontWeight = FontWeight.Bold)

/** «Hamyon Плюс»: при смене [wave] по буквам пробегает волна света. */
@Composable
internal fun PlusTitle(size: Float, wave: Int, modifier: Modifier = Modifier) {
    val text = stringResource(R.string.plus_title)
    val ink = LocalContentColor.current
    val style = plusTitleStyle(size)
    val measurer = rememberTextMeasurer()
    val place = remember { Animatable(1f) }
    var seen by remember { mutableStateOf(wave) }
    LaunchedEffect(wave) {
        if (wave == seen) return@LaunchedEffect
        seen = wave
        if (wave == 0) return@LaunchedEffect
        place.snapTo(0f)
        place.animateTo(1f, tween(950, easing = LinearEasing))
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val letters = remember(text, style) { text.map { measurer.measure(it.toString(), style) } }
    Text(
        text,
        modifier.drawWithContent {
            val whole = layout
            if (place.value >= 1f || whole == null) {
                drawContent()
                return@drawWithContent
            }
            val width = max(1f, whole.size.width.toFloat())
            text.indices.forEach { i ->
                val box = whole.getBoundingBox(i)
                // Гребень начинается перед первой буквой и уходит за последней.
                val far = (box.center.x / width - (place.value * 1.7f - 0.35f)) / 0.3f
                val high = if (abs(far) < 1f) cos(far * PI.toFloat() / 2f).pow(2) else 0f
                val lift = 9.dp.toPx() * high
                withTransform({
                    translate(0f, -lift)
                    scale(1f + 0.14f * high, 1f + 0.14f * high, Offset(box.center.x, box.bottom))
                }) {
                    drawText(letters[i], ink, Offset(box.left, box.top))
                    if (high > 0f) {
                        val light = waveColor(box.center.x / width)
                        drawText(
                            letters[i], light.copy(alpha = high), Offset(box.left, box.top),
                            shadow = Shadow(plusTag(6).copy(alpha = 0.7f * high), Offset.Zero, 7.dp.toPx() * high + 0.1f),
                        )
                    }
                }
            }
        },
        style = style, maxLines = 1, softWrap = false, onTextLayout = { layout = it },
    )
}

private fun waveColor(part: Float): Color =
    if (part < 0.5f) lerp(plusTag(6), plusTag(2), part * 2f) else lerp(plusTag(2), plusTag(3), part * 2f - 1f)
