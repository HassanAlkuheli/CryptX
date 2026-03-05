package com.cryptx.cryptx.di

import android.content.Context
import com.cryptx.cryptx.data.wallet.WalletManager
import com.cryptx.cryptx.domain.repository.WalletCoreRepository
import com.cryptx.cryptx.platform.BiometricAuth
import com.cryptx.cryptx.platform.BiometricAuthAndroid
import com.cryptx.cryptx.platform.SecureStorage
import com.cryptx.cryptx.platform.SecureStorageAndroid
import com.cryptx.cryptx.repository.*
import com.cryptx.cryptx.usecase.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module providing all shared-module dependencies for the Android app.
 *
 * Provides:
 * - Platform abstractions (SecureStorage, BiometricAuth)
 * - Repository implementations
 * - Use cases
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    // ── Platform Abstractions ──────────────────────────────────────────

    @Provides
    @Singleton
    fun provideSecureStorage(@ApplicationContext context: Context): SecureStorage {
        return SecureStorageAndroid(context)
    }

    // ── Core Repositories ──────────────────────────────────────────────

    @Provides
    @Singleton
    fun provideWalletCoreRepository(secureStorage: SecureStorage): WalletCoreRepository {
        return WalletManager(secureStorage)
    }

    @Provides
    @Singleton
    fun provideWalletRepository(): WalletRepository {
        return WalletRepositoryImpl()
    }

    @Provides
    @Singleton
    fun provideNetworkRepository(): NetworkRepository {
        return NetworkRepositoryImpl()
    }

    @Provides
    @Singleton
    fun provideProfileRepository(): ProfileRepository {
        return ProfileRepositoryImpl()
    }

    @Provides
    @Singleton
    fun provideSymbolPriceRepository(): SymbolPriceRepository {
        return SymbolPriceRepositoryImpl()
    }

    @Provides
    @Singleton
    fun provideTransactionRepository(): TransactionRepository {
        return TransactionRepositoryImpl()
    }

    // ── Use Cases ──────────────────────────────────────────────────────

    @Provides
    @Singleton
    fun provideGetWalletUseCase(walletRepository: WalletRepository): GetWalletUseCase {
        return GetWalletUseCase(walletRepository)
    }

    @Provides
    @Singleton
    fun provideSendTransactionUseCase(
        walletRepository: WalletRepository,
        networkRepository: NetworkRepository,
        validateAddressUseCase: ValidateAddressUseCase
    ): SendTransactionUseCase {
        return SendTransactionUseCase(walletRepository, networkRepository, validateAddressUseCase)
    }

    @Provides
    @Singleton
    fun provideGetProfileUseCase(profileRepository: ProfileRepository): GetProfileUseCase {
        return GetProfileUseCase(profileRepository)
    }

    @Provides
    @Singleton
    fun provideGetHoldingUseCase(
        walletRepository: WalletRepository,
        priceRepository: SymbolPriceRepository
    ): GetHoldingUseCase {
        return GetHoldingUseCase(walletRepository, priceRepository)
    }

    @Provides
    @Singleton
    fun provideValidateAddressUseCase(): ValidateAddressUseCase {
        return ValidateAddressUseCase()
    }

    @Provides
    @Singleton
    fun provideTransactionUseCase(walletCoreRepository: WalletCoreRepository): TransactionUseCase {
        return TransactionUseCase(walletCoreRepository)
    }

    @Provides
    @Singleton
    fun provideGenerateReceiveAddressUseCase(walletCoreRepository: WalletCoreRepository): GenerateReceiveAddressUseCase {
        return GenerateReceiveAddressUseCase(walletCoreRepository)
    }

    @Provides
    @Singleton
    fun provideEstimateFeeUseCase(): EstimateFeeUseCase {
        return EstimateFeeUseCase()
    }
}
