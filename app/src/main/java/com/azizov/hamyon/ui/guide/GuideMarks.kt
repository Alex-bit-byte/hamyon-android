package com.azizov.hamyon.ui.guide

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azizov.hamyon.logic.GuidePlace
import com.azizov.hamyon.logic.GuideStep
import com.azizov.hamyon.ui.LocalContainer
import kotlinx.coroutines.flow.map

/** Где на экране то, на что показывает гид (в пикселях от корня). Ключ — первый шаг метки. */
internal object GuideMarks {
    val frames = mutableStateMapOf<GuideStep, Rect>()
    private val placed = HashMap<GuideStep, LayoutCoordinates>()

    fun put(key: GuideStep, coordinates: LayoutCoordinates) {
        placed[key] = coordinates
        read(key, coordinates)
    }

    /** Мерит заново: сдвиг слоем (панель вкладок вернулась) разметку не трогает и сам о себе не сообщает. */
    fun refresh() = placed.forEach { (key, coordinates) -> read(key, coordinates) }

    fun clear() {
        placed.clear()
        frames.clear()
    }

    private fun read(key: GuideStep, coordinates: LayoutCoordinates) {
        if (!coordinates.isAttached) return
        val frame = Rect(coordinates.positionInRoot(), coordinates.size.toSize())
        if (frames[key] != frame) frames[key] = frame
    }
}

/** Идущий сейчас шаг гида; экраны по нему прокручивают к нужному и открывают показываемое. */
@Composable
fun guideStep(): GuideStep? {
    val guide = LocalContainer.current.guide
    val state by guide.state.collectAsStateWithLifecycle()
    return state.step
}

/** То, на что показывает гид. Меряется только во время этих шагов, прокрутка ничего не стоит. */
@Composable
fun Modifier.guideMark(vararg steps: GuideStep): Modifier {
    val guide = LocalContainer.current.guide
    val flow = remember(guide) { guide.state.map { it.step in steps } }
    val active by flow.collectAsStateWithLifecycle(guide.step in steps)
    val key = steps.firstOrNull() ?: return this
    return if (active) onGloballyPositioned { GuideMarks.put(key, it) } else this
}

/** Называет экран: то, что к нему относится, приходит, когда он на виду. */
@Composable
fun GuideScreen(place: GuidePlace) {
    val guide = LocalContainer.current.guide
    val token = remember { Any() }
    DisposableEffect(guide, place) {
        guide.appeared(place, token)
        onDispose { guide.disappeared(place, token) }
    }
}

/** Содержимое под гидом: пока он на экране, TalkBack читает только его карточку. */
@Composable
fun Modifier.underGuide(route: String?): Modifier =
    if (guideShown(route) != null) clearAndSetSemantics { } else this
