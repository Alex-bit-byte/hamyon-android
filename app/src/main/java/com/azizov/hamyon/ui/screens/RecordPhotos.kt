package com.azizov.hamyon.ui.screens

import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Record
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.components.MessageDialog
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.IconCatalog
import com.azizov.hamyon.ui.theme.HamyonShape
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Фото записи, как `PhotoAttachments` на iPhone: снимки с крестиком и кнопки, которые добавляют новые.
 * [inline] — две крупные кнопки в ряд (последний шаг новой записи), иначе строки раздела «Фото» в форме.
 */
@Composable
internal fun PhotoSection(vm: RecordFormViewModel, inline: Boolean = false) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val names = vm.draft.photoNames
    val room = (Record.MAX_PHOTOS - names.size).coerceAtLeast(0)
    var viewing by rememberSaveable { mutableIntStateOf(-1) }
    var problem by remember { mutableStateOf<Int?>(null) }
    var cameraPath by rememberSaveable { mutableStateOf("") }

    suspend fun add(uri: Uri) {
        if (vm.draft.photoNames.size >= Record.MAX_PHOTOS) return
        // Место: свободный лимит без подписки, большой — с ней.
        if (container.photos.totalBytes() >= container.entitlements.photoLimitBytes) {
            if (container.entitlements.isPlus) problem = R.string.photo_space_plus else nav.paywall("Photos")
            return
        }
        val bitmap = withContext(Dispatchers.IO) { container.photos.decode(context.contentResolver, uri) }
        if (bitmap == null) { problem = R.string.photo_read_failed; return }
        val name = withContext(Dispatchers.IO) { container.photos.save(bitmap) }
        if (name == null) problem = R.string.photo_save_failed else vm.attach(name)
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val file = cameraPath.takeIf { it.isNotEmpty() }?.let(::File) ?: return@rememberLauncherForActivityResult
        scope.launch {
            if (taken) add(Uri.fromFile(file))
            file.delete()
        }
    }
    val one = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { add(uri) }
    }
    val several = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(Record.MAX_PHOTOS)) { uris ->
        scope.launch { uris.take(Record.MAX_PHOTOS - vm.draft.photoNames.size).forEach { add(it) } }
    }

    val hasCamera = remember { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    fun takePhoto() {
        val directory = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(directory, "shot.jpg")
        cameraPath = file.path
        runCatching { camera.launch(FileProvider.getUriForFile(context, "${context.packageName}.photos", file)) }
            .onFailure { problem = R.string.photo_save_failed }
    }
    fun pickPhotos() {
        val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        if (room == 1) one.launch(request) else several.launch(request)
    }

    val full = container.photos.totalBytes() >= container.entitlements.photoLimitBytes
    val c = HamyonTheme.colors
    val thumbs: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            names.forEachIndexed { index, name ->
                androidx.compose.runtime.key(name) {
                    Box {
                        PhotoThumb(name, stringResource(R.string.photo_number, index + 1)) { viewing = index }
                        val remove = stringResource(R.string.photo_remove, index + 1)
                        Box(
                            Modifier.align(Alignment.TopEnd).padding(4.dp).size(22.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f))
                                .clickable { vm.removePhoto(name) }.semantics { contentDescription = remove },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Glyphs.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp)) }
                    }
                }
            }
        }
    }
    val limit: (@Composable () -> Unit)? = when {
        room == 0 -> ({ PhotoNote(stringResource(R.string.photo_count_full, names.size, Record.MAX_PHOTOS)) })
        full && !container.entitlements.isPlus -> ({
            PhotoRow(Glyphs.Lock, stringResource(R.string.photo_full_free, (com.azizov.hamyon.logic.PhotoLimits.FREE_BYTES / 1_048_576).toInt())) { nav.paywall("Photos") }
        })
        full -> ({ PhotoNote(stringResource(R.string.photo_full_plus, (container.photos.totalBytes() / 1_048_576).toInt())) })
        else -> null
    }

    if (inline) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (names.isNotEmpty()) thumbs()
            if (limit != null) {
                limit()
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hasCamera) PhotoButton(Glyphs.Camera, stringResource(R.string.photos_camera), Modifier.weight(1f)) { takePhoto() }
                    PhotoButton(Glyphs.Photo, stringResource(R.string.photos_gallery), Modifier.weight(1f)) { pickPhotos() }
                }
            }
        }
    } else {
        FormSection(title = stringResource(R.string.photos)) {
            if (names.isNotEmpty()) thumbs()
            if (limit != null) {
                limit()
            } else {
                PhotoRow(Glyphs.Photo, stringResource(R.string.photo_from_gallery)) { pickPhotos() }
                if (hasCamera) PhotoRow(Glyphs.Camera, stringResource(R.string.photo_take)) { takePhoto() }
            }
        }
    }

    if (viewing in names.indices) PhotoViewer(names, viewing) { viewing = -1 }
    problem?.let { MessageDialog(stringResource(it), { problem = null }, title = stringResource(R.string.photos)) }
}

@Composable
private fun PhotoThumb(name: String, label: String, onClick: () -> Unit) {
    val photos = LocalContainer.current.photos
    val bitmap = remember(name) { photos.load(name)?.asImageBitmap() }
    Box(
        Modifier.size(76.dp).clip(HamyonShape.S).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            .border(BorderStroke(1.dp, HamyonTheme.colors.stroke), HamyonShape.S).clickable(onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) Image(bitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Icon(Glyphs.Photo, contentDescription = null, tint = HamyonTheme.colors.note)
    }
}

@Composable
private fun PhotoNote(text: String) {
    Text(text, Modifier.padding(vertical = 12.dp, horizontal = 4.dp), fontSize = HamyonType.Label, color = HamyonTheme.colors.note)
}

@Composable
private fun PhotoRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    val accent = HamyonTheme.colors.accent
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 48.dp).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        Text(label, color = accent)
    }
}

@Composable
private fun PhotoButton(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    Card(modifier, padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp), radius = 20.dp, onClick = onClick) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
            Text(label, Modifier.padding(start = 8.dp), fontWeight = FontWeight.SemiBold, color = c.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Фото на весь экран, по странице на снимок: щипком увеличить, двойное касание возвращает. */
@Composable
private fun PhotoViewer(names: List<String>, start: Int, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            val pager = rememberPagerState(initialPage = start) { names.size }
            HorizontalPager(pager, Modifier.fillMaxSize(), key = { names[it] }) { page -> PhotoPage(names[page]) }
            val close = stringResource(R.string.close)
            Box(
                Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp).size(32.dp).clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.25f)).clickable(onClick = onDismiss).semantics { contentDescription = close },
                contentAlignment = Alignment.Center,
            ) { Icon(Glyphs.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp)) }
        }
    }
}

@Composable
private fun PhotoPage(name: String) {
    val photos = LocalContainer.current.photos
    val bitmap = remember(name) { photos.load(name)?.asImageBitmap() }
    var scale by remember { mutableFloatStateOf(1f) }
    if (bitmap == null) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
            Icon(IconCatalog.vector("photo.fill"), contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(40.dp))
            Text(stringResource(R.string.photo_unavailable), color = Color.White.copy(alpha = 0.7f))
        }
        return
    }
    Image(
        bitmap, contentDescription = null, contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { scale = 1f }) }
            .pointerInput(Unit) {
                // Только щипок двумя пальцами: один палец листает страницы.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.count { it.pressed } > 1) {
                            scale = (scale * event.calculateZoom()).coerceIn(1f, 5f)
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .graphicsLayer { scaleX = scale; scaleY = scale },
    )
}
