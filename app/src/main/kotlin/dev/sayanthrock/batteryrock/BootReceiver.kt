package dev.sayanthrock.batteryrock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Restarts monitoring/widget after reboot or app update, if enabled. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            CrashLog.guard(context, "BootReceiver") {
                MonitorService.sync(context)
                BatteryWidgetProvider.updateAll(context)
            }
        }
    }
}
