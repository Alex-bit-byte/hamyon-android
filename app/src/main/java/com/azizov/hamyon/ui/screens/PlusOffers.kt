package com.azizov.hamyon.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Language
import com.azizov.hamyon.system.BillingManager
import com.azizov.hamyon.system.Offer
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.components.PrimaryButton
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonShape
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Ссылки для магазина. Пока у сайта нет адреса, ссылки на условия и политику скрыты (как на iPhone). */
internal object LegalLinks {
    /** Адрес сайта из `site/` iPhone-проекта, например "https://example.com". */
    private val site: String? = null
    val terms: String? = page("terms")
    val privacy: String? = page("privacy")
    val support: String? = page("support")
    /** Имя канала без «@»: вписать, когда он появится. До этого строки в настройках нет. */
    private val channel: String? = null
    val telegram: String? = channel?.let { "https://t.me/$it" }
    const val SUBSCRIPTIONS = "https://play.google.com/store/account/subscriptions"

    private fun page(name: String): String? = site?.let { "$it/$name" }
}

/** Один вариант оплаты, как его показывает карточка. */
private class Plan(val offer: Offer, val yearly: Boolean, val micros: Long, val currency: String)

private fun plan(offer: Offer): Plan {
    val phase = offer.details.subscriptionOfferDetails.orEmpty().firstOrNull { it.offerToken == offer.token }
        ?.pricingPhases?.pricingPhaseList?.lastOrNull()
    val yearly = phase?.billingPeriod?.endsWith("Y") ?: offer.title.contains("year", true)
    return Plan(offer, yearly, phase?.priceAmountMicros ?: 0, phase?.priceCurrencyCode.orEmpty())
}

/** Насколько год дешевле двенадцати месяцев, в целых процентах. */
private fun yearSaving(year: Long, month: Long): Int? {
    val full = month * 12
    if (year <= 0 || full <= year) return null
    return ((full - year) * 100 / full).toInt().takeIf { it >= 1 }
}

private fun money(micros: Long, currency: String): String = runCatching {
    NumberFormat.getCurrencyInstance(Locale(Language.current.code)).apply { this.currency = Currency.getInstance(currency) }.format(micros / 1_000_000.0)
}.getOrDefault("")

/**
 * Цены, кнопка покупки и всё, что магазин просит показывать рядом (на iPhone `PlusOffers`).
 * Если подписка действует — вместо этого «Плюс подключён» и управление ею.
 */
