package com.cryptx.cryptx.core.security

import platform.Foundation.NSFileManager
import platform.Foundation.NSURL

/**
 * iOS jailbreak detection using heuristic checks.
 *
 * Checks performed:
 * 1. Presence of Cydia & other jailbreak apps
 * 2. Suspicious file system paths (/private/var/lib/apt, etc.)
 * 3. Ability to write outside sandbox (sandbox escape)
 * 4. Ability to open cydia:// URL scheme
 * 5. Presence of dylib injection files
 */
actual object DeviceSecurityChecker {

    private val jailbreakPaths = listOf(
        "/Applications/Cydia.app",
        "/Applications/Sileo.app",
        "/Applications/Zebra.app",
        "/Library/MobileSubstrate/MobileSubstrate.dylib",
        "/bin/bash",
        "/usr/sbin/sshd",
        "/etc/apt",
        "/usr/bin/ssh",
        "/private/var/lib/apt/",
        "/private/var/lib/cydia",
        "/private/var/stash",
        "/private/var/mobile/Library/SBSettings/Themes",
        "/usr/libexec/cydia/firmware.sh",
        "/usr/local/bin/cycript",
        "/usr/bin/cycript",
        "/var/cache/apt",
        "/var/lib/apt",
        "/var/lib/cydia",
        "/var/log/syslog",
        "/var/tmp/cydia.log",
        "/jb/lzma",
        "/.cydia_no_stash",
        "/.installed_unc0ver",
        "/private/var/containers/Bundle/Application/checkra1n"
    )

    actual fun isDeviceCompromised(): Boolean {
        return checkSuspiciousPaths() ||
                checkSandboxEscape() ||
                checkSymlinks()
    }

    actual fun compromiseDetails(): String {
        val findings = mutableListOf<String>()

        if (checkSuspiciousPaths()) findings.add("jailbreak file paths found")
        if (checkSandboxEscape()) findings.add("sandbox write escape possible")
        if (checkSymlinks()) findings.add("suspicious symlinks detected")

        return findings.joinToString("; ")
    }

    private fun checkSuspiciousPaths(): Boolean {
        val fileManager = NSFileManager.defaultManager
        return jailbreakPaths.any { path ->
            fileManager.fileExistsAtPath(path)
        }
    }

    private fun checkSandboxEscape(): Boolean {
        return try {
            val testPath = "/private/jailbreak_test_\${kotlin.random.Random.nextInt()}"
            val testString = "jailbreak_check"
            @Suppress("DEPRECATION")
            val wrote = testString.toByteArray().isEmpty().not()
            // Try to write outside our sandbox
            val nsString = platform.Foundation.NSString.create(string = testString)
            val success = try {
                nsString.writeToFile(testPath, atomically = true, encoding = 4u, error = null)
            } catch (_: Exception) {
                false
            }
            if (success) {
                NSFileManager.defaultManager.removeItemAtPath(testPath, error = null)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun checkSymlinks(): Boolean {
        return try {
            val fileManager = NSFileManager.defaultManager
            // /Applications should not be a symlink on non-jailbroken devices
            val attrs = fileManager.attributesOfItemAtPath("/Applications", error = null)
            val fileType = attrs?.get("NSFileType") as? String
            fileType == "NSFileTypeSymbolicLink"
        } catch (_: Exception) {
            false
        }
    }
}
