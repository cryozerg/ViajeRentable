package com.cryozerg.viajerentable.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cryozerg.viajerentable.ads.AdBanner
import com.cryozerg.viajerentable.data.EngineType
import com.cryozerg.viajerentable.data.Vehicle
import com.cryozerg.viajerentable.data.VehicleCatalog
import com.cryozerg.viajerentable.overlay.OverlayController
import com.cryozerg.viajerentable.repository.AppRepository
import kotlinx.coroutines.launch

@Composable
fun VehicleScreen(repository: AppRepository, revision: Int, showBanner: Boolean) {
    val context = LocalContext.current
    val base = repository.vehicle
    val baseSettings = repository.settings
    var brand by remember(revision) { mutableStateOf(base.brand) }
    var model by remember(revision) { mutableStateOf(base.model) }
    var year by remember(revision) { mutableStateOf(base.year) }
    var engine by remember(revision) { mutableStateOf(base.engineType) }
    var octane by remember(revision) { mutableStateOf(base.octane) }
    var kmPerLiter by remember(revision) { mutableStateOf(formatVehicleNumber(base.kmPerLiter)) }
    var kmPerKwh by remember(revision) { mutableStateOf(formatVehicleNumber(base.kmPerKwh)) }
    var costPerKwh by remember(revision) { mutableStateOf(formatVehicleNumber(base.costPerKwh)) }
    var fuelPricePerLiter by remember(revision) { mutableStateOf(formatVehicleNumber(base.fuelPricePerLiter)) }
    var basePerKm by remember(revision) { mutableStateOf(formatVehicleNumber(baseSettings.baseProfitPerKm)) }
    var basePerHour by remember(revision) { mutableStateOf(formatVehicleNumber(baseSettings.baseProfitPerHour)) }
    var overlayEnabled by remember(revision) { mutableStateOf(baseSettings.overlayEnabled) }
    var saved by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionCard("Datos del vehículo") {
                CatalogField("Marca", brand, VehicleCatalog.brands) { brand = it; model = ""; year = ""; saved = false }
                CatalogField("Modelo", model, VehicleCatalog.modelsFor(brand)) { model = it; year = ""; saved = false }
                CatalogField("Año", year, VehicleCatalog.yearsFor(brand, model)) { year = it; saved = false }
                Text("Tipo de motor", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EngineType.entries.forEach { type ->
                        FilterChip(
                            selected = engine == type,
                            onClick = { engine = type; saved = false },
                            label = { Text(type.label) },
                        )
                    }
                }
            }

            SectionCard("Consumo y costos (opcional)") {
                Text(
                    "Podés dejarlos en blanco. Si faltan, se usa un valor de referencia para estimar el costo.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (engine == EngineType.ELECTRIC) {
                    LabeledField("Km por kWh", kmPerKwh, { kmPerKwh = it; saved = false })
                    LabeledField("Costo por kWh", costPerKwh, { costPerKwh = it; saved = false }, "$")
                } else {
                    LabeledField("Octanaje / combustible", octane, { octane = it; saved = false }, keyboardType = KeyboardType.Text)
                    LabeledField("Kilómetros por litro", kmPerLiter, { kmPerLiter = it; saved = false })
                    LabeledField("Precio combustible (CLP/L)", fuelPricePerLiter, { fuelPricePerLiter = it; saved = false }, "$")
                }
            }

            SectionCard("Rentabilidad") {
                LabeledField("Mínimo $/km", basePerKm, { basePerKm = it; saved = false })
                LabeledField("Mínimo $/hora", basePerHour, { basePerHour = it; saved = false })
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Mostrar globo automáticamente")
                    Switch(checked = overlayEnabled, onCheckedChange = { overlayEnabled = it; saved = false })
                }
                Text(
                    "Verde: sobre el mínimo. Amarillo: levemente debajo. Rojo: muy debajo del mínimo.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Button(
                onClick = {
                    scope.launch {
                        repository.saveVehicle(
                            Vehicle(
                                brand = brand.trim(), model = model.trim(), year = year.trim(),
                                engineType = engine, octane = octane.trim(),
                                kmPerLiter = kmPerLiter.toDoubleOrZero(),
                                kmPerKwh = kmPerKwh.toDoubleOrZero(),
                                costPerKwh = costPerKwh.toDoubleOrZero(),
                                fuelPricePerLiter = fuelPricePerLiter.toDoubleOrZero(),
                            )
                        )
                        repository.saveSettings(
                            baseSettings.copy(
                                baseProfitPerKm = basePerKm.toDoubleOrZero(),
                                baseProfitPerHour = basePerHour.toDoubleOrZero(),
                                overlayEnabled = overlayEnabled,
                            )
                        )
                        if (!overlayEnabled) OverlayController.get(context).hide()
                        saved = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Guardar vehículo y rentabilidad") }

            if (saved) Text("Cambios guardados", color = MaterialTheme.colorScheme.primary)
            if (showBanner) AdBanner()
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogField(label: String, value: String, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val filtered = remember(value, options) {
        val q = value.trim()
        if (q.isBlank()) options else options.filter { it.contains(q, ignoreCase = true) }
    }
    ExposedDropdownMenuBox(expanded = expanded && filtered.isNotEmpty(), onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = value,
            onValueChange = { onSelect(it); expanded = true },
            label = { Text(label) },
            trailingIcon = { if (options.isNotEmpty()) ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded && filtered.isNotEmpty(), onDismissRequest = { expanded = false }) {
            filtered.take(12).forEach { option ->
                DropdownMenuItem(text = { Text(option) }, onClick = { onSelect(option); expanded = false })
            }
        }
    }
}

private fun formatVehicleNumber(value: Double): String =
    if (value == 0.0) "" else String.format(java.util.Locale.getDefault(), "%.2f", value)
