package com.mgdevlab.opennutrilens

import android.app.Application
import com.mgdevlab.opennutrilens.core.di.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class OpenNutriLensApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@OpenNutriLensApplication)
            modules(appModules())
        }
    }
}
