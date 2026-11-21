package com.azizov.hamyon.logic

import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Записывает файл целиком или не записывает совсем: сначала во временный файл рядом, на диск (`sync`), потом переименование.
 * Если процесс убили или телефон выключился посреди записи, остаётся прежний файл, а не половина нового.
 */
fun writeAtomically(target: File, text: String) {
    target.parentFile?.mkdirs()
    val temp = File(target.parentFile, target.name + ".tmp")
    FileOutputStream(temp).use { out ->
        out.write(text.toByteArray(Charsets.UTF_8))
        out.fd.sync()
    }
    Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
}
