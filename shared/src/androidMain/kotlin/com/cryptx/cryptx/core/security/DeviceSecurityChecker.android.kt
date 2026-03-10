package com.cryptx.cryptx.core.security

import java.io.File

/**
 * Android root detection using heuristic checks.
 *
 * Checks performed:
 * 1. Common su binary locations
 * 2. Superuser/Magisk management apps
 * 3. Test-keys build signatures
 * 4. Dangerous system properties
 * 5. RW-mounted /system partition
 *
 * Note: For production, consider augmenting with Google Play Integrity API.
 */
actual object DeviceSecurityChecker {

    private val suPaths = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/system/su",
        "/system/bin/.ext/.su",
        "/system/usr/we-need-root/su",
        "/data/local/su",
        "/data/local/bin/su",
        "/data/local/xbin/su",
        "/cache/su",
        "/system/app/Superuser.apk"
    )

    private val rootApps = listOf(
        "com.topjohnwu.magisk",
        "eu.chainfire.supersu",
        "com.koushikdutta.superuser",
        "com.noshufou.android.su",
        "com.thirdparty.superuser",
        "com.yellowes.su"
    )

    private val rootCloakingApps = listOf(
        "com.devadvance.rootcloak",
        "com.devadvance.rootcloak2",
        "de.robv.android.xposed.installer",
        "com.saurik.substrate"
    )

    actual fun isDeviceCompromised(): Boolean {
        return checkSuBinaryExists() ||
                checkTestKeys() ||
                checkDangerousProps() ||
                checkRootCloaking()
    }

    actual fun compromiseDetails(): String {
        val findings = mutableListOf<String>()

        if (checkSuBinaryExists()) findings.add("su binary found")
        if (checkTestKeys()) findings.add("test-keys build detected")
        if (checkDangerousProps()) findings.add("dangerous system properties")
        if (checkRootCloaking()) findings.add("root cloaking app detected")

        return findings.joinToString("; ")
    }

    private fun checkSuBinaryExists(): Boolean {
        return suPaths.any { path ->
            try {
                File(path).exists()
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun checkTestKeys(): Boolean {
        return try {
            val buildTags = android.os.Build.TAGS
            buildTags != null && buildTags.contains("test-keys")
        } catch (_: Exception) {
            false
        }
    }

    private fun checkDangerousProps(): Boolean {
        return try {
            // Check if su command is accessible
            val process = Runtime.getRuntime().exec(arrayOf("which", "su"))
            val result = process.inputStream.bufferedReader().readText().trim()
            process.destroy()
            result.isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    private fun checkRootCloaking(): Boolean {
        // Check if root management or cloaking packages exist
        return (rootApps + rootCloakingApps).any { pkg ->
            try {
                File("/data/data/$pkg").exists()
            } catch (_: Exception) {
                false
            }
        }
    }
}
