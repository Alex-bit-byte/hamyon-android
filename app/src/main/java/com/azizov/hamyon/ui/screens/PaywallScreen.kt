package com.azizov.hamyon.ui.screens

import com.azizov.hamyon.ui.format.IconCatalog
import com.azizov.hamyon.ui.components.AppBackground
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.BuildConfig
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.PlusFeature
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType

@Composable
fun featureTitle(feature: PlusFeature): String = stringResource(
    when (feature) {
        PlusFeature.Accounts -> R.string.feature_accounts
        PlusFeature.Budgets -> R.string.feature_budgets
        PlusFeature.Payments -> R.string.feature_payments
        PlusFeature.Goals -> R.string.feature_goals
        PlusFeature.Debts -> R.string.feature_debts
        PlusFeature.Loans -> R.string.feature_loans
        PlusFeature.Subcategories -> R.string.feature_subcategories
        PlusFeature.Theme -> R.string.feature_theme
        PlusFeature.Charts -> R.string.feature_charts
        PlusFeature.Overview -> R.string.feature_overview
        PlusFeature.AmountSearch -> R.string.feature_amount_search
        PlusFeature.Photos -> R.string.feature_photos
        PlusFeature.Csv -> R.string.feature_csv
        PlusFeature.SmartBudget -> R.string.feature_smart_budget
    },
)

@Composable
fun featureMessage(feature: PlusFeature): String {
    feature.freeLimit?.let { return stringResource(R.string.feature_limit_message, it) }
    return stringResource(
        when (feature) {
            PlusFeature.Subcategories -> R.string.feature_subcategories_message
            PlusFeature.Theme -> R.string.feature_theme_message
            PlusFeature.Charts -> R.string.feature_charts_message
            PlusFeature.Overview -> R.string.feature_overview_message
            PlusFeature.AmountSearch -> R.string.feature_amount_search_message
            PlusFeature.Photos -> R.string.feature_photos_message
            PlusFeature.SmartBudget -> R.string.feature_smart_budget_message
            else -> R.string.feature_csv_message
        },
    )
}

/** Значок возможности в шапке экрана подписки. */
private fun featureIcon(feature: PlusFeature): String = when (feature) {
    PlusFeature.Accounts -> "wallet.bifold.fill"
    PlusFeature.Budgets -> "gauge.with.dots.needle.33percent"
    PlusFeature.Payments -> "calendar.badge.clock"
    PlusFeature.Goals -> "flag.fill"
    PlusFeature.Debts -> "person.2.fill"
    PlusFeature.Loans -> "percent"
    PlusFeature.Subcategories -> "square.grid.2x2.fill"
    PlusFeature.Theme -> "paintpalette.fill"
    PlusFeature.Charts -> "chart.pie.fill"
    PlusFeature.Overview -> "calendar"
    PlusFeature.AmountSearch -> "magnifyingglass"
    PlusFeature.Photos -> "photo.on.rectangle"
    PlusFeature.Csv -> "tablecells"
    PlusFeature.SmartBudget -> "wand.and.stars"
}

/** Что открывает подписка и сколько стоит, с причиной, по которой экран показан. Оформление идёт через Google Play. */
@Composable
fun PaywallScreen(featureName: String, onBack: () -> Unit) {
    AppBackground {
        PaywallContent(
            runCatching { PlusFeature.valueOf(featureName) }.getOrNull(),
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing), onBack,
        )
    }
}

/** Тот же экран для вступления, где он открывается шторкой. [feature] — null, если открыт без повода. */
@Composable
internal fun PaywallContent(feature: PlusFeature?, modifier: Modifier = Modifier, onClose: () -> Unit) {
    val container = LocalContainer.current
    val settings by settingsState()
    val c = HamyonTheme.colors
    val note = MaterialTheme.colorScheme.onSurfaceVariant
    var wave by remember { mutableIntStateOf(0) }
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(52.dp).background(c.accent.copy(alpha = 0.16f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(IconCatalog.vector(feature?.let(::featureIcon) ?: "star.fill"), contentDescription = null, tint = c.accent, modifier = Modifier.size(28.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        PlusTitle(22f, wave)
                        if (feature != null) Text(featureTitle(feature), fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold)
                    }
                }
                Text(feature?.let { featureMessage(it) } ?: stringResource(R.string.intro_8_text), color = note)
            }
            PlusStory(Modifier.height(PLUS_STORY_HEIGHT), first = feature) { wave++ }
            PlusOffers(onBought = onClose)
            Text(stringResource(R.string.plus_free_note), fontSize = HamyonType.Label, lineHeight = 18.sp, color = note)
            if (BuildConfig.DEBUG && !container.entitlements.isPlus) {
                OutlinedButton(onClick = { container.settings.update { it.copy(debugPlus = true) }; onClose() }, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.plus_debug_enable))
                }
            }
            TextButton(onClick = onClose, Modifier.fillMaxWidth()) {
                Text(stringResource(if (settings.plusPurchased) R.string.plus_done else R.string.plus_not_now), color = c.accent)
            }
        }
    }
}
