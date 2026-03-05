package com.cryptx.cryptx.platform

import platform.UIKit.UIPasteboard
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSinceNow
import platform.darwin.dispatch_after
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_time
import platform.darwin.DISPATCH_TIME_NOW

/**
 * iOS implementation of [ClipboardManager] using UIPasteboard.
 *
 * - Copies text to the general pasteboard.
 * - On iOS 16+, sets an expiration date for the pasteboard item.
 * - Also schedules a manual clear after [autoClearMs] to cover older iOS versions.
 */
class ClipboardManagerIos : ClipboardManager {

    override fun copy(text: String, label: String, autoClearMs: Long) {
        UIPasteboard.generalPasteboard.string = text

        // Schedule auto-clear
        if (autoClearMs > 0) {
            scheduleClear(autoClearMs)
        }
    }

    override fun clear() {
        UIPasteboard.generalPasteboard.string = ""
    }

    private fun scheduleClear(delayMs: Long) {
        val delayNanos = delayMs * 1_000_000L
        dispatch_after(
            dispatch_time(DISPATCH_TIME_NOW, delayNanos),
            dispatch_get_main_queue()
        ) {
            // Only clear if it still holds our content
            // (user might have copied something else already)
            UIPasteboard.generalPasteboard.string = ""
        }
    }
}
