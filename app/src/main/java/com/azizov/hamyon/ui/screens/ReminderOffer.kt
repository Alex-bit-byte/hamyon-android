package com.azizov.hamyon.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import com.azizov.hamyon.R
import com.azizov.hamyon.system.Notifier
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.components.AppBackground
import com.azizov.hamyon.ui.components.PrimaryButton
import com.azizov.hamyon.ui.format.IconCatalog
import com.azizov.hamyon.ui.theme.AppColors
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import kotlinx.coroutines.delay

/**
 * Один раз, сразу после выбора валюты: зачем напоминания и одна кнопка, которая их включает (на iPhone
 * `ReminderOfferView`). Системный вопрос задаётся только после неё.
 */
@Composable
fun ReminderOfferScreen() {
    val container = LocalContainer.current
    val context = LocalContext.current
    val c = HamyonTheme.colors
    val note = MaterialTheme.colorScheme.onSurfaceVariant
    val reduce = rememberReduceMotion()
    var shown by remember { mutableStateOf(reduce) }
    var forbidden by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf(false) }
    // Был ли уже отказ: тогда система не спросит, и помогут только её настройки.
    var refusedBefore by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }

    fun turnOn() {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            forbidden = true
            return
        }
        container.settings.update { it.withAllReminders().copy(remindersOffered = true) }
        Notifier.schedule(context)
    }

    fun finish() = container.settings.update { it.copy(remindersOffered = true) }

    fun rationale(): Boolean = Build.VERSION.SDK_INT >= 33 &&
        (context as? Activity)?.let { ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.POST_NOTIFICATIONS) } == true

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        asking = false
        when {
            allowed -> turnOn()
            !refusedBefore && !rationale() -> forbidden = true
            else -> finish()
        }
    }

    AppBackground {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 520.dp).fillMaxSize()) {
                // При крупном шрифте карточки прокручиваются над кнопками.
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(start = 24.dp, end = 24.dp, top = 48.dp, bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(26.dp),
                ) {
                    Bell(shown, reduce)
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            stringResource(R.string.offer_title), Modifier.semantics { heading() },
                            fontSize = HamyonType.Screen, lineHeight = 36.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        )
                        Text(stringResource(R.string.offer_text), fontSize = HamyonType.Body, lineHeight = 23.sp, color = note, textAlign = TextAlign.Center)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ReminderCard(0, shown, reduce, "calendar.badge.clock", 5, R.string.offer_payment, R.string.offer_payment_note)
                        ReminderCard(1, shown, reduce, "gauge", 4, R.string.offer_budget, R.string.offer_budget_note)
                        ReminderCard(2, shown, reduce, "person.2.fill", 3, R.string.offer_debt, R.string.offer_debt_note)
                    }
                }
                Column(
                    Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PrimaryButton(stringResource(R.string.offer_turn_on), enabled = !asking) {
                        if (Build.VERSION.SDK_INT >= 33 && !Notifier.granted(context)) {
                            refusedBefore = rationale()
                            asking = true
                            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            turnOn()
                        }
                    }
                    Box(
                        Modifier.fillMaxWidth().clickable(enabled = !asking, role = Role.Button) { finish() }.heightIn(min = 44.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(stringResource(R.string.offer_not_now), color = c.accent, fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold) }
                    Text(stringResource(R.string.offer_footer), fontSize = HamyonType.Caption, color = note, textAlign = TextAlign.Center)
                }
            }
        }
    }

    if (forbidden) {
        AlertDialog(
            onDismissRequest = { forbidden = false },
            title = { Text(stringResource(R.string.offer_alert_title)) },
            text = { Text(stringResource(R.string.offer_forbidden)) },
            confirmButton = {
                TextButton(onClick = {
                    forbidden = false
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                    }
                }) { Text(stringResource(R.string.offer_open_settings)) }
            },
            dismissButton = { TextButton(onClick = { forbidden = false }) { Text(stringResource(R.string.plus_ok)) } },
        )
    }
}

/** Колокольчик с красной точкой, время от времени покачивается. */
@Composable
private fun Bell(shown: Boolean, reduce: Boolean) {
    val c = HamyonTheme.colors
    val scale by animateFloatAsState(if (shown || reduce) 1f else 0.6f, spring(dampingRatio = 0.6f, stiffness = 158f), label = "bell")
    val swing = remember { Animatable(0f) }
    LaunchedEffect(reduce) {
        if (reduce) return@LaunchedEffect
        while (true) {
            swing.animateTo(0f, keyframes {
                durationMillis = 700
                16f at 100
                -14f at 220
                10f at 340
                -7f at 460
                3f at 580
            })
            delay(2500)
        }
    }
    val glow = c.accentStrong.copy(alpha = 0.45f)
    Box(
        Modifier.graphicsLayer { scaleX = scale; scaleY = scale }
            .size(104.dp)
            .shadow(22.dp, CircleShape, ambientColor = glow, spotColor = glow)
            .background(Brush.linearGradient(listOf(lerp(c.accentStrong, c.accent, 0.55f), c.accentStrong)), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.graphicsLayer { transformOrigin = TransformOrigin(0.5f, 0.1f); rotationZ = swing.value }) {
            Icon(IconCatalog.vector("bell"), contentDescription = null, tint = Color.White, modifier = Modifier.size(56.dp))
            Box(Modifier.align(Alignment.TopEnd).offset((-6).dp, 6.dp).size(16.dp).background(c.expense, CircleShape))
        }
    }
}

/** Напоминание, как оно будет выглядеть, с тем, когда оно приходит. */
@Composable
private fun ReminderCard(place: Int, shown: Boolean, reduce: Boolean, icon: String, color: Int, title: Int, note: Int) {
    val progress = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(shown) {
        if (!shown || reduce) return@LaunchedEffect
        delay(250L + place * 140L)
        progress.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 130f))
    }
    Row(
        Modifier.fillMaxWidth()
            .graphicsLayer {
                alpha = progress.value.coerceIn(0f, 1f)
                translationY = 36.dp.toPx() * (1f - progress.value)
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .scenePanel(22.dp)
            .semantics(mergeDescendants = true) {}
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SceneBadge(IconCatalog.vector(icon), AppColors.color(color, false), 42.dp)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(title), fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold)
            Text(stringResource(note), fontSize = HamyonType.Subhead, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
