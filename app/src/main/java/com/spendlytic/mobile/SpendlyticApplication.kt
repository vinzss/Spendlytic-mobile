package com.spendlytic.mobile

import android.app.Application
import com.spendlytic.mobile.core.di.AppContainer
import com.spendlytic.mobile.core.security.CacheCleaner

class SpendlyticApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        CacheCleaner.pruneExpiredExports(this)
    }
}
