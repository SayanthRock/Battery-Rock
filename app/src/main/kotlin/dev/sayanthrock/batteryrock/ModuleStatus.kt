package dev.sayanthrock.batteryrock

/**
 * Returns true only when LSPosed has loaded this module into the app's own
 * process and hooked this method. In a normal (non-root) install it stays
 * false, and the UI says so honestly.
 */
object ModuleStatus {
    @JvmStatic
    fun isModuleActive(): Boolean = false
}
