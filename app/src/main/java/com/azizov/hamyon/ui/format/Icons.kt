package com.azizov.hamyon.ui.format

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.azizov.hamyon.logic.AccountKind

/**
 * Значки в данных записаны именами SF Symbols (как на iPhone, формат общий). Здесь каждому имени
 * соответствует похожий значок Material Symbols (скруглённые), чтобы приложение выглядело как на iPhone.
 */
object IconCatalog {
    private val map: Map<String, ImageVector> = mapOf(
        "cart.fill" to Icons.Rounded.ShoppingCart, "cart" to Icons.Rounded.ShoppingCart,
        "basket.fill" to Icons.Rounded.ShoppingBasket, "basket" to Icons.Rounded.ShoppingBasket,
        "carrot.fill" to Icons.Rounded.Eco, "carrot" to Icons.Rounded.Eco,
        "fork.knife" to Icons.Rounded.Restaurant, "cup.and.saucer.fill" to Icons.Rounded.LocalCafe,
        "takeoutbag.and.cup.and.straw.fill" to Icons.Rounded.TakeoutDining,
        "house.fill" to Icons.Rounded.Home, "key.fill" to Icons.Rounded.VpnKey, "bolt.fill" to Icons.Rounded.Bolt,
        "hammer.fill" to Icons.Rounded.Hardware, "drop.fill" to Icons.Rounded.WaterDrop,
        "flame.fill" to Icons.Rounded.LocalFireDepartment, "bus.fill" to Icons.Rounded.DirectionsBus, "bus" to Icons.Rounded.DirectionsBus,
        "car.fill" to Icons.Rounded.LocalTaxi, "tram.fill" to Icons.Rounded.Tram, "fuelpump.fill" to Icons.Rounded.LocalGasStation,
        "car.side.fill" to Icons.Rounded.DirectionsCar, "wrench.and.screwdriver.fill" to Icons.Rounded.Build,
        "parkingsign" to Icons.Rounded.LocalParking, "airplane" to Icons.Rounded.Flight, "bicycle" to Icons.Rounded.PedalBike,
        "bag.fill" to Icons.Rounded.ShoppingBag, "tshirt.fill" to Icons.Rounded.Checkroom, "desktopcomputer" to Icons.Rounded.Computer,
        "sofa.fill" to Icons.Rounded.Chair, "wifi" to Icons.Rounded.Wifi, "iphone" to Icons.Rounded.PhoneIphone,
        "play.rectangle.fill" to Icons.Rounded.SmartDisplay, "tv.fill" to Icons.Rounded.Tv,
        "gamecontroller.fill" to Icons.Rounded.SportsEsports, "gamecontroller" to Icons.Rounded.SportsEsports, "film" to Icons.Rounded.Movie,
        "cross.case.fill" to Icons.Rounded.MedicalServices, "pills.fill" to Icons.Rounded.Medication, "stethoscope" to Icons.Rounded.MonitorHeart,
        "figure.run" to Icons.Rounded.DirectionsRun, "ticket.fill" to Icons.Rounded.ConfirmationNumber,
        "figure.2.and.child.holdinghands" to Icons.Rounded.FamilyRestroom, "graduationcap.fill" to Icons.Rounded.School,
        "gift.fill" to Icons.Rounded.CardGiftcard, "building.columns.fill" to Icons.Rounded.AccountBalance, "building.columns" to Icons.Rounded.AccountBalance,
        "percent" to Icons.Rounded.Percent, "doc.text.fill" to Icons.Rounded.Description, "creditcard.fill" to Icons.Rounded.CreditCard,
        "creditcard" to Icons.Rounded.CreditCard, "creditcard.trianglebadge.exclamationmark" to Icons.Rounded.CreditCardOff,
        "arrow.left.arrow.right" to Icons.Rounded.SwapHoriz, "square.grid.2x2.fill" to Icons.Rounded.GridView, "square.grid.2x2" to Icons.Rounded.GridView,
        "briefcase.fill" to Icons.Rounded.Work, "hammer.circle.fill" to Icons.Rounded.Handyman,
        "arrow.uturn.backward.circle.fill" to Icons.Rounded.Undo, "plus.circle.fill" to Icons.Rounded.AddCircle,
        "heart.fill" to Icons.Rounded.Favorite, "book.fill" to Icons.Rounded.MenuBook, "pawprint.fill" to Icons.Rounded.Pets,
        "leaf.fill" to Icons.Rounded.Eco, "scissors" to Icons.Rounded.ContentCut, "banknote.fill" to Icons.Rounded.Payments,
        "banknote" to Icons.Rounded.Payments, "chart.line.uptrend.xyaxis" to Icons.Rounded.ShowChart, "star.fill" to Icons.Rounded.Star,
        "star" to Icons.Rounded.StarBorder, "flag.fill" to Icons.Rounded.Flag, "flag" to Icons.Rounded.Flag,
        "music.note" to Icons.Rounded.MusicNote, "camera.fill" to Icons.Rounded.PhotoCamera, "sun.max.fill" to Icons.Rounded.WbSunny,
        "moon.fill" to Icons.Rounded.NightsStay, "sparkles" to Icons.Rounded.AutoAwesome, "wallet.bifold" to Icons.Rounded.AccountBalanceWallet,
        "wallet.bifold.fill" to Icons.Rounded.AccountBalanceWallet, "questionmark" to Icons.Rounded.HelpOutline,
        "gauge" to Icons.Rounded.Speed, "gauge.with.dots.needle.33percent" to Icons.Rounded.Speed, "calendar" to Icons.Rounded.CalendarMonth,
        "calendar.badge.clock" to Icons.Rounded.EventRepeat, "chart.pie" to Icons.Rounded.PieChart, "chart.pie.fill" to Icons.Rounded.PieChart,
        "chart.bar" to Icons.Rounded.BarChart, "list.bullet" to Icons.Rounded.FormatListBulleted, "tray" to Icons.Rounded.Inbox,
        "tag" to Icons.Rounded.Sell, "tag.fill" to Icons.Rounded.Sell, "slider.horizontal.3" to Icons.Rounded.Tune,
        "paintpalette" to Icons.Rounded.Palette, "paintpalette.fill" to Icons.Rounded.Palette, "bell" to Icons.Rounded.Notifications,
        "bell.badge.fill" to Icons.Rounded.NotificationsActive, "lock" to Icons.Rounded.Lock, "wand.and.stars" to Icons.Rounded.AutoFixHigh, "target" to Icons.Rounded.TrackChanges, "chart.bar.fill" to Icons.Rounded.BarChart, "lock.shield.fill" to Icons.Rounded.VerifiedUser, "person.crop.circle" to Icons.Rounded.AccountCircle, "lock.fill" to Icons.Rounded.Lock,
        "externaldrive" to Icons.Rounded.Storage, "externaldrive.fill" to Icons.Rounded.Storage, "square.and.pencil" to Icons.Rounded.EditNote,
        "trash" to Icons.Rounded.Delete, "checkmark" to Icons.Rounded.Check, "doc.on.doc" to Icons.Rounded.ContentCopy,
        "doc.on.doc.fill" to Icons.Rounded.ContentCopy, "info.circle.fill" to Icons.Rounded.Info, "magnifyingglass" to Icons.Rounded.Search,
        "photo.on.rectangle" to Icons.Rounded.PhotoLibrary, "tablecells" to Icons.Rounded.TableChart,
        "dollarsign.arrow.circlepath" to Icons.Rounded.CurrencyExchange, "rectangle.3.group.fill" to Icons.Rounded.Dashboard,
        "plus.circle" to Icons.Rounded.AddCircleOutline,
    )

