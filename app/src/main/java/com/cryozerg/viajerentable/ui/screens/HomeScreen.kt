package com.cryozerg.viajerentable.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.cryozerg.viajerentable.ads.AdBanner
import com.cryozerg.viajerentable.domain.Analysis
import com.cryozerg.viajerentable.ocr.ScreenReaderService
import com.cryozerg.viajerentable.repository.AppRepository
import java.util.Locale

@Composable
fun HomeScreen(
    repository: AppRepository,
    revision: Int,
    showBanner: Boolean,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val context = LocalContext.current
    var analysis by remember { mutableStateOf<Analysis?>(null) }
    var loading by remember { mutableStateOf(true) }
    var ocrStatus by remember { mutableStateOf(repository.ocrStatus) }
    var ocrActive by remember { mutableStateOf(false) }
    var accessEnabled by remember {
        mutableStateOf(
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                ?.contains(context.packageName) == true
        )
    }

    val projectionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val serviceIntent = Intent(context, ScreenReaderService::class.java).apply {
                putExtra(ScreenReaderService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenReaderService.EXTRA_RESULT_DATA, result.data)
            }
            runCatching { ContextCompat.startForegroundService(context, serviceIntent) }
            ocrActive = true
        } else {
            ocrActive = false
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projectionLauncher.launch(manager.createScreenCaptureIntent())
        } else {
            ocrActive = false
        }
    }

    fun startOcr() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projectionLauncher.launch(manager.createScreenCaptureIntent())
        }
    }

    LaunchedEffect(revision) {
        suspend fun refresh() {
            analysis = repository.latestOffer
            loading = false
            ocrStatus = repository.ocrStatus
            accessEnabled = Settings.Secure.getString(
                context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )?.contains(context.packageName) == true
        }
        refresh()
        repository.updates.collect { refresh() }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Análisis automático", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

            SectionCard("Lectura de pantalla (OCR)") {
                Text("Estado: ${if (ocrActive) "activa" else "inactiva"} · $ocrStatus", style = MaterialTheme.typography.bodySmall)
                Text(
                    "Lee la tarifa de Uber, Cabify, DiDi o InDrive cuando la notificación no trae el monto.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Button(onClick = { startOcr() }, enabled = !ocrActive, modifier = Modifier.fillMaxWidth()) {
                    Text("Activar lectura de pantalla")
                }
                if (ocrActive) {
                    OutlinedButton(
                        onClick = {
                            context.stopService(Intent(context, ScreenReaderService::class.java))
                            ocrActive = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Detener lectura") }
                }
            }

            if (!accessEnabled && !ocrActive) {
                SectionCard("Lectura automática") {
                    Text(
                        "Para detectar ofertas sin capturas, activa la accesibilidad en Ajustes.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) { Text("Ir a Ajustes") }
                }
            }

            when {
                loading -> Text("Leyendo la última oferta…")
                analysis == null -> SectionCard("Sin ofertas aún") {
                    Text(
                        "Cuando aparezca una oferta, la app la analizará y mostrará si te conviene aceptarla.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                else -> {
                    val current = analysis!!
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = current.verdict.color),
                    ) {
                        Column(Modifier.padding(20.dp)) {
                            Text(current.verdict.label, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(money(current.net), color = Color.White, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                            Text("$/km Uber: ${money(current.reportedPerKm)} · Mínimo: ${money(current.targetPerKm)}/km", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                            Text("$/h Uber: ${money(current.reportedPerHour)} · Mínimo: ${money(current.targetPerHour)}/h", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (current.missingData.isNotEmpty()) {
                        Text(
                            "Faltan datos: ${current.missingData.joinToString(", ")}. Revisa tu vehículo.",
                            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    SectionCard("Datos leídos de la oferta") {
                        DetailRow("Distancia", "${format(current.distanceKm)} km")
                        DetailRow("Tiempo", "${format(current.minutes)} min")
                        DetailRow("Tarifa", money(current.fare))
                    }
                    SectionCard("Desglose informativo") {
                        DetailRow("Combustible / energía", "-${money(current.fuelCost)}")
                        DetailRow("Costo operativo por km", money(current.operatingCostPerKm))
                        DetailRow("Neto por km", money(current.netPerKm))
                        DetailRow("Ganancia neta", money(current.net))
                    }
                }
            }

            OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) { Text("Permisos y ajustes") }
            OutlinedButton(onClick = onOpenHistory, modifier = Modifier.fillMaxWidth()) { Text("Historial y ganancias") }
            if (showBanner) AdBanner()
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

private fun money(value: Double): String = String.format(Locale.getDefault(), "$ %.2f", value)
private fun format(value: Double): String = String.format(Locale.getDefault(), "%.2f", value)
