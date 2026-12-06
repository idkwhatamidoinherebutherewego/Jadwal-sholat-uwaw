package com.jadwalsholat.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jadwalsholat.app.data.PrayerAlarmConfig
import com.jadwalsholat.app.data.PrayerType
import com.jadwalsholat.app.prayer.PrayerScheduleItem
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    uiState: MainUiState,
    onRefreshLocation: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdatePrayerConfig: (PrayerType, PrayerAlarmConfig) -> Unit,
    onClearMessage: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var editingItem by remember { mutableStateOf<PrayerScheduleItem?>(null) }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Jadwal Sholat", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    IconButton(onClick = onRefreshLocation) {
                        if (uiState.isRefreshingLocation) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.MyLocation, contentDescription = "Perbarui GPS")
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Pengaturan")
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
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HeroCountdownCard(uiState = uiState, onRefreshLocation = onRefreshLocation)

            Text(
                text = "Jadwal Hari Ini",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )

            uiState.todaySchedule.items.forEach { item ->
                PrayerRowCard(
                    item = item,
                    isNext = uiState.nextPrayer?.type == item.type,
                    isActive = uiState.activePrayerType == item.type,
                    onClick = { editingItem = item }
                )
            }

            Text(
                text = "Metode: ${uiState.settings.calcMethod.label} • Mazhab ${uiState.settings.madhab.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }

    editingItem?.let { current ->
        val latestConfig = uiState.settings.prayerConfigs[current.type] ?: current.config
        PrayerConfigBottomSheet(
            prayerType = current.type,
            config = latestConfig,
            onDismiss = { editingItem = null },
            onSave = { updated -> onUpdatePrayerConfig(current.type, updated) }
        )
    }
}

@Composable
private fun HeroCountdownCard(uiState: MainUiState, onRefreshLocation: () -> Unit) {
    val gradient = Brush.linearGradient(
        colors = listOf(Color(0xFF0B4F3E), Color(0xFF116A53), Color(0xFF0A3D30))
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onRefreshLocation() }
                    .padding(vertical = 2.dp)
            ) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFFF4C95D), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(uiState.settings.locationName, color = Color.White, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                text = String.format(Locale.US, "%.4f, %.4f", uiState.settings.latitude, uiState.settings.longitude),
                color = Color(0xFFB7E4D4),
                style = MaterialTheme.typography.labelSmall
            )
            HorizontalDivider(color = Color.White.copy(alpha = 0.16f), modifier = Modifier.padding(vertical = 4.dp))
            Text(uiState.todaySchedule.masehiDateText, color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(uiState.todaySchedule.hijriDateText, color = Color(0xFFF4C95D), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            val next = uiState.nextPrayer
            Text(
                text = if (next != null) "Menuju ${next.type.displayName} (${next.formattedTime})" else "Menghitung jadwal...",
                color = Color(0xFFD1FAE5),
                style = MaterialTheme.typography.labelLarge
            )
            Text(uiState.countdownText, color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        }
    }
}

@Composable
private fun PrayerRowCard(item: PrayerScheduleItem, isNext: Boolean, isActive: Boolean, onClick: () -> Unit) {
    val border = if (isNext) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
    val containerColor = when {
        isNext -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        isActive -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.surface
    }
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        border = border,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isNext) 2.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.type.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = if (isNext || isActive) FontWeight.Bold else FontWeight.Medium)
                    if (isNext) {
                        Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(6.dp)) {
                            Text("Berikutnya", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    } else if (isActive) {
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(6.dp)) {
                            Text("Aktif", color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                }
                val subBadges = buildList {
                    if (item.config.preEnabled) add("Pra -${item.config.preMinutes}m")
                    if (item.config.ihtiyatMinutes != 0) add("Ihtiyat ${if (item.config.ihtiyatMinutes > 0) "+" else ""}${item.config.ihtiyatMinutes}m")
                }.joinToString(" • ")
                if (subBadges.isNotEmpty()) {
                    Text(subBadges, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(item.formattedTime, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                val anyAlarm = item.config.exactEnabled || item.config.preEnabled
                Icon(
                    imageVector = if (anyAlarm) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                    contentDescription = "Atur Alarm",
                    tint = if (anyAlarm) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PrayerConfigBottomSheet(
    prayerType: PrayerType,
    config: PrayerAlarmConfig,
    onDismiss: () -> Unit,
    onSave: (PrayerAlarmConfig) -> Unit
) {
    val preMinuteOptions = listOf(5, 10, 15, 20, 30, 45, 60)
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Pengaturan ${prayerType.displayName}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Alarm Tepat Waktu", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Bunyi & notifikasi saat waktu tiba", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = config.exactEnabled, onCheckedChange = { onSave(config.copy(exactEnabled = it)) })
            }
            HorizontalDivider()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Alarm Sebelum Sholat", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Pengingat persiapan sebelum adzan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = config.preEnabled, onCheckedChange = { onSave(config.copy(preEnabled = it)) })
            }
            if (config.preEnabled) {
                Text("Jeda Waktu Sebelum Sholat:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    preMinuteOptions.forEach { mins ->
                        FilterChip(selected = config.preMinutes == mins, onClick = { onSave(config.copy(preMinutes = mins)) }, label = { Text("$mins mnt") })
                    }
                }
            }
            HorizontalDivider()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Koreksi Menit (Ihtiyat)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Sesuaikan jadwal (-15 s/d +15 mnt)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalIconButton(onClick = { if (config.ihtiyatMinutes > -15) onSave(config.copy(ihtiyatMinutes = config.ihtiyatMinutes - 1)) }) {
                        Icon(Icons.Default.Remove, contentDescription = "Kurangi")
                    }
                    Text("${if (config.ihtiyatMinutes > 0) "+" else ""}${config.ihtiyatMinutes}m", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FilledTonalIconButton(onClick = { if (config.ihtiyatMinutes < 15) onSave(config.copy(ihtiyatMinutes = config.ihtiyatMinutes + 1)) }) {
                        Icon(Icons.Default.Add, contentDescription = "Tambah")
                    }
                }
            }
        }
    }
}
