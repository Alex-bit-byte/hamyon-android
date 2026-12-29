package com.azizov.hamyon.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import com.azizov.hamyon.logic.PhotoFiles
import com.azizov.hamyon.logic.SyncPhotos
import com.azizov.hamyon.logic.photoFileName
import java.io.File
import java.util.UUID

/**
 * Фото к записям: JPEG в папке приложения, до 1200 пикселей по большей стороне.
 * Хранилище `Store` просит удалить или скопировать файлы по именам.
 */
class PhotoRepository(private val directory: File) : PhotoFiles, SyncPhotos {
    init {
        directory.mkdirs()
    }

    fun file(name: String): File = File(directory, photoFileName(name))

    override fun delete(names: List<String>) {
        for (name in names) if (safe(name)) file(name).delete()
    }

    // Имена приходят и из книги другого устройства: путь наружу папки не принимается.
    private fun safe(name: String) = name.isNotEmpty() && name != ".." && File(name).name == name

    override fun exists(name: String): Boolean = safe(name) && file(name).isFile

    override fun read(name: String): ByteArray? = if (exists(name)) file(name).readBytes() else null

    override fun write(name: String, data: ByteArray) {
        if (safe(name)) file(name).writeBytes(data)
    }

    override fun copy(name: String): String? {
        val source = file(name)
        if (!source.exists()) return null
        val copyName = "${UUID.randomUUID()}.jpg"
        return try {
            source.copyTo(file(copyName))
            copyName
        } catch (e: Exception) {
            null
        }
    }

    /** Сколько места занимают все фото. */
    fun totalBytes(): Long = directory.listFiles()?.sumOf { it.length() } ?: 0L

    /** Сжимает снимок и сохраняет; возвращает имя файла или null. */
    fun save(bitmap: Bitmap): String? {
        val scaled = scaleDown(bitmap)
        val name = "${UUID.randomUUID()}.jpg"
        return try {
            file(name).outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, 80, it) }
            name
        } catch (e: Exception) {
            null
        }
    }

    fun load(name: String): Bitmap? = BitmapFactory.decodeFile(file(name).path)

    /** Читает снимок или картинку из галереи уменьшенной и повёрнутой так, как её сняли. */
    fun decode(resolver: ContentResolver, uri: Uri): Bitmap? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = maxOf(info.size.width, info.size.height)
                if (longest > MAX_PIXEL) {
                    decoder.setTargetSize(
                        (info.size.width * MAX_PIXEL / longest).coerceAtLeast(1),
                        (info.size.height * MAX_PIXEL / longest).coerceAtLeast(1),
                    )
                }
            }
        } else {
            decodeOld(resolver, uri)
        }
    } catch (e: Exception) {
        null
    }

    // До Android 9 поворот из EXIF применяется вручную.
    private fun decodeOld(resolver: ContentResolver, uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val options = BitmapFactory.Options().apply {
            inSampleSize = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (inSampleSize * 2) >= MAX_PIXEL) inSampleSize *= 2
        }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null
        val degrees = resolver.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        if (degrees == 0f) return bitmap
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees) }, true)
    }

    /** Убирает файлы, которые не использует ни одна запись (остались от отменённых форм). */
    fun sweep(keeping: Set<String>) {
        val cutoff = System.currentTimeMillis() - 24 * 3600 * 1000
        directory.listFiles()?.forEach { if (it.name !in keeping && it.lastModified() < cutoff) it.delete() }
    }

    private fun scaleDown(bitmap: Bitmap): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= MAX_PIXEL) return bitmap
        val scale = MAX_PIXEL.toFloat() / longest
        return Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
    }

    companion object {
        const val MAX_PIXEL = 1200
    }
}
