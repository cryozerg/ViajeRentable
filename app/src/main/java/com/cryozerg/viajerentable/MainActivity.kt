package com.cryozerg.viajerentable

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.android.gms.ads.MobileAds
import com.cryozerg.viajerentable.ads.ConsentManager
import com.cryozerg.viajerentable.repository.AppRepository
import com.cryozerg.viajerentable.ui.screens.HistoryScreen
import com.cryozerg.viajerentable.ui.screens.HomeScreen
import com.cryozerg.viajerentable.data.CountryPreset
import com.cryozerg.viajerentable.ui.screens.CountrySelector
import com.cryozerg.viajerentable.ui.screens.JornadaScreen
import com.cryozerg.viajerentable.ui.screens.SettingsScreen
import com.cryozerg.viajerentable.ui.screens.VehicleScreen
import com.cryozerg.viajerentable.ui.theme.ViajeRentableTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = AppRepository.get(this)
        setContent {
            ViajeRentableTheme {
                AppContent(repository = repository)
            }
        }
    }
}

@Composable
private fun AppContent(repository: AppRepository) {
    var disclosureAccepted by remember { mutableStateOf(repository.accessibilityDisclosureAccepted) }
    var countryConfigured by remember { mutableStateOf(repository.platformSettings.countryCode.isNotBlank()) }
    var selectedCountry by remember { mutableStateOf<CountryPreset?>(null) }
    var customCountry by remember { mutableStateOf("") }
    var customCurrency by remember { mutableStateOf("$") }
    var revision by remember { mutableIntStateOf(0) }
    var tab by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val activity = context as? Activity
    val consentManager = remember { ConsentManager(context) }
    var canRequestAds by remember { mutableStateOf(false) }
    var privacyOptionsRequired by remember { mutableStateOf(false) }
    var adsInitialized by remember { mutableStateOf(false) }
    val showBanner = BuildConfig.ADS_ENABLED && canRequestAds

    LaunchedEffect(Unit) {
        if (BuildConfig.ADS_ENABLED && activity != null) {
            fun refreshAdsState() {
                val allowed = consentManager.canRequestAds
                canRequestAds = allowed
                privacyOptionsRequired = consentManager.privacyOptionsRequired
                if (allowed && !adsInitialized) {
                    adsInitialized = true
                    MobileAds.initialize(context.applicationContext)
                }
            }
            consentManager.gatherConsent(activity) { refreshAdsState() }
            refreshAdsState()
        }
    }

    if (!disclosureAccepted) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Uso del servicio de accesibilidad") },
            text = {
                Text(
                    "Para detectar ofertas automáticamente sin capturas de pantalla, Viaje Rentable usa un servicio " +
                        "de accesibilidad para leer únicamente el texto visible de las apps de viaje: tarifa, " +
                        "distancia y tiempo. El texto se procesa solo en tu dispositivo para mostrar el globo de " +
                        "rentabilidad. La app no modifica ajustes, no realiza acciones por ti, no graba audio ni " +
                        "comparte ese texto con terceros. Puedes desactivar el servicio cuando quieras desde " +
                        "Ajustes del sistema."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    repository.accessibilityDisclosureAccepted = true
                    disclosureAccepted = true
                }) { Text("Entendido y acepto") }
            },
        )
    }

    if (disclosureAccepted && !countryConfigured) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("¿En qué país trabajas?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Elegí tu país y moneda para aplicar los porcentajes iniciales de comisión y descuentos " +
                            "de cada plataforma. Podés editar todos los valores después en Ajustes.",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    )
                    CountrySelector(
                        settings = com.cryozerg.viajerentable.data.PlatformSettings(
                            countryName = selectedCountry?.name.orEmpty(),
                            currency = selectedCountry?.currency.orEmpty(),
                        ),
                        onSelect = { selectedCountry = it },
                    )
                    if (selectedCountry?.code == "CUSTOM") {
                        OutlinedTextField(value = customCountry, onValueChange = { customCountry = it }, label = { Text("Nombre de tu país") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = customCurrency, onValueChange = { customCurrency = it }, label = { Text("Símbolo de moneda") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val preset = selectedCountry ?: com.cryozerg.viajerentable.data.PlatformSettings.COUNTRIES.first()
                        repository.platformSettings = repository.platformSettings.withCountry(preset).copy(
                            countryName = if (preset.code == "CUSTOM") customCountry.ifBlank { preset.name } else preset.name,
                            currency = if (preset.code == "CUSTOM") customCurrency.ifBlank { preset.currency } else preset.currency,
                        )
                        repository.recomputeLatestOffer()
                        countryConfigured = true
                        revision += 1
                    },
                    enabled = selectedCountry != null && (selectedCountry?.code != "CUSTOM" || customCountry.isNotBlank()),
                ) { Text("Continuar") }
            },
        )
    }

    val tabs = listOf(
        Tab("Inicio", Icons.Filled.Home),
        Tab("Jornada", Icons.Filled.CalendarToday),
        Tab("Vehículo", Icons.Filled.DirectionsCar),
        Tab("Historial", Icons.Filled.History),
        Tab("Ajustes", Icons.Filled.Settings),
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (tab) {
                0 -> HomeScreen(repository = repository, revision = revision, showBanner = showBanner, onOpenSettings = { tab = 4 }, onOpenHistory = { tab = 3 })
                1 -> JornadaScreen(repository = repository, revision = revision, showBanner = showBanner, onOpenHistory = { tab = 3 }, onOpenSettings = { tab = 4 })
                2 -> VehicleScreen(repository = repository, revision = revision, showBanner = showBanner)
                3 -> HistoryScreen(repository = repository, revision = revision, showBanner = showBanner)
                4 -> SettingsScreen(
                    repository = repository,
                    revision = revision,
                    showBanner = showBanner,
                    privacyOptionsRequired = privacyOptionsRequired,
                    onPrivacyOptions = {
                        if (activity != null) {
                            consentManager.showPrivacyOptions(activity) {
                                privacyOptionsRequired = consentManager.privacyOptionsRequired
                                canRequestAds = consentManager.canRequestAds
                            }
                        }
                    },
                )
            }
        }
    }
}

private data class Tab(val label: String, val icon: ImageVector)
