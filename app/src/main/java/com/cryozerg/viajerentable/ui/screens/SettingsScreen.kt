package com.cryozerg.viajerentable.ui.screens

import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cryozerg.viajerentable.BuildConfig
import com.cryozerg.viajerentable.domain.FareAnalyzer
import com.cryozerg.viajerentable.overlay.OverlayController
import com.cryozerg.viajerentable.repository.AppRepository

@Suppress("BatteryLife")
@Composable
fun SettingsScreen(
    repository: AppRepository,
    revision: Int,
    showBanner: Boolean,
    privacyOptionsRequired: Boolean,
    onPrivacyOptions: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var overlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var listenerGranted by remember { mutableStateOf(NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)) }
    var accessibilityGranted by remember {
        mutableStateOf(Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)?.contains(context.packageName) == true)
    }
    var batteryIgnored by remember {
        mutableStateOf((context.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(context.packageName))
    }
    var platformSettings by remember { mutableStateOf(repository.platformSettings) }
    var customCountry by remember { mutableStateOf(if (platformSettings.countryCode == "CUSTOM") platformSettings.countryName else "") }
    var customCurrency by remember { mutableStateOf(if (platformSettings.countryCode == "CUSTOM") platformSettings.currency else "$") }

    LaunchedEffect(revision) {
        platformSettings = repository.platformSettings
        if (platformSettings.countryCode == "CUSTOM") {
            customCountry = platformSettings.countryName
            customCurrency = platformSettings.currency
        }
    }

    fun applyCountry(preset: com.cryozerg.viajerentable.data.CountryPreset) {
        val updated = if (preset.code == "CUSTOM") {
            repository.platformSettings.withCountry(preset).copy(
                countryName = customCountry.ifBlank { preset.name },
                currency = customCurrency.ifBlank { preset.currency },
            )
        } else repository.platformSettings.withCountry(preset)
        repository.platformSettings = updated
        platformSettings = updated
        repository.recomputeLatestOffer()
    }

    fun openUrl(url: String) { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }

    DisposableEffect(lifecycle) {
        val observer = object : DefaultLifecycleObserver {
            override fun onResume(owner: LifecycleOwner) {
                overlayGranted = Settings.canDrawOverlays(context)
                listenerGranted = NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
                accessibilityGranted = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)?.contains(context.packageName) == true
                batteryIgnored = (context.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(context.packageName)
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionCard("País, moneda y comisiones de plataforma") {
                CountrySelector(settings = platformSettings, onSelect = { applyCountry(it) })
                if (platformSettings.countryCode == "CUSTOM") {
                    OutlinedTextField(
                        value = customCountry,
                        onValueChange = {
                            customCountry = it
                            val updated = platformSettings.copy(countryName = it.ifBlank { "Otro país" })
                            repository.platformSettings = updated
                            platformSettings = updated
                        },
                        label = { Text("Nombre de tu país") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = customCurrency,
                        onValueChange = {
                            customCurrency = it
                            val updated = platformSettings.copy(currency = it.ifBlank { "$" })
                            repository.platformSettings = updated
                            platformSettings = updated
                        },
                        label = { Text("Símbolo de moneda") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                PlatformRatesEditor(
                    settings = platformSettings,
                    onUpdate = { rate ->
                        val updated = platformSettings.withRate(rate)
                        repository.platformSettings = updated
                        platformSettings = updated
                        repository.recomputeLatestOffer()
                    },
                )
            }

            SectionCard("Permisos") {
                Text("Globo sobre otras apps: ${if (overlayGranted) "activo" else "pendiente"}")
                if (!overlayGranted) {
                    Button(onClick = { context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri())) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Permitir superposición")
                    }
                }
                Text("Lectura de notificaciones: ${if (listenerGranted) "activa" else "pendiente"}")
                if (!listenerGranted) {
                    Button(onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Activar lector de notificaciones")
                    }
                }
                Text("Optimización de batería: ${if (batteryIgnored) "desactivada" else "activa"}")
                if (!batteryIgnored) {
                    Button(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, "package:${context.packageName}".toUri())) } }, modifier = Modifier.fillMaxWidth()) {
                        Text("Excluir de optimización de batería")
                    }
                }
            }

            SectionCard("Lectura automática (recomendada)") {
                Text("Accesibilidad: ${if (accessibilityGranted) "activa" else "pendiente"}")
                Text("Lee el texto de la oferta directamente de Uber, Cabify, DiDi o InDrive, sin capturas.", style = MaterialTheme.typography.bodySmall)
                if (!accessibilityGranted) {
                    Button(onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Activar lectura automática")
                    }
                }
                Text("Servicio conectado: ${if (repository.accessibilityConnected) "sí" else "no"}", style = MaterialTheme.typography.bodySmall)
            }

            SectionCard("Publicidad y legal") {
                Text(
                    when {
                        !BuildConfig.ADS_ENABLED -> "La publicidad no está configurada en esta compilación."
                        !showBanner -> "Los anuncios están a la espera del consentimiento de privacidad."
                        else -> "La app muestra anuncios discretos para financiar su desarrollo."
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
                if (privacyOptionsRequired) {
                    OutlinedButton(onClick = onPrivacyOptions, modifier = Modifier.fillMaxWidth()) { Text("Opciones de privacidad") }
                }
                if (BuildConfig.PRIVACY_POLICY_URL.isNotBlank()) {
                    OutlinedButton(onClick = { openUrl(BuildConfig.PRIVACY_POLICY_URL) }, modifier = Modifier.fillMaxWidth()) { Text("Política de privacidad") }
                }
                if (BuildConfig.TERMS_URL.isNotBlank()) {
                    OutlinedButton(onClick = { openUrl(BuildConfig.TERMS_URL) }, modifier = Modifier.fillMaxWidth()) { Text("Términos y condiciones") }
                }
            }

            SectionCard("Diagnóstico") {
                Text("Lector de notificaciones: ${if (repository.listenerConnected) "conectado" else "desconectado"}")
                Text("Accesibilidad: ${if (repository.accessibilityConnected) "conectada" else "desconectada"}")
                Text("Notificaciones de apps de viaje: ${repository.notificationCount}")
                Text("OCR: ${repository.ocrStatus} · textos leídos: ${repository.ocrCount}")
                Text("Último OCR: ${repository.lastOcrText.take(200).ifBlank { "-" }}")
                Text("Último paquete: ${repository.lastNotificationPackage.ifBlank { "-" }}")
                Text("Último texto: ${repository.lastNotificationText.take(180).ifBlank { "-" }}")
                Button(
                    onClick = {
                        val sample = FareAnalyzer.analyze(
                            distanceKm = 8.0,
                            minutes = 15.0,
                            fare = 12_000.0,
                            vehicle = repository.vehicle,
                            settings = repository.settings,
                            platform = platformSettings.activeRate(),
                            platformName = platformSettings.activeLabel(),
                        )
                        val today = repository.todaySummary()
                        val overlay = OverlayController.get(context)
                        overlay.show(
                            analysis = sample,
                            onOpen = {},
                            onClose = { overlay.hide() },
                            currency = platformSettings.currency,
                            todayNet = today.netEarnings,
                            todayTrips = today.tripCount,
                        )
                    },
                    enabled = overlayGranted,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (overlayGranted) "Probar globo" else "Activa la superposición para probar") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
