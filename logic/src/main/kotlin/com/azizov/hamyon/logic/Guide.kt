package com.azizov.hamyon.logic

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Гид из частей: у каждого главного экрана своя, показывается при первом его открытии. */
enum class GuideTour {
    Home, Records, Statistics, Plans;

    /** Экран, где часть начинается. */
    val place: GuidePlace
        get() = when (this) {
            Home -> GuidePlace.Home
            Records -> GuidePlace.Records
            Statistics -> GuidePlace.Statistics
            Plans -> GuidePlace.Plans
        }

    val steps: List<GuideStep> get() = GuideStep.entries.filter { it.tour == this }

    /** Сначала время осмотреться. */
    val delaySeconds: Int get() = if (this == Home) 3 else 2
}

/** Экраны, которые знает гид: первые экраны вкладок и один внутри планов. */
enum class GuidePlace { Home, Records, Statistics, Plans, Budgets }

enum class GuideStep {
    /** Наличный счёт уже есть. */
    Cash,
    /** Завести ещё один. */
    Account,
    /** Наличные начинаются с нуля: спросить, сколько там на самом деле. */
    Balance,
    /** Графики вверху листаются вбок. */
    Carousel,
    /** Потянуть главную вниз — новая запись. */
    Pull,
    /** Удержание «+»: на экране о нём ничего не говорит. */
    Hold,
    /** Кнопка внизу главной. */
    Setup,
    ToRecords,
    Calendar, Days, ToStatistics,
    /** Каждая страница статистики открывается, и о ней рассказывают. */
    BalancePage, SpendingPage, FlowPage, ReportPage, Period, ToPlans,
    /** Все плитки планов сразу, затем вход в бюджеты и жест там. */
    Sections, OpenBudgets, SectionPull;

    val tour: GuideTour
        get() = when (this) {
            Cash, Account, Balance, Carousel, Pull, Hold, Setup, ToRecords -> GuideTour.Home
            Calendar, Days, ToStatistics -> GuideTour.Records
            BalancePage, SpendingPage, FlowPage, ReportPage, Period, ToPlans -> GuideTour.Statistics
            Sections, OpenBudgets, SectionPull -> GuideTour.Plans
        }

    /** Жест работает только внутри раздела, поэтому этот шаг показывают там. */
    val place: GuidePlace get() = if (this == SectionPull) GuidePlace.Budgets else tour.place

    /** Часть, к которой ведёт этот шаг (по вкладке). */
    val leadsTo: GuideTour?
        get() = when (this) {
            ToRecords -> GuideTour.Records
            ToStatistics -> GuideTour.Statistics
            ToPlans -> GuideTour.Plans
            else -> null
        }
}

/** Заметки, что показываются один раз, когда появилось то, о чём они. */
enum class GuideTip {
    Records, Frequent, Planned, Backup;

    /** Заметка ждёт, пока гид её экрана не закончится. */
    val tour: GuideTour
        get() = when (this) {
            Records -> GuideTour.Records
            Frequent, Backup -> GuideTour.Home
            Planned -> GuideTour.Plans
        }

    companion object {
        /** Записей достаточно, чтобы их потеря задела. */
        const val RECORDS_FOR_BACKUP = 20
    }
}

/** Где гид помнит оставшееся: имена [GuideTour] и [GuideTip] в настройках устройства, вне книги. */
interface GuideStorage {
    fun tours(): List<String>
    fun tips(): List<String>
    fun save(tours: List<String>, tips: List<String>)
}

data class GuideState(
    val step: GuideStep? = null,
    /** Шаги показываемой части без тех, что здесь не имеют смысла. */
    val steps: List<GuideStep> = emptyList(),
    /** Части, что ещё предстоят. */
    val pending: Set<GuideTour> = emptySet(),
    /** Заметки, что ещё предстоят. */
    val tips: Set<GuideTip> = emptySet(),
    /** Известные экраны, поверх которых ничего не открыто; значение — метка построенного экрана. */
    val places: Map<GuidePlace, Any> = emptyMap(),
)

