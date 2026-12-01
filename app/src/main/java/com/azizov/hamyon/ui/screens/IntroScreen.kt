package com.azizov.hamyon.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.BuildConfig
import com.azizov.hamyon.R
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.components.AppBackground
import com.azizov.hamyon.ui.components.BrandIcon
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.IconCatalog
import com.azizov.hamyon.ui.theme.HamyonTheme
import kotlinx.coroutines.launch

private class IntroPage(val symbol: String?, val tint: (Boolean) -> Color, val title: Int, val text: Int, val isOffer: Boolean = false)

/** Оттенки бирюзового для значков страниц, чтобы всё приветствие было в одной цветовой семье (как на iPhone). */
private fun shade(n: Int, dark: Boolean): Color = Color(0xFF000000 or when (n) {
    1 -> if (dark) 0x4FB8B6 else 0x2F9C9C
    2 -> if (dark) 0x4BA9C0 else 0x2B8FA6
    3 -> if (dark) 0x55BFA5 else 0x34A58C
    else -> if (dark) 0x45A0AE else 0x2A7F8C
}.toLong())

private val introPages = listOf(
    IntroPage(null, { dark -> shade(1, dark) }, R.string.intro_0_title, R.string.intro_0_text),
    IntroPage("creditcard.fill", { dark -> shade(2, dark) }, R.string.intro_1_title, R.string.intro_1_text),
    IntroPage("square.and.pencil", { dark -> shade(3, dark) }, R.string.intro_2_title, R.string.intro_2_text),
    IntroPage("chart.bar.fill", { dark -> shade(4, dark) }, R.string.intro_3_title, R.string.intro_3_text),
    IntroPage("calendar.badge.clock", { dark -> shade(1, dark) }, R.string.intro_4_title, R.string.intro_4_text),
    IntroPage("target", { dark -> shade(2, dark) }, R.string.intro_5_title, R.string.intro_5_text),
    IntroPage("chart.pie.fill", { dark -> shade(3, dark) }, R.string.intro_6_title, R.string.intro_6_text),
    IntroPage("lock.shield.fill", { dark -> shade(4, dark) }, R.string.intro_7_title, R.string.intro_7_text),
    IntroPage("sparkles", { dark -> shade(1, dark) }, R.string.intro_8_title, R.string.intro_8_text, isOffer = true),
)

/** Короткие приветственные страницы: показываются один раз, перед выбором валюты (на iPhone `IntroView`). */
@Composable
fun IntroScreen(onFinish: () -> Unit) {
    val container = LocalContainer.current
    val c = HamyonTheme.colors
    val pager = rememberPagerState { introPages.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == introPages.size - 1
    AppBackground {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onFinish, enabled = !last, modifier = Modifier.alpha(if (last) 0f else 1f)) {
                    Text(stringResource(R.string.intro_skip), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { index ->
                val page = introPages[index]
                if (page.isOffer) OfferPage(page) else SimplePage(page)
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 22.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                introPages.indices.forEach { i ->
                    val on = i == pager.currentPage
                    Box(
                        Modifier.padding(horizontal = 4.dp).height(7.dp).width(if (on) 20.dp else 7.dp)
                            .clip(CircleShape).background(if (on) c.accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)),
                    )
                }
            }
            if (BuildConfig.DEBUG && last) {
                TextButton(onClick = { container.settings.update { it.copy(debugPlus = true) }; onFinish() }, Modifier.align(Alignment.CenterHorizontally)) {
                    Text(stringResource(R.string.plus_debug_enable), color = c.accent, fontWeight = FontWeight.SemiBold)
                }
            }
            Button(
                onClick = { if (last) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 12.dp).heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.accentStrong, contentColor = Color.White),
            ) { Text(stringResource(if (last) R.string.intro_continue_free else R.string.intro_next), fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun IntroBadge(page: IntroPage, size: Int, icon: Int, radius: Int) {
    val tint = page.tint(HamyonTheme.colors.dark)
    val shape = RoundedCornerShape(radius.dp)
    Box(
        Modifier.size(size.dp)
            .shadow(14.dp, shape, ambientColor = tint.copy(alpha = 0.35f), spotColor = tint.copy(alpha = 0.35f))
            .clip(shape)
            .background(Brush.linearGradient(listOf(tint.copy(alpha = 0.95f), tint.copy(alpha = 0.62f)))),
        contentAlignment = Alignment.Center,
    ) { Icon(IconCatalog.vector(page.symbol ?: "sparkles"), contentDescription = null, tint = Color.White, modifier = Modifier.size(icon.dp)) }
}

@Composable
private fun SimplePage(page: IntroPage) {
    Column(Modifier.fillMaxSize().padding(horizontal = 32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (page.symbol != null) IntroBadge(page, 120, 54, 28) else BrandIcon(132.dp)
        Spacer(Modifier.height(26.dp))
        Text(stringResource(page.title), fontSize = 34.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(page.text), fontSize = 20.sp, lineHeight = 28.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(48.dp))
    }
}

@Composable
private fun OfferPage(page: IntroPage) {
    val benefits = listOf(
        Glyphs.Wallet to R.string.plus_benefit_accounts, Glyphs.Grid to R.string.plus_benefit_subcategories,
        Glyphs.Palette to R.string.plus_benefit_theme, Glyphs.Stats to R.string.plus_benefit_charts,
        Glyphs.Plans to R.string.plus_benefit_plans, Glyphs.Search to R.string.plus_benefit_search,
        Glyphs.Wand to R.string.plus_benefit_smart_budget,
        Glyphs.Photo to R.string.plus_benefit_photos, Glyphs.Table to R.string.plus_benefit_csv,
    )
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        IntroBadge(page, 76, 34, 20)
        Text(stringResource(page.title), fontSize = 34.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(stringResource(page.text), fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Card(Modifier.fillMaxWidth()) {
            benefits.forEach { (icon, text) ->
                Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(icon, contentDescription = null, tint = HamyonTheme.colors.accent)
                    Text(stringResource(text))
                }
            }
        }
        Text(stringResource(R.string.intro_offer_note), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}
