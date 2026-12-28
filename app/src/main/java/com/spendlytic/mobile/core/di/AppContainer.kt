package com.spendlytic.mobile.core.di

import android.content.Context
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

    val authRepository: AuthRepository by lazy {
        AuthRepository(appContext, tokenStorage, database)
    }

    val financeRepository: FinanceRepository by lazy {
        FinanceRepository(tokenStorage, database)
    }
}
