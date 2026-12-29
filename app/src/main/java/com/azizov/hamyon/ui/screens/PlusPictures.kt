package com.azizov.hamyon.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Euro
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Language
import com.azizov.hamyon.ui.format.IconCatalog
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Картинка одного улучшения на поле 300×246; рисуется от секунд с появления. */
@Composable
internal fun PlusPicture(step: PlusStep, t: () -> Float) {
    when (step) {
        PlusStep.Accounts -> Accounts(t)
        PlusStep.Plans -> Plans(t)
        PlusStep.Charts -> Charts(t)
        PlusStep.SmartBudget -> SmartBudget(t)
        PlusStep.Theme -> Theme(t)
        PlusStep.Photos -> Photos(t)
        PlusStep.Records -> Records(t)
    }
}

private fun icon(name: String) = IconCatalog.vector(name)

/** Мягкий дышащий свет за картинкой. */
@Composable
private fun Halo(side: Float, t: () -> Float) {
    Canvas(Modifier.fillMaxSize()) {
        val radius = side.dp.toPx() / 2 * (1.05f + Motion.sway(t(), 0.08f, 2f))
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.3f), Color.Transparent), center, radius), radius, center)
    }
}

/** Полоса света, один раз пересекающая поверхность. */
private fun Modifier.shine(t: () -> Float, start: Float): Modifier = drawWithContent {
    drawContent()
    val at = size.width * (-1f + 2.6f * Motion.ease(t(), start, 1.2f))
    val width = size.width * 0.5f
    val height = size.height * 1.6f
    val top = -size.height * 0.3f
    if (at + width < -size.width * 0.3f || at > size.width * 1.3f) return@drawWithContent
    rotate(22f, Offset(at + width / 2, top + height / 2)) {
        drawRect(
            Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent), at, at + width),
            Offset(at, top), Size(width, height),
        )
    }
}

/** Три карты в руке, потом веер раскрывается всё шире. */
@Composable
private fun Accounts(t: () -> Float) {
    fun open() = Motion.ease(t(), 0.9f, 1.1f)
    val icons = listOf(icon("lock.fill"), icon("banknote.fill"), icon("wallet.bifold.fill"), icon("creditcard.fill"), icon("building.columns.fill"), Icons.Rounded.AttachMoney, Icons.Rounded.Euro)
    Halo(230f, t)
    Box(
        Modifier.fillMaxSize().graphicsLayer {
            // Раскрытый веер шире картинки.
            val scale = 1f - 0.13f * open()
            scaleX = scale
            scaleY = scale
            val turn = Motion.sway(t(), 9f, 1.6f)
            rotationY = turn
            rotationX = turn * 0.3f
        },
        contentAlignment = Alignment.Center,
    ) {
        intArrayOf(5, 1, 6, 2, 3, 7, 4).forEachIndexed { i, colorIndex ->
            val from = i - 3f
            val first = kotlin.math.abs(from) <= 1f
            val color = plusTag(colorIndex)
            val shape = RoundedCornerShape(16.dp)
            fun shown() = if (first) Motion.pop(t(), 0.1f + i * 0.07f) else Motion.ease(t(), 0.85f, 0.3f)
            Box(
                Modifier.moved(y = { 14f })
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1.35f)
                        rotationZ = from * (if (first) 11f + 3f * open() else 14f * open()) + Motion.sway(t(), 1.5f, shift = from * 0.4f)
                    }
                    .popIn { shown() }
                    .size(96.dp, 148.dp)
                    .shadow(8.dp, shape)
                    .background(Brush.linearGradient(listOf(lerp(color, Color.White, 0.35f), color, lerp(color, Color.Black, 0.2f))))
                    .shine(t, 0.6f + i * 0.1f)
                    .border(1.dp, Color.White.copy(alpha = 0.35f), shape),
            ) { Icon(icons[i], null, tint = Color.White, modifier = Modifier.padding(11.dp).size(21.dp)) }
        }
    }
}

