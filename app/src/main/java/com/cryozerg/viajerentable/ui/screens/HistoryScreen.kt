package com.cryozerg.viajerentable.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cryozerg.viajerentable.ads.AdBanner
import com.cryozerg.viajerentable.repository.AppRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(repository: AppRepository, revision: Int, showBanner: Boolean) {
    var records by remember { mutableStateOf(repository.offerHistory) }
    var currency by remember { mutableStateOf(repository.platformSettings.currency) }
    var confirmClear by remember { mutableStateOf(false) }

    LaunchedEffect(revision) {
        suspend fun refresh() {
            records = repository.offerHistory
            currency = repository.platformSettings.currency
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
            Text("Historial y ganancias", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

            SectionCard("Resumen") {
                Text(
                    "Ganancias registradas: " + money(repository.totalEarnings, currency),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text("Viajes aceptados: ${repository.acceptedCount} de ${records.size}")
                Text(
                    "Los viajes aceptados/finalizados se registran automáticamente cuando la accesibilidad los detecta. " +
                        "Puedes corregir uno manualmente si hace falta.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            OutlinedButton(
                onClick = { confirmClear = true },
                enabled = records.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Borrar historial") }

            if (records.isEmpty()) {
                SectionCard("Sin ofertas aún") {
                    Text(
                        "Cuando se detecte una oferta aparecerá aquí con su veredicto y su ganancia neta estimada.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                records.forEach { record ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(formatDate(record.timestamp), style = MaterialTheme.typography.bodySmall)
                                VerdictChip(record.verdict)
                            }
                            Text(
                                "Tarifa bruta ${money(record.fare, currency)} · ${formatNumber(record.distanceKm)} km · " +
                                    "${formatNumber(record.minutes)} min",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            if (record.platform.isNotBlank() || record.platformWithheld > 0.0) {
                                Text(
                                    "${record.platform.ifBlank { "Plataforma" }} · app se quedó ${money(record.platformWithheld, currency)}" +
                                        " · recibes ${money(record.payout, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = androidx.compose.ui.graphics.Color(0xFFFF918C),
                                )
                            }
                            Text(
                                "Neto ${money(record.net, currency)} · combustible ${money(record.fuelCost, currency)} · " +
                                    "fuente ${record.source.ifBlank { "-" }}" +
                                    if (record.paymentMethod.isNotBlank()) " · ${record.paymentMethod}" else "",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (record.rawText.isNotBlank()) {
                                Text(
                                    record.rawText.take(160),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Button(
                                onClick = { repository.setOfferAccepted(record.id, !record.accepted) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(if (record.accepted) "Aceptada automáticamente ✓ (tocar para corregir)" else "No aceptada (tocar para marcar)")
                            }
                        }
                    }
                }
            }
            if (showBanner) AdBanner()
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Borrar historial") },
            text = { Text("Se eliminarán todas las ofertas guardadas en este dispositivo. Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    repository.clearOfferHistory()
                    confirmClear = false
                }) { Text("Borrar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancelar") }
            },
        )
    }
}



private fun formatDate(timestamp: Long): String =
    SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
