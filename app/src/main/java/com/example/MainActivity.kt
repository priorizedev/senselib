package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.room.Room
import com.example.data.SstDatabase
import com.example.data.SstRepository
import com.example.data.supabase.AuthPreferences
import com.example.data.supabase.SupabaseAuthManager
import com.example.data.supabase.SupabaseSyncManager
import com.example.ui.screens.MainSstApp
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.SstViewModel
import com.example.ui.viewmodel.SstViewModelFactory

class MainActivity : ComponentActivity() {

    // Initialize Room Database, DAO and Repository lazily
    private val database by lazy {
        Room.databaseBuilder(
            applicationContext,
            SstDatabase::class.java,
            "priorize_sst_database"
        )
        .fallbackToDestructiveMigration()
        .build()
    }

    private val repository by lazy {
        SstRepository(database.sstDao())
    }

    private val authPreferences by lazy {
        AuthPreferences(applicationContext)
    }

    private val authManager by lazy {
        SupabaseAuthManager(authPreferences)
    }

    private val syncManager by lazy {
        SupabaseSyncManager(database.sstDao(), authPreferences)
    }

    // Modern ViewModel resolution with custom constructor injection
    private val viewModel: SstViewModel by viewModels {
        SstViewModelFactory(repository, authPreferences, authManager, syncManager)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Enable edge-to-edge full window draws
        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainSstApp(viewModel = viewModel)
                }
            }
        }
    }
}
