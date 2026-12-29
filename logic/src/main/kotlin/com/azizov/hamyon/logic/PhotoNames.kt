package com.azizov.hamyon.logic

/**
 * Имя файла фото из записи: только последняя часть пути. Имя приходит из файла (копии, другого устройства) и не должно
 * вывести из папки с фото.
 */
fun photoFileName(name: String): String {
    val last = name.substringAfterLast('/').substringAfterLast('\\')
    return if (last.isEmpty() || last == "." || last == "..") "invalid" else last
}
