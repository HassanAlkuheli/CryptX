package com.cryptx.cryptx.platform

/**
 * Platform-agnostic interface for clipboard operations with security features.
 */
interface ClipboardManager {
    /**
     * Copy text to the system clipboard.
     * If autoClearMs > 0, the clipboard will be cleared after that many milliseconds.
     */
    fun copy(text: String, label: String = "CryptX", autoClearMs: Long = 60_000)

    /**
     * Clear the clipboard contents.
     */
    fun clear()
}
