package ru.babushkaneyro.voiceanswerer.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.babushkaneyro.voiceanswerer.ui.theme.VoiceAnswererTheme

class MainActivity : ComponentActivity() {

    private val requestPermission = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNeededPermissions()
        setContent {
            var showSettings by remember { mutableStateOf(false) }
            var showJournal by remember { mutableStateOf(false) }
            VoiceAnswererTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    when {
                        showSettings -> SettingsScreen(onBack = { showSettings = false })
                        showJournal -> JournalScreen(onBack = { showJournal = false })
                        else -> {
                            val viewModel: AnswererViewModel = viewModel()
                            AnswererScreen(
                                viewModel = viewModel,
                                onOpenSettings = { showSettings = true },
                                onOpenJournal = { showJournal = true }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun requestNeededPermissions() {
        val permissions = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.RECORD_AUDIO)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (permissions.isNotEmpty()) {
            requestPermission.launch(permissions.toTypedArray())
        }
    }
}