/** По знаку бесконечности бежит свет, планы парят вокруг. */
@Composable
private fun Plans(t: () -> Float) {
    Halo(250f, t)
    val path = remember { Path() }
    val part = remember { Path() }
    val measure = remember { PathMeasure() }
    Canvas(Modifier.size(170.dp, 76.dp)) {
        path.reset()
        for (i in 0..120) {
            val a = i / 120f * 2f * PI.toFloat() + PI.toFloat() / 2f
            val d = 1f + sin(a) * sin(a)
            val x = size.width / 2 + size.width / 2 * cos(a) / d
            val y = size.height / 2 + size.height * 1.4f * sin(a) * cos(a) / d
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        measure.setPath(path, false)
        val length = measure.length
        val drawn = Motion.ease(t(), 0.5f, 1.3f)
        fun trim(from: Float, to: Float, color: Color, width: Float) {
            if (to <= from) return
            part.reset()
            measure.getSegment(from * length, to * length, part, true)
            drawPath(part, color, style = Stroke(width, cap = StrokeCap.Round))
        }
        for ((extra, light) in listOf(20f to 0.08f, 10f to 0.16f)) trim(0f, drawn, Color.White.copy(alpha = light), (13f + extra).dp.toPx())
        trim(0f, drawn, Color.White.copy(alpha = 0.9f), 13.dp.toPx())
        val run = (t() * 0.45f) % 1f
        trim(run, min(1f, run + 0.12f), plusTag(7).copy(alpha = Motion.ease(t(), 1.7f, 0.4f)), 6.dp.toPx())
    }
    listOf(
        Orbiting("gauge.with.dots.needle.33percent", 0, -112f, -72f), Orbiting("calendar.badge.clock", 2, 0f, -98f),
        Orbiting("flag.fill", 1, 112f, -72f), Orbiting("person.2.fill", 4, -62f, 90f), Orbiting("percent", 5, 62f, 90f),
    ).forEachIndexed { i, item ->
        fun out() = Motion.pop(t(), 0.15f + i * 0.12f, 0.7f)
        SceneBadge(
            icon(item.icon), plusTag(item.color), 58.dp,
            Modifier.moved(
                { item.x * out() + Motion.sway(t(), 4f, shift = i * 1.7f) },
                { item.y * out() + Motion.sway(t(), 6f, 1.8f, i.toFloat()) },
            ).popIn { out() }.border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
        )
    }
}

private class Orbiting(val icon: String, val color: Int, val x: Float, val y: Float)

/** Один месяц, потом поднимается год и по нему бежит светящаяся линия. */
@Composable
private fun Charts(t: () -> Float) {
    val values = floatArrayOf(0.3f, 0.46f, 0.38f, 0.6f, 0.45f, 0.72f, 0.55f, 0.48f, 0.7f, 0.6f, 0.85f, 1f)
    // Буквы месяцев на языке приложения.
    val letters = remember(Language.current) {
        Month.entries.map { it.getDisplayName(TextStyle.NARROW_STANDALONE, Locale(Language.current.code)).uppercase() }
    }
    val line = remember { Path() }
    val part = remember { Path() }
    val measure = remember { PathMeasure() }
    Box(
        Modifier.size(288.dp, 246.dp).graphicsLayer { rotationY = Motion.sway(t(), 8f, 1.3f) },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Halo(250f, t)
        Canvas(Modifier.size(288.dp, 212.dp)) {
            val step = 24.dp.toPx()
            val high = 170f
            values.forEachIndexed { i, value ->
                val grown = if (i == 11) Motion.pop(t(), 0.15f) else Motion.pop(t(), 0.7f + (10 - i) * 0.06f)
                val height = max(0f, high * value * grown).dp.toPx()
                val top = size.height - 20.dp.toPx() - height
                val color = plusTag(intArrayOf(2, 3, 7)[i / 4])
                if (height > 0f) {
                    drawRoundRect(
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.95f), lerp(color, Color.White, 0.25f).copy(alpha = 0.55f)), top, top + height),
                        Offset(i * step + 3.5.dp.toPx(), top), Size(17.dp.toPx(), height), CornerRadius(7.dp.toPx()),
                    )
                }
            }
            line.reset()
            var before = Offset.Zero
            values.forEachIndexed { i, value ->
                val point = Offset(step * (i + 0.5f), (high + 22f - high * value - 16f).dp.toPx())
                if (i == 0) line.moveTo(point.x, point.y) else {
                    val middle = (before.x + point.x) / 2
                    line.cubicTo(middle, before.y, middle, point.y, point.x, point.y)
                }
                before = point
            }
            val drawn = Motion.ease(t(), 1.3f, 1.3f)
            measure.setPath(line, false)
            val length = measure.length * max(0.001f, drawn)
            part.reset()
            measure.getSegment(0f, length, part, true)
            val glow = lerp(plusTag(1), Color.White, 0.3f)
            drawPath(part, plusTag(1).copy(alpha = 0.35f), style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
            drawPath(part, glow, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            if (drawn > 0.01f) {
                val end = measure.getPosition(length)
                drawCircle(Brush.radialGradient(listOf(Color.White, Color.Transparent), end, 14.dp.toPx()), 14.dp.toPx(), end)
                drawCircle(Color.White, 6.dp.toPx(), end)
            }
        }
        Row(Modifier.width(288.dp).height(14.dp)) {
            letters.forEach {
                Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) { SceneText(it, 11f, color = Color.White.copy(alpha = 0.7f)) }
            }
        }
    }
}