    private val fallback = Icons.Rounded.Circle

    /** Значок по имени SF Symbol; для неизвестного — точка. */
    fun vector(name: String): ImageVector = map[name] ?: fallback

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

    fun accountKind(kind: AccountKind): ImageVector = when (kind) {
        AccountKind.Cash -> Icons.Rounded.Payments
        AccountKind.Current -> Icons.Rounded.AccountBalance
        AccountKind.Card -> Icons.Rounded.CreditCard
        AccountKind.Savings -> Icons.Rounded.Savings
        AccountKind.Credit -> Icons.Rounded.CreditCardOff
        AccountKind.Loan -> Icons.Rounded.Percent
        AccountKind.Investment -> Icons.Rounded.ShowChart
        AccountKind.Other -> Icons.Rounded.AccountBalanceWallet
    }
}

/** Значки интерфейса (кнопки, стрелки), как системные значки на iPhone. */
object Glyphs {
    val Gear = Icons.Rounded.Settings
    val Bell = Icons.Rounded.Notifications
    val Eye = Icons.Rounded.Visibility
    val EyeSlash = Icons.Rounded.VisibilityOff
    val Pencil = Icons.Rounded.Edit
    val Calendar = Icons.Rounded.CalendarMonth
    val List = Icons.Rounded.FormatListBulleted
    val Filter = Icons.Rounded.FilterList
    val FilterOn = Icons.Rounded.FilterAlt
    val Grid = Icons.Rounded.GridView
    val Plus = Icons.Rounded.Add
    val Minus = Icons.Rounded.Remove
    val Close = Icons.Rounded.Close
    val Check = Icons.Rounded.Check
    val Dots = Icons.Rounded.MoreVert
    val Lock = Icons.Rounded.Lock
    val Camera = Icons.Rounded.PhotoCamera
    val Photo = Icons.Rounded.PhotoLibrary
    val Trash = Icons.Rounded.Delete
    val Copy = Icons.Rounded.ContentCopy
    val Left = Icons.Rounded.ChevronLeft
    val Right = Icons.Rounded.ChevronRight
    val Wand = Icons.Rounded.AutoFixHigh
    val Bulb = Icons.Rounded.Lightbulb
    val CheckedCircle = Icons.Rounded.CheckCircle
    val LockOpen = Icons.Rounded.LockOpen
    val Circle = Icons.Rounded.RadioButtonUnchecked
    val Up = Icons.Rounded.KeyboardArrowUp
    val Down = Icons.Rounded.KeyboardArrowDown
    val ArrowUp = Icons.Rounded.ArrowUpward
    val ArrowDown = Icons.Rounded.ArrowDownward
    val Wallet = Icons.Rounded.AccountBalanceWallet
    val Search = Icons.Rounded.Search
    val Undo = Icons.Rounded.Undo
    val Repeat = Icons.Rounded.Refresh
    val Download = Icons.Rounded.Download
    val Upload = Icons.Rounded.Upload
    val Radio = Icons.Rounded.RadioButtonUnchecked
    val RadioOn = Icons.Rounded.CheckCircle
    val Skip = Icons.Rounded.SkipNext
    val Rotate = Icons.Rounded.ScreenRotation
    val Pause = Icons.Rounded.Pause
    val Play = Icons.Rounded.PlayArrow
    val Home = Icons.Rounded.Home
    val Records = Icons.AutoMirrored.Rounded.ReceiptLong
    val Stats = Icons.Rounded.PieChart
    val Plans = Icons.Rounded.CalendarMonth
    val Sort = Icons.Rounded.SwapVert
    val Star = Icons.Rounded.Star
    val Info = Icons.Rounded.Info
    val Slider = Icons.Rounded.Tune
    val Sync = Icons.Rounded.Sync
    val Attach = Icons.Rounded.AttachFile
    val Palette = Icons.Rounded.Palette
    val Table = Icons.Rounded.TableChart
}
