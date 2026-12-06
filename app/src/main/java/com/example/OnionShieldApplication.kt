package com.example

import android.app.Application
import com.example.data.repository.FirestoreClientProvider
import com.example.security.UserGeminiKeyStore
import com.example.security.ensureFirebaseAppInitialized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class OnionShieldApplication : Application() {
    private val appInitScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        runCatching { ensureFirebaseAppInitialized(this) }
        appInitScope.launch {
            // Initialize Firestore named instance with explicit PersistentCacheSettings off the main thread
            // so cold-start frame rendering stays fast while offline cache warms up.
            runCatching { FirestoreClientProvider.getInstance(this@OnionShieldApplication) }
            runCatching { UserGeminiKeyStore.syncFromPrefs(this@OnionShieldApplication) }
        }
    }
}
