package com.jadwalsholat.app.ui

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.jadwalsholat.app.data.CalcMethodOption
import com.jadwalsholat.app.data.DarkModePref
import com.jadwalsholat.app.data.MadhabOption
import com.jadwalsholat.app.data.PrayerAlarmConfig
import com.jadwalsholat.app.data.PrayerType
import com.jadwalsholat.app.location.LocationHelper

@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onUpdatePrayerConfig: (PrayerType, PrayerAlarmConfig) -> Unit,
    onUpdateCalcMethod: (CalcMethodOption) -> Unit,
    onUpdateMadhab: (MadhabOption) -> Unit,
    onUpdateCustomAudio: (String?, String?) -> Unit,
    onUpdateDarkMode: (DarkModePref) -> Unit,
    onTestAlarm: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    var resumeTick by remember { mutableIntStateOf(0) }
    var editingPrayer by remember { mutableStateOf<PrayerType?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resumeTick++ }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onUpdateCustomAudio(uri.toString(), queryFileName(context, uri))
        }
    }

    val hasLocation = remember(resumeTick) { LocationHelper.hasLocationPermission(context) }
    val hasNotification = remember(resumeTick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }
    val hasExactAlarm = remember(resumeTick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()
        } else true
    }
    val isBatteryUnrestricted = remember(resumeTick) {
        (context.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(context.packageName)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pengaturan", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionCard(title = "Cek Kesehatan Izin (Wajib untuk Alarm)") {
                PermissionRow("Izin Lokasi (GPS)", hasLocation) {
                    permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                }
                HorizontalDivider()
                PermissionRow("Izin Notifikasi", hasNotification) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                    }
                }
                HorizontalDivider()
                PermissionRow("Alarm Tepat Waktu", hasExactAlarm) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:${context.packageName}")
                            })
                        }
                    }
                }
                HorizontalDivider()
                PermissionRow("Bebas Optimasi Baterai", isBatteryUnrestricted) {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        })
                    }.onFailure {
                        runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                    }
                }
            }

            SectionCard(title = "Suara Adzan & Pengingat") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AudioFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(uiState.settings.customAudioName ?: "Default Alarm Sistem Android", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { audioPicker.launch(arrayOf("audio/*")) }, modifier = Modifier.weight(1f)) {
                        Text("Pilih MP3 HP")
                    }
                    OutlinedButton(onClick = { onUpdateCustomAudio(null, null) }) { Text("Reset") }
                }
                OutlinedButton(onClick = onTestAlarm, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Uji Suara & Notifikasi Alarm")
                }
            }

            SectionCard(title = "Alarm Sebelum Sholat & Ihtiyat") {
                PrayerType.entries.forEachIndexed { idx, type ->
                    val cfg = uiState.settings.prayerConfigs[type] ?: PrayerAlarmConfig(type.isFardhu)
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { editingPrayer = type }.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(type.displayName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
                            val desc = buildString {
                                append(if (cfg.exactEnabled) "Adzan: Aktif" else "Adzan: Mati")
                                append(" • ")
                                append(if (cfg.preEnabled) "Pra: -${cfg.preMinutes}m" else "Pra: Mati")
                                if (cfg.ihtiyatMinutes != 0) append(" • Ihtiyat: ${if (cfg.ihtiyatMinutes > 0) "+" else ""}${cfg.ihtiyatMinutes}m")
                            }
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("Ubah", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    }
                    if (idx < PrayerType.entries.lastIndex) HorizontalDivider()
                }
            }

            SectionCard(title = "Metode Perhitungan") {
                CalcMethodOption.entries.forEach { method ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onUpdateCalcMethod(method) }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = uiState.settings.calcMethod == method, onClick = { onUpdateCalcMethod(method) })
                        Text(method.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            SectionCard(title = "Mazhab Waktu Ashar") {
                MadhabOption.entries.forEach { madhab ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onUpdateMadhab(madhab) }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = uiState.settings.madhab == madhab, onClick = { onUpdateMadhab(madhab) })
                        Text(madhab.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            SectionCard(title = "Tema Tampilan") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DarkModePref.entries.forEach { pref ->
                        FilterChip(selected = uiState.settings.darkMode == pref, onClick = { onUpdateDarkMode(pref) }, label = { Text(pref.label) })
                    }
                }
            }
        }
    }

    editingPrayer?.let { type ->
        val cfg = uiState.settings.prayerConfigs[type] ?: PrayerAlarmConfig(type.isFardhu)
        PrayerConfigBottomSheet(
            prayerType = type,
            config = cfg,
            onDismiss = { editingPrayer = null },
            onSave = { updated -> onUpdatePrayerConfig(type, updated) }
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun PermissionRow(title: String, granted: Boolean, onFix: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (granted) Color(0xFF10B981) else Color(0xFFF59E0B)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(
                    text = if (granted) "Aktif" else "Perlu Diaktifkan",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (granted) Color(0xFF10B981) else Color(0xFFF59E0B)
                )
            }
        }
        if (!granted) TextButton(onClick = onFix) { Text("Aktifkan") }
    }
}

private fun queryFileName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }.getOrNull()
}
