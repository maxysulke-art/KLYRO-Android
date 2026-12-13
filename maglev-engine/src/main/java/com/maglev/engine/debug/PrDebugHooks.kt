package com.maglev.engine.debug

import android.content.Context
import java.io.File

/**
 * KLYRO does not ship Maglev's Expo PR-debug module. Keep the engine's optional debug call sites
 * linkable while leaving those diagnostics disabled in this standalone app.
 */
object PrDebugHooks {
    fun stopLog(context: Context?, message: String) = Unit

    fun enabled(context: Context): Boolean = false

    fun write(context: Context): File? = null

    fun dumpText(context: Context): String = "debug hooks are off"
}
