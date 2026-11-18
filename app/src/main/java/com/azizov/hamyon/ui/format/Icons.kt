package com.azizov.hamyon.ui.format

import com.azizov.hamyon.logic.AccountKind

/**
 * Значки в данных записаны именами SF Symbols (как на iPhone, формат общий). На Android каждому имени
 * соответствует свой значок; здесь это эмодзи, чтобы не тянуть большую библиотеку значков.
 */
object IconCatalog {
    private val map = mapOf(
        "cart.fill" to "🛒", "cart" to "🛒", "basket.fill" to "🧺", "basket" to "🧺", "carrot.fill" to "🥕", "carrot" to "🥕",
        "fork.knife" to "🍽️", "cup.and.saucer.fill" to "☕", "takeoutbag.and.cup.and.straw.fill" to "🥡",
        "house.fill" to "🏠", "key.fill" to "🔑", "bolt.fill" to "⚡", "hammer.fill" to "🔨", "drop.fill" to "💧",
        "flame.fill" to "🔥", "bus.fill" to "🚌", "car.fill" to "🚕", "tram.fill" to "🚋", "fuelpump.fill" to "⛽",
        "car.side.fill" to "🚗", "wrench.and.screwdriver.fill" to "🛠️", "parkingsign" to "🅿️", "airplane" to "✈️",
        "bicycle" to "🚲", "bag.fill" to "🛍️", "tshirt.fill" to "👕", "desktopcomputer" to "🖥️", "sofa.fill" to "🛋️",
        "wifi" to "📶", "iphone" to "📱", "play.rectangle.fill" to "▶️", "tv.fill" to "📺", "gamecontroller.fill" to "🎮",
        "gamecontroller" to "🎮", "film" to "🎬", "cross.case.fill" to "🧰", "pills.fill" to "💊", "stethoscope" to "🩺",
        "figure.run" to "🏃", "ticket.fill" to "🎟️", "figure.2.and.child.holdinghands" to "👨‍👩‍👧", "graduationcap.fill" to "🎓",
        "gift.fill" to "🎁", "building.columns.fill" to "🏛️", "percent" to "％", "doc.text.fill" to "📄", "creditcard.fill" to "💳",
        "arrow.left.arrow.right" to "🔁", "square.grid.2x2.fill" to "▦", "briefcase.fill" to "💼", "hammer.circle.fill" to "🛠️",
        "arrow.uturn.backward.circle.fill" to "↩️", "plus.circle.fill" to "➕", "heart.fill" to "❤️", "book.fill" to "📖",
        "pawprint.fill" to "🐾", "leaf.fill" to "🍃", "scissors" to "✂️", "banknote.fill" to "💵",
        "chart.line.uptrend.xyaxis" to "📈", "star.fill" to "⭐", "flag.fill" to "🚩", "music.note" to "🎵",
        "camera.fill" to "📷", "sun.max.fill" to "☀️", "moon.fill" to "🌙", "sparkles" to "✨", "bus" to "🚌",
        "wallet.bifold" to "👛", "banknote" to "💵", "building.columns" to "🏦", "creditcard" to "💳",
        "creditcard.trianglebadge.exclamationmark" to "💳", "gauge" to "🎯", "calendar" to "📅", "chart.pie" to "◔", "chart.bar" to "📊", "list.bullet" to "☰", "tray" to "📥", "tag" to "🏷️", "slider.horizontal.3" to "🎚️", "paintpalette" to "🎨", "bell" to "🔔", "lock" to "🔒", "externaldrive" to "💾", "square.and.pencil" to "✏️", "trash" to "🗑️", "checkmark" to "✓", "star" to "⭐", "doc.on.doc" to "📋", "dollarsign" to "＄", "questionmark" to "❔", "flag" to "🚩",
    )

    /** Эмодзи по имени значка; для неизвестного — точка. */
    fun emoji(name: String): String = map[name] ?: "•"

    /** Значки, из которых выбирают для категорий, целей и счетов. */
    val choices = listOf(
        "cart.fill", "basket.fill", "fork.knife", "cup.and.saucer.fill", "house.fill", "key.fill", "bolt.fill",
        "drop.fill", "flame.fill", "bus.fill", "car.fill", "fuelpump.fill", "airplane", "tram.fill", "bicycle",
        "bag.fill", "tshirt.fill", "gift.fill", "desktopcomputer", "iphone", "wifi", "tv.fill", "gamecontroller.fill",
        "book.fill", "graduationcap.fill", "cross.case.fill", "pills.fill", "heart.fill", "figure.run", "pawprint.fill",
        "leaf.fill", "scissors", "wrench.and.screwdriver.fill", "hammer.fill", "briefcase.fill", "building.columns.fill",
        "creditcard.fill", "banknote.fill", "percent", "chart.line.uptrend.xyaxis", "star.fill", "flag.fill",
        "music.note", "ticket.fill", "camera.fill", "sun.max.fill", "moon.fill", "sparkles", "square.grid.2x2.fill",
    )

    fun accountKind(kind: AccountKind): String = when (kind) {
        AccountKind.Cash -> "💵"
        AccountKind.Current -> "🏦"
        AccountKind.Card -> "💳"
        AccountKind.Savings -> "🐖"
        AccountKind.Credit -> "💳"
        AccountKind.Loan -> "％"
        AccountKind.Investment -> "📈"
        AccountKind.Other -> "👛"
    }
}
