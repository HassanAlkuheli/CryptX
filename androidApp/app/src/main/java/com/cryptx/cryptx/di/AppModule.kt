package com.cryptx.cryptx.di

import android.app.Application
import android.content.Context
import com.cryptx.cryptx.data.UserPreferencesRepository
import com.cryptx.cryptx.data.blockchain.BlockchainRepositoryFactory
import com.cryptx.cryptx.data.blockchain.PortfolioRepository
import com.cryptx.cryptx.data.blockchain.TransactionHistoryRepository
import com.cryptx.cryptx.data.wallet.WalletManager
import com.cryptx.cryptx.domain.repository.PriceRepository
import com.cryptx.cryptx.domain.repository.WalletCoreRepository
import com.cryptx.cryptx.domain.walletconnect.WCSessionManager
import com.cryptx.cryptx.platform.SecureStorage
import com.cryptx.cryptx.platform.SecureStorageAndroid
import com.cryptx.cryptx.usecase.*
import com.cryptx.cryptx.walletconnect.WCSessionManagerAndroid
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module providing all dependencies for the Android app.
 * Wired to REAL blockchain infrastructure — no fake data.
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
    fun providePriceRepository(): PriceRepository {
        return BlockchainRepositoryFactory.getPriceRepository()
    }

    @Provides
    @Singleton
    fun providePortfolioRepository(
        walletCoreRepository: WalletCoreRepository,
        priceRepository: PriceRepository
    ): PortfolioRepository {
        return PortfolioRepository(walletCoreRepository, priceRepository)
    }

    @Provides
    @Singleton
    fun provideTransactionHistoryRepository(
        walletCoreRepository: WalletCoreRepository
    ): TransactionHistoryRepository {
        return TransactionHistoryRepository(walletCoreRepository)
    }

    @Provides
    @Singleton
    fun provideUserPreferencesRepository(
        @ApplicationContext context: Context
    ): UserPreferencesRepository {
        return UserPreferencesRepository(context)
    }

    // ── Use Cases ──────────────────────────────────────────────────────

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

    // ── WalletConnect ──────────────────────────────────────────────────

    @Provides
    @Singleton
    fun provideWCSessionManager(@ApplicationContext context: Context): WCSessionManager {
        return WCSessionManagerAndroid(
            application = context as Application,
            projectId = "YOUR_WALLETCONNECT_PROJECT_ID",  // Replace with real project ID from cloud.walletconnect.com
        )
    }
}
