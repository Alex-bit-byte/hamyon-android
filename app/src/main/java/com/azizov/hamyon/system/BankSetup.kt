package com.azizov.hamyon.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.BankParser

/**
 * Всё для мастера настройки чтения сообщений банка: что уже выдано, куда вести пользователя в системных настройках
 * (у разных производителей по-разному) и пробное сообщение, которое проходит весь путь до разбора.
 */
object BankSetup {
    /** Производители, у которых есть свой список «автозапуска», без него фоновая служба не оживает. */
    enum class Maker(val label: Int) { Xiaomi(R.string.bank_maker_xiaomi), Huawei(R.string.bank_maker_huawei), Oppo(R.string.bank_maker_oppo), Vivo(R.string.bank_maker_vivo) }

    fun maker(): Maker? {
        val m = Build.MANUFACTURER.lowercase()
        return when {
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") -> Maker.Xiaomi
            m.contains("huawei") || m.contains("honor") -> Maker.Huawei
            m.contains("oppo") || m.contains("realme") || m.contains("oneplus") -> Maker.Oppo
            m.contains("vivo") || m.contains("iqoo") -> Maker.Vivo
            else -> null
        }
    }

    /** Разрешение показывать уведомления (с Android 13 его выдаёт пользователь). */
    fun postPermissionGranted(context: Context): Boolean = Notifier.granted(context)

    /** Приложение не ограничено энергосбережением: служба не усыпляется. */
    fun batteryUnrestricted(context: Context): Boolean =
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

    /**
     * С Android 13 у приложений, поставленных не из Google Play (файлом), доступ к уведомлениям может быть заблокирован
     * как «ограниченная настройка», пока пользователь не разрешит её в сведениях о приложении.
     */
    fun mayBeRestricted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 33) return false
        val installer = try {
            context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
        } catch (e: Exception) { null }
        return installer != "com.android.vending"
    }

    fun openAccessSettings(context: Context) = start(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))

    fun openBatterySettings(context: Context) {
        if (!start(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))) openAppSettings(context)
    }

    fun openAppSettings(context: Context) =
        start(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))

    /** Экран автозапуска у производителя; если такого нет в этой прошивке, сведения о приложении. */
    fun openAutostart(context: Context) {
        val candidates = when (maker()) {
            Maker.Xiaomi -> listOf("com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity")
            Maker.Huawei -> listOf(
                "com.huawei.systemmanager" to "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
                "com.huawei.systemmanager" to "com.huawei.systemmanager.optimize.process.ProtectActivity",
            )
            Maker.Oppo -> listOf(
                "com.coloros.safecenter" to "com.coloros.safecenter.startupapp.StartupAppListActivity",
                "com.oppo.safe" to "com.oppo.safe.permission.startup.StartupAppListActivity",
            )
            Maker.Vivo -> listOf(
                "com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
                "com.iqoo.secure" to "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity",
            )
            null -> emptyList()
        }
        for ((pkg, cls) in candidates) {
            if (start(context, Intent().setComponent(ComponentName(pkg, cls)))) return
        }
        openAppSettings(context)
    }

    private fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: Exception) {
        false
    }

    // MARK: Пробное сообщение

    private const val TEST_CHANNEL = "bank_test"
    private const val TEST_ID = 70001
    const val EXTRA_TEST = "hamyon_test_message"

    /** Когда служба увидела пробное сообщение и разобрала ли его (миллисекунды; 0 — не видела). */
    @Volatile var testSeenAt: Long = 0
    @Volatile var testParsed: Boolean = false

    /** Текст пробного сообщения: такой же, как присылают банки, но с нулевой суммой не бывает, поэтому 1 сомони. */
    private const val TEST_TEXT = "5058***0000 SPISANIE S KARTY 1.00 TJS, DOSTUPNO:100.00 TJS"

    /** Показывает пробное уведомление от самого приложения: служба должна его заметить и разобрать, не создавая предложение. */
    fun postTest(context: Context): Boolean {
        val context = context.localized()
        if (!Notifier.granted(context)) return false
        testSeenAt = 0
        testParsed = false
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(TEST_CHANNEL, context.getString(R.string.bank_test_channel), NotificationManager.IMPORTANCE_LOW))
        }
        val extras = Bundle().apply { putBoolean(EXTRA_TEST, true) }
        val notification = NotificationCompat.Builder(context, TEST_CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_add)
            .setContentTitle(context.getString(R.string.bank_test_notice_title))
            .setContentText(TEST_TEXT)
            .addExtras(extras)
            .setTimeoutAfter(15_000)
            .build()
        return try {
            manager.notify(TEST_ID, notification)
            true
        } catch (e: SecurityException) {
            false
        }
    }

    fun cancelTest(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(TEST_ID)
    }

    /** Служба вызывает это, когда видит своё пробное уведомление. */
    fun onTestNotification(extras: Bundle) {
        if (!extras.getBoolean(EXTRA_TEST, false)) return
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        testParsed = BankParser.parse(text) != null
        testSeenAt = System.currentTimeMillis()
    }
}
