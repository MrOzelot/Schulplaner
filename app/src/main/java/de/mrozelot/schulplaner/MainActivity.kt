package de.mrozelot.schulplaner

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import de.mrozelot.schulplaner.reminders.Notifications
import de.mrozelot.schulplaner.ui.AppRoot
import de.mrozelot.schulplaner.ui.theme.SchulplanerTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private fun requestNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && !Notifications.canPost(this)) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        requestNotifications()
        setContent {
            SchulplanerTheme {
                AppRoot(vm, onRequestNotifications = { requestNotifications() })
            }
        }
    }
}