private class Limited(val icon: String, val color: Int, val value: Float)

/** Палочка летит вниз по строкам и оставляет на каждой лимит. */
@Composable
private fun SmartBudget(t: () -> Float) {
    val rows = listOf(Limited("cart.fill", 1, 0.72f), Limited("car.side.fill", 2, 0.5f), Limited("cup.and.saucer.fill", 5, 0.38f), Limited("gift.fill", 3, 0.24f))
    fun path() = Motion.ease(t(), 0.8f, 1.7f) * 3f
    fun limit(at: Float): Float {
        val i = at.toInt().coerceIn(0, 2)
        val part = at - i
        return 180f * ((rows[i].value + 0.1f) * (1f - part) + (rows[i + 1].value + 0.1f) * part)
    }
    Halo(250f, t)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        rows.forEachIndexed { i, row ->
            // Когда палочка проходит эту строку.
            val hit = 0.8f + 1.7f * (1f - Math.cbrt((1f - i / 3f).toDouble()).toFloat()) * (if (i == 3) 0.75f else 1f)
            Row(
                Modifier.height(42.dp).fade { Motion.ease(t(), i * 0.08f, 0.3f) },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SceneBadge(icon(row.icon), plusTag(row.color), 42.dp)
                Box(Modifier.width(180.dp), contentAlignment = Alignment.CenterStart) {
                    Canvas(Modifier.size(180.dp, 18.dp)) {
                        val radius = CornerRadius(size.height / 2)
                        drawRoundRect(Color.White.copy(alpha = 0.16f), cornerRadius = radius)
                        val width = max(0f, size.width * row.value * Motion.ease(t(), 0.2f + i * 0.08f, 0.6f))
                        if (width > 0f) {
                            drawRoundRect(Brush.horizontalGradient(listOf(plusTag(row.color), Color.White), 0f, width), size = Size(width, size.height), cornerRadius = radius)
                        }
                    }
                    Box(Modifier.moved(x = { 180f * (row.value + 0.1f) }).size(5.dp, 34.dp), contentAlignment = Alignment.Center) {
                        Sparks({ t() - hit }, 10, 34f, Modifier.size(5.dp, 34.dp))
                        Box(Modifier.popIn { Motion.pop(t(), hit) }.size(5.dp, 34.dp).shadow(8.dp, CircleShape, ambientColor = Color.White, spotColor = Color.White).background(Color.White, CircleShape))
                    }
                }
            }
        }
    }
    Icon(
        icon("wand.and.stars"), null, tint = Color.White,
        modifier = Modifier.graphicsLayer {
            translationX = (-62f + limit(path()) + 20f).dp.toPx()
            translationY = (-84f + path() * 56f - 14f).dp.toPx()
            rotationZ = Motion.sway(t(), 12f, 7f)
            alpha = Motion.ease(t(), 0.55f, 0.25f) * (1f - Motion.ease(t(), 2.5f, 0.4f))
        }.size(40.dp),
    )
}

