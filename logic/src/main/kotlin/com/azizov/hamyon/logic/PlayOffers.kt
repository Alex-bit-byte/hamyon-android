package com.azizov.hamyon.logic

/** Один срок цены в предложении Google Play: сколько стоит, сколько длится (ISO 8601) и сколько раз повторяется (0 — без конца). */
data class PricePhase(val micros: Long, val period: String, val cycles: Int)

/** Какое из предложений Google Play показывать. Play отдаёт только те, что положены этому аккаунту. */
object PlayOffers {
    /** Экран обещает месяц, поэтому пробный срок другой длины не объявляется (как `isFreeMonth` на iPhone). */
    fun isFreeMonth(phases: List<PricePhase>): Boolean {
        val first = phases.firstOrNull() ?: return false
        return phases.size == 2 && first.micros == 0L && first.period == "P1M" && first.cycles == 1 && phases[1].micros > 0
    }

    /** Из предложений одного срока: сначала с бесплатным месяцем, иначе обычная цена, у которой одна ступень. */
    fun <T> choose(offers: List<T>, phases: (T) -> List<PricePhase>): T? =
        offers.firstOrNull { isFreeMonth(phases(it)) } ?: offers.firstOrNull { phases(it).size == 1 }
}
