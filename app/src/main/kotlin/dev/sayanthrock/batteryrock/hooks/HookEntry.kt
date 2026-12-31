package dev.sayanthrock.batteryrock.hooks

import android.app.job.JobScheduler
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XSharedPreferences
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import dev.sayanthrock.batteryrock.Prefs

/**
 * LSPosed entry point.
 *
 * Safety rules, deliberately stricter than the old app:
 * - Every hook is OFF until the user turns it on in Settings.
 * - SystemUI is never hooked (calls/notifications must not break).
 * - ROM-update packages are never blocked (system updates must arrive).
 * - Each hook is isolated: if a ROM changed a method, only that hook is
 *   skipped and the failure is logged, never crashing system_server.
 * - Switches are re-read (throttled) on every call, so turning a hook off
 *   in Settings takes effect without waiting for a reboot where possible.
 */
class HookEntry : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        runCatching {
            when {
                lpparam.packageName == APP_PACKAGE -> hookSelfStatus(lpparam)
                lpparam.packageName == "android" -> hookFramework(lpparam)
                lpparam.packageName in TELEMETRY_PACKAGES -> hookTelemetryApp(lpparam)
            }
        }.onFailure { log("handleLoadPackage failed: ${it.message}") }
    }

    private fun hookSelfStatus(lpparam: XC_LoadPackage.LoadPackageParam) {
        runCatching {
            XposedHelpers.findAndHookMethod(
                "dev.sayanthrock.batteryrock.ModuleStatus",
                lpparam.classLoader,
                "isModuleActive",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        param.setResult(true)
                    }
                }
            )
        }.onFailure { log("self status hook skipped: ${it.message}") }
    }

    private fun hookFramework(lpparam: XC_LoadPackage.LoadPackageParam) {
        // Drop background jobs scheduled by telemetry packages.
        runCatching {
            val serviceClass = XposedHelpers.findClass(
                "com.android.server.job.JobSchedulerService", lpparam.classLoader
            )
            val callback = object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (!HookSwitches.telemetryJobs()) return
                    val pkg = param.args.firstOrNull {
                        it is String && it in TELEMETRY_PACKAGES
                    } as? String ?: return
                    log("Dropped telemetry job for $pkg")
                    param.setResult(JobScheduler.RESULT_FAILURE)
                }
            }
            XposedBridge.hookAllMethods(serviceClass, "scheduleAsPackage", callback)
            XposedBridge.hookAllMethods(serviceClass, "schedule", callback)
        }.onFailure { log("job hook skipped: ${it.message}") }

        // Throttle repeated alarms from telemetry packages to one per
        // 30 minutes per package.
        runCatching {
            val serviceClass = XposedHelpers.findClass(
                "com.android.server.alarm.AlarmManagerService", lpparam.classLoader
            )
            XposedBridge.hookAllMethods(
                serviceClass,
                "setImpl",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (!HookSwitches.telemetryAlarms()) return
                        val pkg = param.args.firstOrNull {
                            it is String && it in TELEMETRY_PACKAGES
                        } as? String ?: return
                        val now = System.currentTimeMillis()
                        val last = synchronized(lastAlarmAt) { lastAlarmAt[pkg] ?: 0L }
                        if (now - last < MIN_ALARM_INTERVAL_MS) {
                            log("Throttled telemetry alarm for $pkg")
                            param.setResult(null)
                        } else {
                            synchronized(lastAlarmAt) { lastAlarmAt[pkg] = now }
                        }
                    }
                }
            )
        }.onFailure { log("alarm hook skipped: ${it.message}") }
    }

    private fun hookTelemetryApp(lpparam: XC_LoadPackage.LoadPackageParam) {
        // Cap very long / indefinite wakelocks inside telemetry apps only.
        runCatching {
            XposedHelpers.findAndHookMethod(
                "android.os.PowerManager\$WakeLock",
                lpparam.classLoader,
                "acquire",
                Long::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (!HookSwitches.wakelockCap()) return
                        val requested = param.args.firstOrNull() as? Long ?: return
                        if (requested == 0L || requested > MAX_WAKELOCK_MS) {
                            log(
                                "Capped wakelock ${requested}ms to ${MAX_WAKELOCK_MS}ms " +
                                    "in ${lpparam.packageName}"
                            )
                            param.args[0] = MAX_WAKELOCK_MS
                        }
                    }
                }
            )
        }.onFailure { log("wakelock timed hook skipped: ${it.message}") }

        runCatching {
            XposedHelpers.findAndHookMethod(
                "android.os.PowerManager\$WakeLock",
                lpparam.classLoader,
                "acquire",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (!HookSwitches.wakelockCap()) return
                        if (inHook.get() == true) return
                        inHook.set(true)
                        try {
                            log(
                                "Converted indefinite wakelock to ${MAX_WAKELOCK_MS}ms " +
                                    "in ${lpparam.packageName}"
                            )
                            XposedHelpers.callMethod(
                                param.thisObject, "acquire", MAX_WAKELOCK_MS
                            )
                            param.setResult(null)
                        } finally {
                            inHook.set(false)
                        }
                    }
                }
            )
        }.onFailure { log("wakelock indefinite hook skipped: ${it.message}") }
    }

    private fun log(message: String) {
        runCatching { XposedBridge.log("BatteryRock: $message") }
    }

    companion object {
        private const val APP_PACKAGE = "dev.sayanthrock.batteryrock"
        private const val MIN_ALARM_INTERVAL_MS = 30 * 60 * 1_000L
        private const val MAX_WAKELOCK_MS = 10 * 60 * 1_000L

        private val lastAlarmAt = mutableMapOf<String, Long>()
        private val inHook = ThreadLocal<Boolean>()

        /**
         * Telemetry/analytics packages only. Update packages
         * (com.oplus.romupdate, com.oplus.sau) are intentionally absent.
         */
        val TELEMETRY_PACKAGES = setOf(
            "com.oplus.onetrace",
            "com.oplus.appsense",
            "com.oplus.powermonitor",
            "com.oplus.logkit",
            "com.oplus.olc",
            "com.debug.loggerui",
            "com.realme.statisticsservice",
            "com.oneplus.statistics"
        )
    }
}

/** Reads the user's hook switches from the app's preference file. */
private object HookSwitches {

    private val prefs by lazy {
        XSharedPreferences("dev.sayanthrock.batteryrock", Prefs.FILE_HOOKS)
    }

    @Volatile
    private var lastReloadAt = 0L

    private fun read(key: String): Boolean = runCatching {
        val now = System.currentTimeMillis()
        if (now - lastReloadAt > 5_000L) {
            prefs.reload()
            lastReloadAt = now
        }
        prefs.getBoolean(key, false)
    }.getOrDefault(false)

    fun telemetryJobs(): Boolean = read(Prefs.KEY_HOOK_JOBS)
    fun telemetryAlarms(): Boolean = read(Prefs.KEY_HOOK_ALARMS)
    fun wakelockCap(): Boolean = read(Prefs.KEY_HOOK_WAKELOCK)
}