private val tryColors = listOf(plusTag(6), plusTag(2), plusTag(3), plusTag(7), plusTag(1), Color.Black)

private fun triedPlace(t: Float): Int = min(tryColors.lastIndex, max(0, ((t - 0.8f) / 0.4f).toInt() + if (t < 0.8f) 0 else 1))

private fun triedSince(t: Float): Float = triedPlace(t).let { if (it == 0) 0f else t - 0.8f - (it - 1) * 0.4f }

/** Цвет, который примеряется сейчас (с переходом от прошлого). */
internal fun triedColor(t: Float): Color {
    val place = triedPlace(t)
    return lerp(tryColors[max(0, place - 1)], tryColors[place], Motion.ease(triedSince(t), 0f, 0.35f))
}

/** Телефон поворачивается на свету: каждый цвет заливает экран, чёрный последним. */
@Composable
private fun Theme(t: () -> Float) {
    val place by remember { derivedStateOf { triedPlace(t()) } }
    Halo(250f, t)
    tryColors.forEachIndexed { i, color ->
        fun out() = Motion.pop(t(), 0.2f + i * 0.07f, 0.7f)
        fun angle() = i / 6f * 2f * PI.toFloat() + t() * 0.5f
        val on = i == place
        Box(
            Modifier.moved({ cos(angle()) * 122f * out() }, { sin(angle()) * 96f * out() }).popIn { out() }
                .graphicsLayer {
                    val grow = FastOutSlowInEasing.transform((triedSince(t()) / 0.3f).coerceIn(0f, 1f))
                    val size = when (i) {
                        place -> 32f + 12f * grow
                        place - 1 -> 44f - 12f * grow
                        else -> 32f
                    }
                    scaleX = size / 44f
                    scaleY = size / 44f
                }
                .size(44.dp)
                .shadow(9.dp, CircleShape, ambientColor = color, spotColor = color)
                .background(color, CircleShape)
                .border(if (on) 3.dp else 1.5.dp, Color.White.copy(alpha = if (on) 1f else 0.5f), CircleShape),
        )
    }
    val shape = RoundedCornerShape(25.dp)
    Box(
        Modifier
            .graphicsLayer {
                val turn = Motion.sway(t(), 20f, 1.9f)
                rotationY = turn
                rotationX = turn * 0.15f
            }
            .popIn { Motion.pop(t(), 0f, 0.6f) }
            .size(112.dp, 204.dp)
            .shadow(16.dp, shape)
            .clip(shape)
            .drawWithContent {
                val now = t()
                val current = triedPlace(now)
                drawRect(tryColors[max(0, current - 1)])
                drawCircle(tryColors[current], 230.dp.toPx() * Motion.ease(triedSince(now), 0f, 0.4f), center + Offset(0f, 80.dp.toPx()))
                drawContent()
            }
            .shine(t, 0.5f)
            .border(3.dp, Color.White.copy(alpha = 0.85f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Box(Modifier.size(34.dp, 6.dp).background(Color.White.copy(alpha = 0.6f), CircleShape))
            Box(Modifier.size(66.dp, 13.dp).background(Color.White, CircleShape))
            repeat(3) {
                Row(
                    Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.17f), RoundedCornerShape(11.dp)).padding(7.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.size(20.dp).background(Color.White.copy(alpha = 0.9f), CircleShape))
                    Box(Modifier.weight(1f).height(8.dp).background(Color.White.copy(alpha = 0.45f), CircleShape))
                }
            }
        }
    }
}

private class Shot(val icon: String, val color: Int, val x: Float, val y: Float, val turn: Float)

