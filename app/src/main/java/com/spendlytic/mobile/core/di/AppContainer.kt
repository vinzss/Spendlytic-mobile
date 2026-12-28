package com.spendlytic.mobile.core.di

import android.content.Context
import com.spendlytic.mobile.core.network.ApiClient
import com.spendlytic.mobile.core.preferences.UserPreferencesStore
import com.spendlytic.mobile.core.security.SecureTokenStorage
import com.spendlytic.mobile.data.local.SpendlyticDatabase
import com.spendlytic.mobile.data.repository.AuthRepository
import com.spendlytic.mobile.data.repository.FinanceRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val tokenStorage: SecureTokenStorage by lazy { SecureTokenStorage(appContext) }
    val preferencesStore: UserPreferencesStore by lazy { UserPreferencesStore(appContext) }
    val database: SpendlyticDatabase by lazy { SpendlyticDatabase.build(appContext) }
    val apiService by lazy { ApiClient.create(tokenStorage) }

    val authRepository: AuthRepository by lazy {
        AuthRepository(appContext, apiService, tokenStorage, database)
    }

    val financeRepository: FinanceRepository by lazy {
        FinanceRepository(apiService, database)
    }
}