@Composable
internal fun PlusOffers(onBought: () -> Unit) {
    val container = LocalContainer.current
    val settings by settingsState()
    val context = LocalContext.current
    val c = HamyonTheme.colors
    val offers by container.billing.offers.collectAsStateWithLifecycle()
    val message by container.billing.message.collectAsStateWithLifecycle()
    var attempt by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    var chosenYear by remember { mutableStateOf(true) }
    var restoring by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<Int?>(null) }
    // Сообщение прошлого раза при открытии не показывается.
    var seen by remember { mutableStateOf(container.billing.message.value) }
    val scope = rememberCoroutineScope()
    val bought = settings.plusPurchased
    val boughtBefore = remember { bought }

    LaunchedEffect(attempt) {
        failed = false
        container.billing.connect()
        // Play не сообщает, что цен не будет: ждём и предлагаем повторить.
        delay(6000)
        failed = true
    }
    LaunchedEffect(bought) { if (bought && !boughtBefore) onBought() }
    LaunchedEffect(message) {
        if (message != seen) {
            seen = message
            if (message != null) notice = R.string.plus_buy_failed
        }
    }

    fun open(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    fun restore() {
        restoring = true
        scope.launch {
            container.billing.connect()
            delay(2500)
            notice = when {
                container.settings.current.plusPurchased -> R.string.plus_restored
                container.billing.offers.value.isEmpty() -> R.string.plus_restore_offline
                else -> R.string.plus_restore_none
            }
            restoring = false
        }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val plans = offers.map(::plan).distinctBy { it.yearly }.sortedByDescending { it.yearly }
        when {
            bought -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = c.accent)
                    Text(stringResource(R.string.plus_on), color = c.accent, fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold)
                }
                LinkText(stringResource(R.string.plus_manage)) { open("${LegalLinks.SUBSCRIPTIONS}?sku=${BillingManager.PRODUCT_ID}&package=${context.packageName}") }
            }
            plans.isEmpty() && !failed -> Box(Modifier.fillMaxWidth().heightIn(min = 120.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.accent)
            }
            else -> {
                if (plans.isEmpty()) {
                    Text(stringResource(R.string.plus_prices_failed), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        stringResource(R.string.plus_retry), Modifier.clickable(role = Role.Button) { attempt++ }.padding(vertical = 4.dp),
                        color = c.accent, fontSize = HamyonType.Body,
                    )
                } else {
                    val year = plans.firstOrNull { it.yearly }
                    val month = plans.firstOrNull { !it.yearly }
                    val saving = if (year != null && month != null) yearSaving(year.micros, month.micros) else null
                    val chosen = plans.firstOrNull { it.yearly == chosenYear } ?: plans.first()
                    plans.forEach { item -> PlanCard(item, item === chosen, saving) { chosenYear = item.yearly } }
                    val free = chosen.offer.freeMonth
                    // Цена крупнее слов о бесплатном месяце: так же, как на iPhone.
                    PrimaryButton(
                        stringResource(R.string.plus_subscribe, chosen.offer.price, term(chosen.yearly)),
                        note = if (free) stringResource(R.string.plus_free_month) else null,
                    ) {
                        (context as? Activity)?.let { container.billing.launch(it, chosen.offer) }
                    }
                    Text(
                        if (free) stringResource(R.string.plus_free_month_terms, chosen.offer.price, term(chosen.yearly)) else stringResource(R.string.plus_renewal),
                        fontSize = HamyonType.Label, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Links(restoring, ::restore, ::open)
            }
        }
    }

    notice?.let { text ->
        AlertDialog(
            onDismissRequest = { notice = null },
            title = { Text(stringResource(R.string.plus_title)) },
            text = { Text(stringResource(text)) },
            confirmButton = { TextButton(onClick = { notice = null }) { Text(stringResource(R.string.plus_ok)) } },
        )
    }
}

@Composable
private fun term(yearly: Boolean): String = stringResource(if (yearly) R.string.plus_term_year else R.string.plus_term_month)

@Composable
private fun PlanCard(plan: Plan, on: Boolean, saving: Int?, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val note = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth()
            .background(c.card, HamyonShape.M)
            .border(2.dp, if (on) c.accent else androidx.compose.ui.graphics.Color.Transparent, HamyonShape.M)
            .selectable(on, role = Role.RadioButton, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(if (on) Glyphs.CheckedCircle else Glyphs.Circle, contentDescription = null, tint = if (on) c.accent else note, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(if (plan.yearly) R.string.plus_plan_year else R.string.plus_plan_month), fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold)
                if (plan.yearly && saving != null) {
                    Text(
                        stringResource(R.string.plus_saving, saving),
                        Modifier.background(c.accent.copy(alpha = 0.16f), androidx.compose.foundation.shape.CircleShape).padding(horizontal = 8.dp, vertical = 3.dp),
                        color = c.accent, fontSize = HamyonType.Caption, fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            if (plan.yearly && plan.micros > 0) {
                Text(stringResource(R.string.plus_per_month_about, money(plan.micros / 12, plan.currency)), fontSize = HamyonType.Label, color = note)
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(plan.offer.price, fontSize = HamyonType.Heading, fontWeight = FontWeight.Bold)
            Text(term(plan.yearly), fontSize = HamyonType.Label, color = note)
        }
    }
}

@Composable
private fun LinkText(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Text(
        text, Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(vertical = 6.dp),
        color = HamyonTheme.colors.accent, fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Links(restoring: Boolean, restore: () -> Unit, open: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LinkText(stringResource(R.string.plus_restore), enabled = !restoring, onClick = restore)
        LegalLinks.terms?.let { url -> LinkText(stringResource(R.string.plus_terms)) { open(url) } }
        LegalLinks.privacy?.let { url -> LinkText(stringResource(R.string.plus_privacy)) { open(url) } }
    }
}
