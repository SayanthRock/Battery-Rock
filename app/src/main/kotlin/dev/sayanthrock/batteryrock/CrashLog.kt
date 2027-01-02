package dev.sayanthrock.batteryrock

import android.app.Application
import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/** Last-crash record that survives the process, for honest diagnosis. */
object CrashLog {
    fun record(context: Context, where: String, error: Throwable) {
        runCatching {
            val trace = StringWriter().also { error.printStackTrace(PrintWriter(it)) }
                .toString().take(12_000)
            File(context.filesDir, "last_crash.txt").writeText(
                "time=" + System.currentTimeMillis() + "\nwhere=" + where +
                    "\nthread=" + Thread.currentThread().name + "\n" + trace
            )
        }
    }

    fun <T> guard(context: Context, where: String, block: () -> T): T? =
        runCatching(block).onFailure { record(context, where, it) }.getOrNull()
}

class BatteryRockApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            CrashLog.record(this, "uncaught", error)
            if (previous != null) previous.uncaughtException(thread, error)
            else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }
}
