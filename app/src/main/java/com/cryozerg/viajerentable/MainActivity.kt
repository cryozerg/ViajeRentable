package com.cryozerg.viajerentable

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import com.google.android.gms.ads.MobileAds
import com.cryozerg.viajerentable.ads.ConsentManager
import com.cryozerg.viajerentable.repository.AppRepository
import com.cryozerg.viajerentable.ui.screens.HistoryScreen
import com.cryozerg.viajerentable.ui.screens.HomeScreen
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

    val tabs = listOf(
        Tab("Inicio", Icons.Filled.Home),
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
                0 -> HomeScreen(repository = repository, revision = revision, showBanner = showBanner, onOpenSettings = { tab = 3 }, onOpenHistory = { tab = 2 })
                1 -> VehicleScreen(repository = repository, revision = revision, showBanner = showBanner)
                2 -> HistoryScreen(repository = repository, revision = revision, showBanner = showBanner)
                3 -> SettingsScreen(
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
