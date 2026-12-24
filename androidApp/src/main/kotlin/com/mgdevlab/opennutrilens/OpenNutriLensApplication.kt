package com.mgdevlab.opennutrilens

import android.app.Application
import com.mgdevlab.opennutrilens.core.di.appModules
import com.mgdevlab.opennutrilens.features.wear.data.PhoneWearSyncCoordinator
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class OpenNutriLensApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val koinApp = startKoin {
            androidContext(this@OpenNutriLensApplication)
            modules(appModules())
        }
        koinApp.koin.get<PhoneWearSyncCoordinator>().start()
    }
}
