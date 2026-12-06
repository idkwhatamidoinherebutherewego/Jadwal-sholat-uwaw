package com.jadwalsholat.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jadwalsholat.app.alarm.NotificationHelper
import com.jadwalsholat.app.location.LocationHelper
import com.jadwalsholat.app.ui.JadwalSholatTheme
import com.jadwalsholat.app.ui.MainScreen
import com.jadwalsholat.app.ui.MainViewModel
import com.jadwalsholat.app.ui.SettingsScreen
import com.jadwalsholat.app.worker.PrayerSyncWorker

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannels(this)
        PrayerSyncWorker.enqueuePeriodic(this)

        setContent {
            val vm: MainViewModel = viewModel()
            val uiState by vm.uiState.collectAsState()
            var showSettings by rememberSaveable { mutableStateOf(false) }

            val initialPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { result ->
                val locGranted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
                if (locGranted) vm.refreshLocation()
            }

            LaunchedEffect(Unit) {
                val needed = mutableListOf<String>()
                if (!LocationHelper.hasLocationPermission(this@MainActivity)) {
                    needed.add(Manifest.permission.ACCESS_FINE_LOCATION)
                    needed.add(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    needed.add(Manifest.permission.POST_NOTIFICATIONS)
                }
                if (needed.isNotEmpty()) {
                    initialPermLauncher.launch(needed.toTypedArray())
                } else {
                    vm.refreshLocation()
                }
            }

            BackHandler(enabled = showSettings) { showSettings = false }

            JadwalSholatTheme(darkModePref = uiState.settings.darkMode) {
                if (showSettings) {
                    SettingsScreen(
                        uiState = uiState,
                        onBack = { showSettings = false },
                        onUpdatePrayerConfig = vm::updatePrayerConfig,
                        onUpdateCalcMethod = vm::updateCalcMethod,
                        onUpdateMadhab = vm::updateMadhab,
                        onUpdateCustomAudio = vm::updateCustomAudio,
                        onUpdateDarkMode = vm::updateDarkMode,
                        onTestAlarm = vm::testAlarmNow
                    )
                } else {
                    MainScreen(
                        uiState = uiState,
                        onRefreshLocation = vm::refreshLocation,
                        onOpenSettings = { showSettings = true },
                        onUpdatePrayerConfig = vm::updatePrayerConfig,
                        onClearMessage = vm::clearStatusMessage
                    )
                }
            }
        }
    }
}