/**
 * На чём пользователь в гиде. Получает его только новый: те, кто пользовался приложением раньше или пришёл
 * с копией, дорогу знают. `allowed = false` выключает его, `forced` показывает весь (для проверок).
 */
class Guide(private val storage: GuideStorage, private val allowed: Boolean = true, private val forced: Boolean = false) {
    private val flow = MutableStateFlow(GuideState())
    val state: StateFlow<GuideState> = flow.asStateFlow()
    val step: GuideStep? get() = flow.value.step

    /** Гид попросили из настроек: приходит сразу. */
    var hurried = false
        private set

    init {
        reload()
    }

    /** Читает сохранённое заново (настройки с диска читаются не сразу). Часть, закрытая на середине, начнётся снова. */
    fun reload() {
        flow.value = flow.value.copy(
            step = null,
            pending = when {
                !allowed -> emptySet()
                forced -> GuideTour.entries.toSet()
                else -> storage.tours().mapNotNull { name -> GuideTour.entries.firstOrNull { it.name == name } }.toSet()
            },
            tips = when {
                !allowed -> emptySet()
                forced -> GuideTip.entries.toSet()
                else -> storage.tips().mapNotNull { name -> GuideTip.entries.firstOrNull { it.name == name } }.toSet()
            },
        )
    }

    /** Показать все части, каждую на своём экране. */
    fun begin(hurried: Boolean = false) {
        flow.value = flow.value.copy(step = null, pending = GuideTour.entries.toSet(), tips = GuideTip.entries.toSet())
        this.hurried = hurried
        save()
    }

    fun start(tour: GuideTour, skipping: Set<GuideStep> = emptySet()) {
        if (tour !in flow.value.pending) return
        hurried = false
        val steps = tour.steps.filter { it !in skipping }
        flow.value = flow.value.copy(step = steps.firstOrNull(), steps = steps)
        if (steps.isEmpty()) {
            flow.value = flow.value.copy(pending = flow.value.pending - tour)
            save()
        }
    }

    fun next() {
        val current = flow.value
        val step = current.step ?: return
        val index = current.steps.indexOf(step)
        if (index < 0) return
        if (index + 1 < current.steps.size) {
            flow.value = current.copy(step = current.steps[index + 1])
            return
        }
        flow.value = current.copy(step = null, pending = current.pending - step.tour)
        save()
    }

    /** Гидов больше нет ни на одном экране; заметки всё равно придут, каждая в своё время. */
    fun skipAll() {
        flow.value = flow.value.copy(step = null, pending = emptySet())
        save()
    }

    fun due(tip: GuideTip): Boolean = flow.value.let { tip in it.tips && it.step == null && tip.tour !in it.pending }

    fun dismiss(tip: GuideTip) {
        flow.value = flow.value.copy(tips = flow.value.tips - tip)
        save()
    }

    /** Всё стёрто: гид ждёт нового начала. */
    fun reset() {
        flow.value = flow.value.copy(step = null, pending = emptySet(), tips = emptySet())
        save()
    }

    /** Заново построенная вкладка появляется раньше, чем исчезает прежняя, отсюда метка. */
    fun appeared(place: GuidePlace, token: Any) {
        flow.value = flow.value.copy(places = flow.value.places + (place to token))
    }

    fun disappeared(place: GuidePlace, token: Any) {
        if (flow.value.places[place] != token) return
        flow.value = flow.value.copy(places = flow.value.places - place)
        // Ушли без жеста: часть окончена, иначе она висела бы невидимой.
        if (place == GuidePlace.Budgets) pulledInside()
    }

    fun isShown(place: GuidePlace): Boolean = place in flow.value.places

    /** Жест внутри раздела сделан. */
    fun pulledInside() {
        if (step == GuideStep.SectionPull) next()
    }

    private fun save() {
        storage.save(flow.value.pending.map { it.name }.sorted(), flow.value.tips.map { it.name }.sorted())
    }
}
