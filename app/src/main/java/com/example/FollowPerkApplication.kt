package com.example

import android.app.Application
import com.example.data.FollowPerkDatabase
import com.example.data.FollowPerkRepository
import com.example.data.PreferencesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FollowPerkApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var repository: FollowPerkRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = FollowPerkDatabase.getInstance(this)
        val prefs = PreferencesStore(this)
        repository = FollowPerkRepository(database.dao(), prefs)
        appScope.launch {
            repository.ensureSeeded()
        }
    }
}
