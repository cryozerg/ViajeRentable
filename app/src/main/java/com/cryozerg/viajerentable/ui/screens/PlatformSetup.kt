package com.cryozerg.viajerentable.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cryozerg.viajerentable.data.CountryPreset
import com.cryozerg.viajerentable.data.PlatformRate
import com.cryozerg.viajerentable.data.PlatformSettings
import com.cryozerg.viajerentable.data.RidePlatform

@Composable
fun PlatformSelector(
    settings: PlatformSettings,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val activeRate = settings.activeRate()
    val activeLabel = settings.activeLabel()
    val commission = activeRate?.commissionPct ?: 0.0
    val discount = activeRate?.discountPct ?: 0.0

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Plataforma de viaje", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("$activeLabel  ▾")
            }
            Button(
                onClick = { expanded = true },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
            ) {
                Text("${settings.countryName} · ${settings.currency}")
            }
        }
        Text(
            "Comisión ${formatNumber(commission)}% · descuentos/promos ${formatNumber(discount)}% (editable en Ajustes)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            settings.rates.forEach { rate ->
                val label = RidePlatform.byId(rate.platformId).label
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(label, fontWeight = FontWeight.Bold)
                            Text("Comisión ${formatNumber(rate.commissionPct)}% · descuentos ${formatNumber(rate.discountPct)}%", style = MaterialTheme.typography.bodySmall)
                        }
                    },
                    onClick = {
                        onSelect(rate.platformId)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
fun CountrySelector(
    settings: PlatformSettings,
    onSelect: (CountryPreset) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("País de trabajo y moneda", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Text("${settings.countryName.ifBlank { "Seleccionar país" }} · ${settings.currency}  ▾")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            PlatformSettings.COUNTRIES.forEach { preset ->
                DropdownMenuItem(
                    text = { Text("${preset.name} · ${preset.currency}") },
                    onClick = { onSelect(preset); expanded = false },
                )
            }
        }
    }
}

@Composable
fun PlatformRatesEditor(
    settings: PlatformSettings,
    onUpdate: (PlatformRate) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Valores iniciales orientativos: ajústalos con el porcentaje real que muestra tu app de conductor.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        settings.rates.forEach { rate ->
            val label = RidePlatform.byId(rate.platformId).label
            var commissionText by remember(rate.platformId, settings.countryCode) { mutableStateOf(formatNumber(rate.commissionPct)) }
            var discountText by remember(rate.platformId, settings.countryCode) { mutableStateOf(formatNumber(rate.discountPct)) }
            Text("$label · % sobre tarifa bruta", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = commissionText,
                    onValueChange = { value ->
                        commissionText = value
                        onUpdate(rate.copy(commissionPct = value.toDoubleOrZero().coerceIn(0.0, 100.0)))
                    },
                    label = { Text("Comisión %") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = discountText,
                    onValueChange = { value ->
                        discountText = value
                        onUpdate(rate.copy(discountPct = value.toDoubleOrZero().coerceIn(0.0, 100.0)))
                    },
                    label = { Text("Descuentos %") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
