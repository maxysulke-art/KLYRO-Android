package com.maglev.engine.share

/**
 * Maglev's ShareHandoff can notify its Expo module when a pending share arrives.
 * KLYRO does not embed Expo, so this event hook intentionally has no listener.
 * Share storage and routing remain in Maglev's original ShareHandoff implementation.
 */
class MaglevQuickShareModule private constructor() {
    companion object {
        @JvmStatic
        fun notifyWaiting() = Unit
    }
}
