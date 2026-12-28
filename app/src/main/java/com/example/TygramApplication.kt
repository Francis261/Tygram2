package com.example

import android.app.Application
import com.example.data.local.TygramDatabase
import com.example.data.prefs.TygramPreferences
import com.example.data.repository.TygramRepository
import com.example.engine.GotdNativeBridge
import com.example.security.SessionKeystoreVault

class AppContainer(application: Application) {
    val database: TygramDatabase = TygramDatabase.getInstance(application)
    val preferences: TygramPreferences = TygramPreferences(application)
    val sessionVault: SessionKeystoreVault = SessionKeystoreVault(application)
    val gotdBridge: GotdNativeBridge = GotdNativeBridge(
        keystoreAvailableProvider = { sessionVault.isKeystoreReady() },
        hasSessionProvider = { sessionVault.hasEncryptedSession() },
    )
    val repository: TygramRepository = TygramRepository(
        database = database,
        preferences = preferences,
        bridge = gotdBridge,
        vault = sessionVault,
    )
}

class TygramApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
