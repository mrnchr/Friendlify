package com.company.friendlify

import android.app.*
import com.company.friendlify.database.*
import kotlinx.coroutines.*

class FriendlifyApp : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        val database = AppDatabase.getInstance(this)
        val repository = MainRepository(
            database.contactDao(),
            database.meetingDao(),
            database.meetingParticipantDao()
        )

        applicationScope.launch {
            repository.preloadIfEmpty()
        }
    }
}