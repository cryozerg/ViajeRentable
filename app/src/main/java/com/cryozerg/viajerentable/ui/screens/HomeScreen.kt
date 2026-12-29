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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.cryozerg.viajerentable.BuildConfig
import com.cryozerg.viajerentable.ads.AdBanner
import com.cryozerg.viajerentable.data.Verdict
import com.cryozerg.viajerentable.domain.Analysis
import com.cryozerg.viajerentable.ocr.ScreenReaderService
import com.cryozerg.viajerentable.overlay.OverlayController
import com.cryozerg.viajerentable.repository.AppRepository

@Suppress("ImplicitSamInstance")
@Composable
fun HomeScreen(
    repository: AppRepository,
    revision: Int,
    showBanner: Boolean,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val context = LocalContext.current
    var platformSettings by remember { mutableStateOf(repository.platformSettings) }
    var analysis by remember { mutableStateOf<Analysis?>(null) }
    var loading by remember { mutableStateOf(true) }
    var ocrStatus by remember { mutableStateOf(repository.ocrStatus) }
    var ocrActive by remember { mutableStateOf(false) }
    var accessEnabled by remember(context) {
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
            platformSettings = repository.platformSettings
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
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Viaje Rentable", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Análisis de rentabilidad en tiempo real",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusChip(label = if (ocrActive) "OCR activa" else "OCR inactiva", active = ocrActive)
                StatusChip(label = if (accessEnabled) "Accesibilidad activa" else "Accesibilidad off", active = accessEnabled)
            }

            if (!accessEnabled) {
                SectionCard("¿Por qué no aparece el globo?", color = MaterialTheme.colorScheme.errorContainer) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "⚠️",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.size(32.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "Activá la Accesibilidad para que la app detecte las ofertas y muestre el globo sobre Uber, Cabify, DiDi e inDrive.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                "Solo se lee el texto visible de la oferta en tu dispositivo. No se comparte con nadie.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Button(onClick = onOpenSettings) { Text("Ir a Ajustes") }
                    }
                }
            }

            PlatformSelector(
                settings = platformSettings,
                onSelect = { platformId ->
                    repository.platformSettings = platformSettings.copy(selectedPlatformId = platformId)
                    platformSettings = repository.platformSettings
                    analysis = repository.recomputeLatestOffer()
                },
            )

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
                    VerdictHeroCard(current, currency = repository.platformSettings.currency)

                    if (current.missingData.isNotEmpty()) {
                        Text(
                            "Faltan datos: ${current.missingData.joinToString(", ")}. Revisa tu vehículo.",
                            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    SectionCard("Datos leídos de la oferta") {
                        DetailRow("Distancia", "${formatNumber(current.distanceKm)} km")
                        DetailRow("Tiempo", "${formatNumber(current.minutes)} min")
                        DetailRow("Tarifa bruta (antes de app)", money(current.grossFare, platformSettings.currency))
                    }
                    SectionCard("Desglose de la plataforma y neto") {
                        DetailRow("Comisión ${platformSettings.activeLabel()}", "-${money(current.platformCommission, platformSettings.currency)}")
                        DetailRow("Descuentos / promos", "-${money(current.platformDiscount, platformSettings.currency)}")
                        DetailRow("Recibes de la app", money(current.payout, platformSettings.currency))
                        DetailRow("Combustible / energía", "-${money(current.fuelCost, platformSettings.currency)}")
                        DetailRow("Neto por km real", money(current.netPerKm, platformSettings.currency))
                        DetailRow("Ganancia neta real", money(current.net, platformSettings.currency))
                    }
                }
            }

            OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) { Text("Permisos y ajustes") }
            OutlinedButton(onClick = onOpenHistory, modifier = Modifier.fillMaxWidth()) { Text("Historial y ganancias") }

            if (BuildConfig.DEBUG) {
                OutlinedButton(
                    onClick = {
                        val today = repository.todaySummary()
                        OverlayController.get(context).show(
                            analysis = sampleAnalysis(platformSettings.activeRate(), platformSettings.activeLabel()),
                            onOpen = {},
                            onClose = {},
                            currency = platformSettings.currency,
                            todayNet = today.netEarnings,
                            todayTrips = today.tripCount,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Probar globo (debug)") }
            }

            if (showBanner) AdBanner()
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatusChip(label: String, active: Boolean) {
    val color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Row(
        modifier = Modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("●", color = color, style = MaterialTheme.typography.labelSmall)
        Text(label, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}

private fun sampleAnalysis(rate: com.cryozerg.viajerentable.data.PlatformRate?, platformName: String): Analysis =
    com.cryozerg.viajerentable.domain.FareAnalyzer.analyze(
        distanceKm = 7.2,
        minutes = 18.0,
        fare = 4000.0,
        vehicle = com.cryozerg.viajerentable.data.Vehicle(),
        settings = com.cryozerg.viajerentable.data.AppSettings(baseProfitPerKm = 350.0),
        platform = rate,
        platformName = platformName,
    )
