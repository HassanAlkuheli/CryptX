package com.cryptx.cryptx.platform

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleWhenUnlockedThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.darwin.kCFBooleanTrue

/**
 * iOS SecureStorage implementation using Keychain Services.
 *
 * Entries are stored as `kSecClassGenericPassword` items with
 * `kSecAttrAccessibleWhenUnlockedThisDeviceOnly` protection,
 * meaning data is encrypted at rest, never backed up, and only
 * accessible while the device is unlocked.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class SecureStorageIos(
    private val serviceName: String = "com.cryptx.cryptx"
) : SecureStorage {

    override suspend fun store(key: String, value: String) {
        // Delete any existing item first to avoid duplicate errors
        delete(key)

        val data = (value as NSString).dataUsingEncoding(NSUTF8StringEncoding) ?: return

        val query = mapOf<Any?, Any?>(
            kSecClass to kSecClassGenericPassword,
            kSecAttrService to serviceName,
            kSecAttrAccount to key,
            kSecValueData to data,
            kSecAttrAccessible to kSecAttrAccessibleWhenUnlockedThisDeviceOnly
        )

        @Suppress("UNCHECKED_CAST")
        SecItemAdd(query as Map<Any?, *>, null)
    }

    override suspend fun retrieve(key: String): String? {
        val query = mapOf<Any?, Any?>(
            kSecClass to kSecClassGenericPassword,
            kSecAttrService to serviceName,
            kSecAttrAccount to key,
            kSecReturnData to kCFBooleanTrue,
            kSecMatchLimit to kSecMatchLimitOne
        )

        memScoped {
            val result = alloc<ObjCObjectVar<Any?>>()

            @Suppress("UNCHECKED_CAST")
            val status = SecItemCopyMatching(query as Map<Any?, *>, result.ptr)

            if (status == errSecSuccess) {
                val data = result.value as? NSData ?: return null
                return NSString.create(data = data, encoding = NSUTF8StringEncoding) as? String
            }
        }
        return null
    }

    override suspend fun delete(key: String) {
        val query = mapOf<Any?, Any?>(
            kSecClass to kSecClassGenericPassword,
            kSecAttrService to serviceName,
            kSecAttrAccount to key
        )

        @Suppress("UNCHECKED_CAST")
        SecItemDelete(query as Map<Any?, *>)
    }

    override suspend fun contains(key: String): Boolean {
        return retrieve(key) != null
    }

    override suspend fun clear() {
        val query = mapOf<Any?, Any?>(
            kSecClass to kSecClassGenericPassword,
            kSecAttrService to serviceName
        )

        @Suppress("UNCHECKED_CAST")
        SecItemDelete(query as Map<Any?, *>)
    }
}
