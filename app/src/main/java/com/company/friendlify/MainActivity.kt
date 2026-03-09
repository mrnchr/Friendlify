package com.company.friendlify

import android.os.*
import android.widget.*
import androidx.activity.*
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.*
import com.company.friendlify.database.AppDatabase
import com.company.friendlify.ui.FriendlifyCanvas
import com.company.friendlify.ui.theme.FriendlifyTheme
import kotlinx.coroutines.*

class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels {
        val database = AppDatabase.getInstance(applicationContext)
        val repository = MainRepository(
            contactDao = database.contactDao(),
            meetingDao = database.meetingDao(),
            meetingParticipantDao = database.meetingParticipantDao()
        )
        MainViewModelFactory(repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val canvas = FriendlifyCanvas(viewModel)
        setContent { FriendlifyTheme { canvas.DrawCanvas() } }
    }
}