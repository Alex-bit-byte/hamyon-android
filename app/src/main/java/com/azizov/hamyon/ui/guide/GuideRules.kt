package com.azizov.hamyon.ui.guide

import androidx.compose.ui.geometry.Rect
import com.azizov.hamyon.logic.GuideStep
import com.azizov.hamyon.logic.GuideTour
import com.azizov.hamyon.ui.screens.StatsPage

// Правила гида без Compose: что пропустить, где окно и где карточка. Все размеры в dp.

/** Страница статистики, о которой рассказывает шаг. */
val GuideStep.statsPage: StatsPage?
    get() = when (this) {
        GuideStep.BalancePage -> StatsPage.Balance
        GuideStep.SpendingPage -> StatsPage.Spending
        GuideStep.FlowPage -> StatsPage.Flow
        GuideStep.ReportPage, GuideStep.Period -> StatsPage.Report
        else -> null
    }

/** Шаги, что не имеют смысла при этой книге и этих настройках. */
fun guideSkipped(
    /** Наличный счёт, заведённый приложением, так и стоит на нуле. */
    cashUntouched: Boolean,
    singleAccount: Boolean,
    pending: Set<GuideTour>,
    /** Карусель на главной есть, и в ней есть что листать. */
    turnsCharts: Boolean,
    screenReader: Boolean,
): Set<GuideStep> = buildSet {
    if (!cashUntouched) add(GuideStep.Balance)
    // К уже увиденной части не ведём.
    addAll(GuideStep.entries.filter { step -> step.leadsTo?.let { it !in pending } == true })
    // У кого счетов несколько, тот умеет их заводить.
    if (!singleAccount) add(GuideStep.Account)
    if (!turnsCharts) add(GuideStep.Carousel)
    // С TalkBack нет ни жеста «вниз», ни быстрых кнопок.
    if (screenReader) addAll(listOf(GuideStep.Pull, GuideStep.Hold, GuideStep.OpenBudgets, GuideStep.SectionPull))
}

/** Сколько карточка занимает внизу экрана под выбором страницы статистики. */
const val GUIDE_CARD_ROOM = 275f

/** Меньше этого места рядом с окном — карточка ложится поверх его нижнего края. */
const val GUIDE_MIN_ROOM = 280f

/**
 * Окно в затемнении по замерам [frames] (ключ — первый шаг метки). Null — окна нет: жест на всём экране
 * или элемент не найден.
 */
fun guideHole(step: GuideStep, frames: Map<GuideStep, Rect>, singleAccount: Boolean, screenHeight: Float): Rect? {
    fun of(key: GuideStep, by: Float) = frames[key]?.inflate(by)
    return when (step) {
        GuideStep.Cash -> if (singleAccount) of(GuideStep.Cash, 4f) else of(GuideStep.Balance, 8f)
        GuideStep.Account, GuideStep.Setup, GuideStep.OpenBudgets,
        GuideStep.ToRecords, GuideStep.ToStatistics, GuideStep.ToPlans,
        -> of(step, 4f)
        GuideStep.Balance, GuideStep.Carousel, GuideStep.Sections -> of(step, 8f)
        GuideStep.Pull, GuideStep.SectionPull -> null
        GuideStep.Hold, GuideStep.Period -> of(step, 6f)
        GuideStep.Calendar -> frames[step]?.let { Rect(it.center, 26f) }
        GuideStep.Days -> frames[step]?.let { Rect(it.left - 8, it.top - 4, it.right + 8, it.bottom + 4) }
        // Выбор страницы вместе со страницей под ним, до самой карточки.
        GuideStep.BalancePage, GuideStep.SpendingPage, GuideStep.FlowPage, GuideStep.ReportPage ->
            frames[GuideStep.BalancePage]?.let {
                Rect(it.left + 6, it.top, it.right - 6, it.top + maxOf(it.height, screenHeight - GUIDE_CARD_ROOM - it.top))
            }
    }
}

/** Скругление окна: у карточек 24, у кнопок 40 (не больше половины высоты). */
fun guideRadius(step: GuideStep): Float = when (step) {
    GuideStep.Cash, GuideStep.Balance, GuideStep.Account, GuideStep.Carousel, GuideStep.Setup, GuideStep.Days,
    GuideStep.Sections, GuideStep.OpenBudgets, GuideStep.BalancePage, GuideStep.SpendingPage, GuideStep.FlowPage,
    GuideStep.ReportPage, GuideStep.Period,
    -> 24f
    else -> 40f
}

/** Шаг-жест: тянуть можно весь экран. */
val GuideStep.pulling: Boolean get() = this == GuideStep.Pull || this == GuideStep.SectionPull

/** В окне работает сам экран: «+» удерживают, карусель листают по-настоящему. */
val GuideStep.passesThrough: Boolean get() = this == GuideStep.Hold || this == GuideStep.Carousel

enum class GuideCardSide { Center, Above, Below, Low }

/** Карточка встаёт туда, где места больше. [need] — сколько ей нужно: при крупном шрифте больше обычного. */
fun guideCardSide(step: GuideStep, hole: Rect?, screenHeight: Float, need: Float = GUIDE_MIN_ROOM): GuideCardSide {
    if (step.pulling) return GuideCardSide.Low
    if (hole == null) return GuideCardSide.Center
    val above = hole.top > screenHeight - hole.bottom
    val room = if (above) hole.top else screenHeight - hole.bottom
    return when {
        room < need -> GuideCardSide.Low
        above -> GuideCardSide.Above
        else -> GuideCardSide.Below
    }
}
