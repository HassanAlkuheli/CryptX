package com.cryptx.cryptx.platform

import android.content.ClipData
import android.content.Context
import android.os.Handler
import android.os.Looper

/**
 * Android implementation of [ClipboardManager] using the system ClipboardManager.
 *
 * - Copies text with a label to the system clipboard.
 * - Auto-clears after [autoClearMs] milliseconds (default 60s) to protect
 *   sensitive data like addresses and mnemonics from remaining on the clipboard.
 * - On API 33+ the system automatically redacts clipboard previews for
 *   items flagged as sensitive; we set ClipDescription.EXTRA_IS_SENSITIVE.
 */
class ClipboardManagerAndroid(
    private val context: Context
) : ClipboardManager {

    private val handler = Handler(Looper.getMainLooper())
    private var pendingClearRunnable: Runnable? = null

    override fun copy(text: String, label: String, autoClearMs: Long) {
        val systemClipboard = context.getSystemService(Context.CLIPBOARD_SERVICE)
                as android.content.ClipboardManager
        val clip = ClipData.newPlainText(label, text)

        // Mark as sensitive on API 33+ (prevents clipboard preview)
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            clip.description.extras = android.os.PersistableBundle().apply {
                putBoolean("android.content.extra.IS_SENSITIVE", true)
            }
        }

        systemClipboard.setPrimaryClip(clip)

        // Schedule auto-clear
        if (autoClearMs > 0) {
            scheduleClear(systemClipboard, autoClearMs)
        }
    }

    override fun clear() {
        val systemClipboard = context.getSystemService(Context.CLIPBOARD_SERVICE)
                as android.content.ClipboardManager

        cancelPendingClear()

        if (android.os.Build.VERSION.SDK_INT >= 28) {
            systemClipboard.clearPrimaryClip()
        } else {
            systemClipboard.setPrimaryClip(ClipData.newPlainText("", ""))
        }
    }

    private fun scheduleClear(
        clipboard: android.content.ClipboardManager,
        delayMs: Long
    ) {
        cancelPendingClear()

        val runnable = Runnable {
            try {
                if (android.os.Build.VERSION.SDK_INT >= 28) {
                    clipboard.clearPrimaryClip()
                } else {
                    clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
                }
            } catch (_: Exception) {
                // Context may be dead — fail silently
            }
        }
        pendingClearRunnable = runnable
        handler.postDelayed(runnable, delayMs)
    }

    private fun cancelPendingClear() {
        pendingClearRunnable?.let { handler.removeCallbacks(it) }
        pendingClearRunnable = null
    }
}
