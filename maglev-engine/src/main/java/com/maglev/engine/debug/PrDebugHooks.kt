package com.maglev.engine.debug

import android.content.Context

/** KLYRO excludes Maglev's Expo-only PR WebView hooks. */
object PrDebugHooks {
    fun stopLog(context: Context, message: String) = Unit
    fun enabled(context: Context): Boolean = false
}
