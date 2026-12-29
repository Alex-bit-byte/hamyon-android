package com.azizov.hamyon.ui.format

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.azizov.hamyon.logic.AccountKind

/**
 * Значки в данных записаны именами SF Symbols (как на iPhone, формат общий). Здесь каждому имени
 * соответствует похожий значок Material Symbols (скруглённые), чтобы приложение выглядело как на iPhone.
 */
object IconCatalog {
    private val fallback get() = Icons.Rounded.Circle

    /** Значок по имени SF Symbol; для неизвестного — точка. */
    fun vector(name: String): ImageVector = find(name) ?: fallback

    /** Как [vector], но null для неизвестного имени. Векторы строятся только те, что спросили. */
    fun find(name: String): ImageVector? = material(name) ?: DrawnIcons.vector(name)

    private fun material(name: String): ImageVector? = when (name) {
        // Значки каталога категорий (имена — как на iPhone)
        "cart.fill" -> Icons.Rounded.ShoppingCart
        "basket.fill" -> Icons.Rounded.ShoppingBasket
        "fork.knife" -> Icons.Rounded.Restaurant
        "cup.and.saucer.fill" -> Icons.Rounded.LocalCafe
        "mug.fill" -> Icons.Rounded.SportsBar
        "takeoutbag.and.cup.and.straw.fill" -> Icons.Rounded.TakeoutDining
        "wineglass.fill" -> Icons.Rounded.WineBar
        "birthday.cake.fill" -> Icons.Rounded.Cake
        "refrigerator.fill" -> Icons.Rounded.Kitchen
        "microwave.fill" -> Icons.Rounded.Microwave
        "house.fill" -> Icons.Rounded.Home
        "key.fill" -> Icons.Rounded.VpnKey
        "building.2.fill" -> Icons.Rounded.Apartment
        "bolt.fill" -> Icons.Rounded.Bolt
        "drop.fill" -> Icons.Rounded.WaterDrop
        "flame.fill" -> Icons.Rounded.LocalFireDepartment
        "lightbulb.fill" -> Icons.Rounded.Lightbulb
        "trash.fill" -> Icons.Rounded.Delete
        "sofa.fill" -> Icons.Rounded.Chair
        "bed.double.fill" -> Icons.Rounded.Bed
        "bathtub.fill" -> Icons.Rounded.Bathtub
        "shower.fill" -> Icons.Rounded.Shower
        "washer.fill" -> Icons.Rounded.LocalLaundryService
        "bubbles.and.sparkles.fill" -> Icons.Rounded.CleaningServices
        "hammer.fill" -> Icons.Rounded.Hardware
        "wrench.and.screwdriver.fill" -> Icons.Rounded.Build
        "paintbrush.fill" -> Icons.Rounded.Brush
        "door.left.hand.closed" -> Icons.Rounded.DoorFront
        "lock.fill" -> Icons.Rounded.Lock
        "house.lodge.fill" -> Icons.Rounded.Cottage
        "building.fill" -> Icons.Rounded.Business
        "chair.fill" -> Icons.Rounded.ChairAlt
        "table.furniture.fill" -> Icons.Rounded.TableRestaurant
        "curtains.closed" -> Icons.Rounded.CurtainsClosed
        "window.vertical.closed" -> Icons.Rounded.Window
        "door.garage.closed" -> Icons.Rounded.Garage
        "fireplace.fill" -> Icons.Rounded.Fireplace
        "pipe.and.drop.fill" -> Icons.Rounded.Plumbing
        "poweroutlet.type.b.fill" -> Icons.Rounded.Outlet
        "powerplug.fill" -> Icons.Rounded.Power
        "lightswitch.on.fill" -> Icons.Rounded.ToggleOn
        "ruler.fill" -> Icons.Rounded.Straighten
        "video.doorbell.fill" -> Icons.Rounded.Doorbell
        "bus.fill" -> Icons.Rounded.DirectionsBus
        "tram.fill" -> Icons.Rounded.Tram
        "train.side.front.car" -> Icons.Rounded.Train
        "car.fill" -> Icons.Rounded.DirectionsCar
        "fuelpump.fill" -> Icons.Rounded.LocalGasStation
        "ev.charger.fill" -> Icons.Rounded.EvStation
        "parkingsign" -> Icons.Rounded.LocalParking
        "bicycle" -> Icons.Rounded.PedalBike
        "scooter" -> Icons.Rounded.ElectricScooter
        "motorcycle.fill" -> Icons.Rounded.TwoWheeler
        "truck.box.fill" -> Icons.Rounded.LocalShipping
        "ferry.fill" -> Icons.Rounded.DirectionsBoat
        "exclamationmark.triangle.fill" -> Icons.Rounded.Warning
        "bolt.car.fill" -> Icons.Rounded.ElectricCar
        "box.truck.fill" -> Icons.Rounded.AirportShuttle
        "tirepressure" -> Icons.Rounded.TireRepair
        "oilcan.fill" -> Icons.Rounded.OilBarrel
        "airplane.departure" -> Icons.Rounded.FlightTakeoff
        "sailboat.fill" -> Icons.Rounded.Sailing
        "airplane" -> Icons.Rounded.Flight
        "suitcase.fill" -> Icons.Rounded.CardTravel
        "beach.umbrella.fill" -> Icons.Rounded.BeachAccess
        "map.fill" -> Icons.Rounded.Map
        "globe.europe.africa.fill" -> Icons.Rounded.Public
        "mountain.2.fill" -> Icons.Rounded.Terrain
        "tree.fill" -> Icons.Rounded.Park
        "leaf.fill" -> Icons.Rounded.Eco
        "camera.macro" -> Icons.Rounded.LocalFlorist
        "sun.max.fill" -> Icons.Rounded.WbSunny
        "moon.fill" -> Icons.Rounded.NightsStay
        "snowflake" -> Icons.Rounded.AcUnit
        "suitcase.rolling.fill" -> Icons.Rounded.Luggage
        "signpost.right.fill" -> Icons.Rounded.Signpost
        "mappin.and.ellipse" -> Icons.Rounded.PinDrop
        "water.waves" -> Icons.Rounded.Waves
        "figure.hiking" -> Icons.Rounded.Hiking
        "figure.fishing" -> Icons.Rounded.Phishing
        "umbrella.fill" -> Icons.Rounded.Umbrella
        "thermometer.sun.fill" -> Icons.Rounded.DeviceThermostat
        "ladybug.fill" -> Icons.Rounded.BugReport
        "bag.fill" -> Icons.Rounded.ShoppingBag
        "applewatch" -> Icons.Rounded.Watch
        "diamond.fill" -> Icons.Rounded.Diamond
        "shippingbox.fill" -> Icons.Rounded.Inventory2
        "tag.fill" -> Icons.Rounded.Sell
        "gift.fill" -> Icons.Rounded.CardGiftcard
        "giftcard.fill" -> Icons.Rounded.Redeem
        "qrcode" -> Icons.Rounded.QrCode2
        "archivebox.fill" -> Icons.Rounded.Archive
        "iphone" -> Icons.Rounded.PhoneIphone
        "phone.fill" -> Icons.Rounded.Phone
        "simcard.fill" -> Icons.Rounded.SimCard
        "wifi" -> Icons.Rounded.Wifi
        "desktopcomputer" -> Icons.Rounded.DesktopMac
        "laptopcomputer" -> Icons.Rounded.Laptop
        "headphones" -> Icons.Rounded.Headphones
        "tv.fill" -> Icons.Rounded.Tv
        "printer.fill" -> Icons.Rounded.Print
        "play.rectangle.fill" -> Icons.Rounded.SmartDisplay
        "icloud.fill" -> Icons.Rounded.Cloud
        "app.fill" -> Icons.Rounded.Square
        "ipad" -> Icons.Rounded.TabletMac
        "display" -> Icons.Rounded.Monitor
        "keyboard.fill" -> Icons.Rounded.Keyboard
        "computermouse.fill" -> Icons.Rounded.Mouse
        "airpods" -> Icons.Rounded.Earbuds
        "hifispeaker.fill" -> Icons.Rounded.Speaker
        "radio.fill" -> Icons.Rounded.Radio
        "antenna.radiowaves.left.and.right" -> Icons.Rounded.CellTower
        "wifi.router.fill" -> Icons.Rounded.Router
        "battery.100percent" -> Icons.Rounded.BatteryFull
        "cable.connector" -> Icons.Rounded.Cable
        "memorychip.fill" -> Icons.Rounded.Memory
        "externaldrive.fill" -> Icons.Rounded.Storage
        "server.rack" -> Icons.Rounded.Dns
        "envelope.fill" -> Icons.Rounded.Mail
        "message.fill" -> Icons.Rounded.ChatBubble
        "video.fill" -> Icons.Rounded.Videocam
        "bell.fill" -> Icons.Rounded.Notifications
        "cross.case.fill" -> Icons.Rounded.MedicalServices
        "pills.fill" -> Icons.Rounded.Medication
        "stethoscope" -> Icons.Rounded.MonitorHeart
        "syringe.fill" -> Icons.Rounded.Vaccines
        "eye.fill" -> Icons.Rounded.Visibility
        "brain.head.profile" -> Icons.Rounded.Psychology
        "heart.fill" -> Icons.Rounded.Favorite
        "scissors" -> Icons.Rounded.ContentCut
        "sparkles" -> Icons.Rounded.AutoAwesome
        "figure.mind.and.body" -> Icons.Rounded.SelfImprovement
        "cross.fill" -> Icons.Rounded.LocalHospital
        "heart.text.square.fill" -> Icons.Rounded.MedicalInformation
        "bandage.fill" -> Icons.Rounded.Healing
        "medical.thermometer.fill" -> Icons.Rounded.Thermostat
        "ear.fill" -> Icons.Rounded.Hearing
        "microbe.fill" -> Icons.Rounded.Coronavirus
        "figure.roll" -> Icons.Rounded.Accessible
        "figure.walk" -> Icons.Rounded.DirectionsWalk
        "face.smiling.fill" -> Icons.Rounded.Mood
        "figure.run" -> Icons.Rounded.DirectionsRun
        "dumbbell.fill" -> Icons.Rounded.FitnessCenter
        "figure.pool.swim" -> Icons.Rounded.Pool
        "soccerball" -> Icons.Rounded.SportsSoccer
        "basketball.fill" -> Icons.Rounded.SportsBasketball
        "tennis.racket" -> Icons.Rounded.SportsTennis
        "figure.martial.arts" -> Icons.Rounded.SportsMartialArts
        "trophy.fill" -> Icons.Rounded.EmojiEvents
        "figure.outdoor.cycle" -> Icons.Rounded.DirectionsBike
        "figure.skiing.downhill" -> Icons.Rounded.DownhillSkiing
        "figure.snowboarding" -> Icons.Rounded.Snowboarding
        "figure.ice.skating" -> Icons.Rounded.IceSkating
        "figure.gymnastics" -> Icons.Rounded.SportsGymnastics
        "figure.boxing" -> Icons.Rounded.SportsMma
        "volleyball.fill" -> Icons.Rounded.SportsVolleyball
        "hockey.puck.fill" -> Icons.Rounded.SportsHockey
        "baseball.fill" -> Icons.Rounded.SportsBaseball
        "american.football.fill" -> Icons.Rounded.SportsFootball
        "figure.golf" -> Icons.Rounded.GolfCourse
        "skateboard.fill" -> Icons.Rounded.Skateboarding
        "surfboard.fill" -> Icons.Rounded.Surfing
        "medal.fill" -> Icons.Rounded.MilitaryTech
        "sportscourt.fill" -> Icons.Rounded.Stadium
        "gamecontroller.fill" -> Icons.Rounded.SportsEsports
        "ticket.fill" -> Icons.Rounded.ConfirmationNumber
        "film.fill" -> Icons.Rounded.Theaters
        "theatermasks.fill" -> Icons.Rounded.TheaterComedy
        "music.note" -> Icons.Rounded.MusicNote
        "camera.fill" -> Icons.Rounded.PhotoCamera
        "paintpalette.fill" -> Icons.Rounded.Palette
        "puzzlepiece.fill" -> Icons.Rounded.Extension
        "party.popper.fill" -> Icons.Rounded.Celebration
        "book.fill" -> Icons.Rounded.MenuBook
        "newspaper.fill" -> Icons.Rounded.Newspaper
        "smoke.fill" -> Icons.Rounded.SmokingRooms
        "dice.fill" -> Icons.Rounded.Casino
        "headset" -> Icons.Rounded.HeadsetMic
        "opticaldisc.fill" -> Icons.Rounded.Album
        "pianokeys" -> Icons.Rounded.Piano
        "music.mic" -> Icons.Rounded.Mic
        "books.vertical.fill" -> Icons.Rounded.LibraryBooks
        "magazine.fill" -> Icons.Rounded.AutoStories
        "photo.fill" -> Icons.Rounded.Image
        "movieclapper.fill" -> Icons.Rounded.Movie
        "fireworks" -> Icons.Rounded.Flare
        "wand.and.stars" -> Icons.Rounded.AutoFixHigh
        "figure.2.and.child.holdinghands" -> Icons.Rounded.FamilyRestroom
        "figure.and.child.holdinghands" -> Icons.Rounded.EscalatorWarning
        "person.2.fill" -> Icons.Rounded.People
        "person.fill" -> Icons.Rounded.Person
        "stroller.fill" -> Icons.Rounded.Stroller
        "pawprint.fill" -> Icons.Rounded.Pets
        "hare.fill" -> Icons.Rounded.CrueltyFree
        "figure.child" -> Icons.Rounded.ChildCare
        "person.3.fill" -> Icons.Rounded.Groups
        "figure.stand.dress" -> Icons.Rounded.Woman
        "hand.thumbsup.fill" -> Icons.Rounded.ThumbUp
        "graduationcap.fill" -> Icons.Rounded.School
        "backpack.fill" -> Icons.Rounded.Backpack
        "pencil.and.ruler.fill" -> Icons.Rounded.DesignServices
        "character.book.closed.fill" -> Icons.Rounded.Translate
        "briefcase.fill" -> Icons.Rounded.Work
        "hammer.circle.fill" -> Icons.Rounded.Handyman
        "person.crop.rectangle.fill" -> Icons.Rounded.Badge
        "shippingbox.and.arrow.backward.fill" -> Icons.Rounded.AssignmentReturn
        "storefront.fill" -> Icons.Rounded.Storefront
        "gearshape.fill" -> Icons.Rounded.Settings
        "studentdesk" -> Icons.Rounded.Desk
        "pencil" -> Icons.Rounded.Edit
        "paperclip" -> Icons.Rounded.AttachFile
        "folder.fill" -> Icons.Rounded.Folder
        "function" -> Icons.Rounded.Functions
        "flask.fill" -> Icons.Rounded.Science
        "list.bullet.rectangle.fill" -> Icons.AutoMirrored.Rounded.ReceiptLong
        "globe" -> Icons.Rounded.Language
        "hand.tap.fill" -> Icons.Rounded.TouchApp
        "ellipsis.circle" -> Icons.Rounded.MoreHoriz
        "globe.desk.fill" -> Icons.Rounded.Language
        "person.2.badge.gearshape.fill" -> Icons.Rounded.ManageAccounts
        "megaphone.fill" -> Icons.Rounded.Campaign
        "chart.bar.fill" -> Icons.Rounded.BarChart
        "chart.pie.fill" -> Icons.Rounded.PieChart
        "list.clipboard.fill" -> Icons.Rounded.Assignment
        "checkmark.seal.fill" -> Icons.Rounded.Verified
        "creditcard.fill" -> Icons.Rounded.CreditCard
        "banknote.fill" -> Icons.Rounded.Payments
        "wallet.bifold.fill" -> Icons.Rounded.AccountBalanceWallet
        "building.columns.fill" -> Icons.Rounded.AccountBalance
        "percent" -> Icons.Rounded.Percent
        "chart.line.uptrend.xyaxis" -> Icons.Rounded.ShowChart
        "bitcoinsign.circle.fill" -> Icons.Rounded.CurrencyBitcoin
        "arrow.left.arrow.right" -> Icons.Rounded.SwapHoriz
        "arrow.uturn.backward.circle.fill" -> Icons.Rounded.Undo
        "doc.text.fill" -> Icons.Rounded.Description
        "shield.fill" -> Icons.Rounded.Shield
        "hand.raised.fill" -> Icons.Rounded.PanTool
        "hands.and.sparkles.fill" -> Icons.Rounded.CleanHands
        "dollarsign.circle.fill" -> Icons.Rounded.MonetizationOn
        "eurosign.circle.fill" -> Icons.Rounded.EuroSymbol
        "rublesign.circle.fill" -> Icons.Rounded.CurrencyRuble
        "dollarsign.arrow.circlepath" -> Icons.Rounded.CurrencyExchange
        "chart.line.downtrend.xyaxis" -> Icons.Rounded.TrendingDown
        "scalemass.fill" -> Icons.Rounded.Scale
        "signature" -> Icons.Rounded.Draw
        "document.badge.clock.fill" -> Icons.Rounded.PendingActions
        "arrow.down.circle.fill" -> Icons.Rounded.ArrowCircleDown
        "arrow.up.circle.fill" -> Icons.Rounded.ArrowCircleUp
        "square.grid.2x2.fill" -> Icons.Rounded.GridView
        "plus.circle.fill" -> Icons.Rounded.AddCircle
        "star.fill" -> Icons.Rounded.Star
        "flag.fill" -> Icons.Rounded.Flag
        "questionmark.circle.fill" -> Icons.Rounded.Help
        "clock.fill" -> Icons.Rounded.AccessTimeFilled
        "calendar" -> Icons.Rounded.CalendarMonth
        "bookmark.fill" -> Icons.Rounded.Bookmark
        "pin.fill" -> Icons.Rounded.PushPin
        "checkmark.circle.fill" -> Icons.Rounded.CheckCircle
        "hourglass" -> Icons.Rounded.HourglassEmpty
        "alarm.fill" -> Icons.Rounded.Alarm
        "building.columns" -> Icons.Rounded.Museum
        // Значки интерфейса
        "cart" -> Icons.Rounded.ShoppingCart
        "basket" -> Icons.Rounded.ShoppingBasket
        "bus" -> Icons.Rounded.DirectionsBus
        "gamecontroller" -> Icons.Rounded.SportsEsports
        "film" -> Icons.Rounded.Movie
        "creditcard" -> Icons.Rounded.CreditCard
        "creditcard.trianglebadge.exclamationmark" -> Icons.Rounded.CreditCardOff
        "square.grid.2x2" -> Icons.Rounded.GridView
        "banknote" -> Icons.Rounded.Payments
        "star" -> Icons.Rounded.StarBorder
        "flag" -> Icons.Rounded.Flag
        "wallet.bifold" -> Icons.Rounded.AccountBalanceWallet
        "questionmark" -> Icons.Rounded.HelpOutline
        "gauge", "gauge.with.dots.needle.33percent" -> Icons.Rounded.Speed
        "calendar.badge.clock" -> Icons.Rounded.EventRepeat
        "bell.slash" -> Icons.Rounded.NotificationsOff
        "chart.pie" -> Icons.Rounded.PieChart
        "chart.bar" -> Icons.Rounded.BarChart
        "list.bullet" -> Icons.Rounded.FormatListBulleted
        "list.bullet.rectangle" -> Icons.AutoMirrored.Rounded.ListAlt
        "calendar.badge.plus" -> Icons.Rounded.EditCalendar
        "tray" -> Icons.Rounded.Inbox
        "tag" -> Icons.Rounded.Sell
        "slider.horizontal.3" -> Icons.Rounded.Tune
        "paintpalette" -> Icons.Rounded.Palette
        "bell" -> Icons.Rounded.Notifications
        "bell.badge.fill" -> Icons.Rounded.NotificationsActive
        "lock" -> Icons.Rounded.Lock
        "target" -> Icons.Rounded.TrackChanges
        "lock.shield.fill" -> Icons.Rounded.VerifiedUser
        "person.crop.circle" -> Icons.Rounded.AccountCircle
        "externaldrive" -> Icons.Rounded.Storage
        "square.and.pencil" -> Icons.Rounded.EditNote
        "trash" -> Icons.Rounded.Delete
        "checkmark" -> Icons.Rounded.Check
        "doc.on.doc", "doc.on.doc.fill" -> Icons.Rounded.ContentCopy
        "info.circle.fill" -> Icons.Rounded.Info
        "magnifyingglass" -> Icons.Rounded.Search
        "arrow.up.right" -> Icons.Rounded.NorthEast
        "arrow.down.left" -> Icons.Rounded.SouthWest
        "arrow.down.circle" -> Icons.Rounded.ArrowCircleDown
        "photo.on.rectangle" -> Icons.Rounded.PhotoLibrary
        "tablecells" -> Icons.Rounded.TableChart
        "rectangle.3.group.fill" -> Icons.Rounded.Dashboard
        "plus.circle" -> Icons.Rounded.AddCircleOutline
        else -> null
    }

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
    val Refresh = Icons.Rounded.Refresh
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