/** Фото слетаются со всех сторон, а кольцо свободного места заполняется. */
@Composable
private fun Photos(t: () -> Float) {
    fun grown() = Motion.ease(t(), 0.8f, 1.5f)
    val megabytes by remember { derivedStateOf { (20f + 280f * grown()).roundToInt().toString() } }
    Halo(250f, t)
    Canvas(Modifier.size(146.dp)) {
        val share = (20f + 280f * grown()) / 300f
        drawCircle(Color.White.copy(alpha = 0.16f), style = Stroke(16.dp.toPx()))
        rotate(-90f) {
            val start = lerp(plusTag(1), Color.White, 0.5f)
            val brush = Brush.sweepGradient(0f to start, share to Color.White, min(1f, share + 0.01f) to Color.White, 1f to start)
            drawArc(Color.White.copy(alpha = 0.18f), 0f, share * 360f, false, style = Stroke(28.dp.toPx(), cap = StrokeCap.Round))
            drawArc(brush, 0f, share * 360f, false, style = Stroke(16.dp.toPx(), cap = StrokeCap.Round))
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((-4).dp)) {
        SceneText(megabytes, 42f, weight = FontWeight.Bold)
        SceneText(stringResource(R.string.plus_unit_mb), 15f, color = Color.White.copy(alpha = 0.75f))
    }
    listOf(
        Shot("doc.text.fill", 2, -112f, -72f, -12f), Shot("fork.knife", 5, 114f, -66f, 10f),
        Shot("photo.on.rectangle", 6, -116f, 58f, 9f), Shot("bag.fill", 7, 112f, 64f, -9f),
    ).forEachIndexed { i, shot ->
        fun landed() = Motion.ease(t(), if (i == 0) 0.1f else 0.8f + i * 0.24f, 0.7f)
        val color = plusTag(shot.color)
        Box(
            Modifier.graphicsLayer {
                val l = landed()
                translationX = (shot.x * (1f + 1.3f * (1f - l))).dp.toPx()
                translationY = (shot.y * (1f + 1.3f * (1f - l)) + Motion.sway(t(), 4f, shift = i * 1.3f)).dp.toPx()
                rotationZ = shot.turn + 120f * (1f - l)
                scaleX = 1f + 0.9f * (1f - l)
                scaleY = scaleX
                alpha = min(1f, l * 2f)
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
                .size(60.dp, 66.dp)
                .shadow(8.dp, RoundedCornerShape(14.dp))
                .background(Color.White, RoundedCornerShape(14.dp))
                .padding(5.dp)
                .background(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.45f), color)), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon(shot.icon), null, tint = Color.White, modifier = Modifier.size(26.dp)) }
    }
}

/** Три стеклянные плашки поворачиваются к вам одна за другой. */
@Composable
private fun Records(t: () -> Float) {
    val rows = listOf(
        Triple("square.grid.2x2.fill", stringResource(R.string.plus_shot_subcategory), 0),
        Triple("magnifyingglass", stringResource(R.string.plus_shot_amount), 2),
        Triple("tablecells", stringResource(R.string.plus_shot_csv), 1),
    )
    Halo(250f, t)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        rows.forEachIndexed { i, (symbol, text, color) ->
            val start = 0.15f + i * 0.45f
            fun turned() = Motion.pop(t(), start, 0.7f)
            val shape = RoundedCornerShape(20.dp)
            Row(
                Modifier.graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    rotationX = 80f * (1f - turned())
                    cameraDistance = 16f * density
                    translationX = Motion.sway(t(), 5f, shift = i * 1.2f).dp.toPx()
                    alpha = min(1f, turned() * 1.5f)
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                }
                    .size(278.dp, 64.dp)
                    .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.3f), Color.White.copy(alpha = 0.1f))), shape)
                    .border(1.dp, Color.White.copy(alpha = 0.35f), shape)
                    .padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp),
            ) {
                SceneBadge(icon(symbol), plusTag(color), 42.dp)
                Box(Modifier.weight(1f)) { SceneText(text, 16f, Modifier.shrinkToFit(), weight = FontWeight.Bold) }
                Box(contentAlignment = Alignment.Center) {
                    Sparks({ t() - start - 0.5f }, 12, 42f, Modifier.size(28.dp))
                    Icon(Icons.Rounded.CheckCircle, null, tint = Color.White, modifier = Modifier.popIn { Motion.pop(t(), start + 0.45f) }.size(28.dp))
                }
            }
        }
    }
}
