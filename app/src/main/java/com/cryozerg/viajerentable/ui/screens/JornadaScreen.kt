package com.cryozerg.viajerentable.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cryozerg.viajerentable.ads.AdBanner
import com.cryozerg.viajerentable.data.OfferRecord
import com.cryozerg.viajerentable.data.PlatformSettings
import com.cryozerg.viajerentable.domain.FareAnalyzer
import com.cryozerg.viajerentable.repository.AppRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun JornadaScreen(
    repository: AppRepository,
    revision: Int,
    showBanner: Boolean,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    var platformSettings by remember { mutableStateOf(repository.platformSettings) }
    var summary by remember { mutableStateOf(repository.todaySummary()) }
    var trips by remember { mutableStateOf(repository.todayAccepted()) }
    var showAcceptDialog by remember { mutableStateOf(false) }
    val currency = platformSettings.currency
    val todayLabel = SimpleDateFormat("EEEE d 'de' MMMM", Locale.getDefault()).format(Date())

    LaunchedEffect(revision) {
        suspend fun refresh() {
            platformSettings = repository.platformSettings
            summary = repository.todaySummary()
            trips = repository.todayAccepted()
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
                Text("Jornada de hoy", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(todayLabel.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            PlatformSelector(
                settings = platformSettings,
                onSelect = { platformId ->
                    repository.platformSettings = platformSettings.copy(selectedPlatformId = platformId)
                    platformSettings = repository.platformSettings
                    repository.recomputeLatestOffer()
                },
            )

            // Resumen principal del día
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF0D1714), Color(0xFF123A29))))
                    .border(1.5.dp, Color(0xFF1DB954).copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Ganancia neta real de hoy", color = Color(0xFF6EE7A8), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                Text(money(summary.netEarnings, currency), color = Color.White, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                Text(
                    "${summary.tripCount} viajes · ${formatNumber(summary.distanceKm)} km · ${formatInt(summary.minutes)} min",
                    color = Color(0xFFD6E6DD), style = MaterialTheme.typography.bodyMedium,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${money(summary.realPerKm, currency)} /km real", color = Color(0xFF6EE7A8), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text("${money(summary.realPerHour, currency)} /h real", color = Color(0xFFE0C078), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }

            SectionCard("Registro automático") {
                Text(
                    "La app detecta automáticamente los viajes aceptados/finalizados desde la accesibilidad " +
                        "y calcula efectivo/tarjeta cuando la pantalla lo indica. No necesitas marcar cada viaje.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = { showAcceptDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("+ Agregar viaje manual (corrección)") }
            }

            SectionCard("Desglose de la jornada") {
                DetailRow("Tarifa bruta total", money(summary.grossFare, currency))
                DetailRow("Se quedó la app (comisión)", "-${money(summary.commission, currency)}")
                DetailRow("Descuentos / promos", "-${money(summary.discounts, currency)}")
                DetailRow("Total retenido por la app", "-${money(summary.withheldByApp, currency)}")
                DetailRow("Recibido de la app (payout)", money(summary.payout, currency))
                DetailRow("Efectivo recibido", money(summary.cashReceived, currency))
                DetailRow("Tarjeta recibida", money(summary.cardReceived, currency))
                DetailRow("Sin método detectado", money(summary.unknownReceived, currency))
                DetailRow("Propinas y bonos", "+${money(summary.tips + summary.bonuses, currency)}")
                DetailRow("Combustible / energía", "-${money(summary.fuelCost, currency)}")
            }

            Text("Viajes aceptados hoy (${trips.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (trips.isEmpty()) {
                SectionCard("Sin viajes registrados hoy") {
                    Text(
                        "Cuando aceptes o finalices un viaje, la app lo registrará automáticamente aquí con su comisión, forma de pago (si se detecta) y ganancia real.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                trips.forEach { trip ->
                    TripRecordCard(trip = trip, currency = currency)
                }
            }

            OutlinedButton(onClick = onOpenHistory, modifier = Modifier.fillMaxWidth()) { Text("Ver historial completo") }
            OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) { Text("Configurar país y plataformas") }
            if (showBanner) AdBanner()
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showAcceptDialog) {
        AcceptTripDialog(
            repository = repository,
            platformSettings = platformSettings,
            onDismiss = { showAcceptDialog = false },
            onSaved = { showAcceptDialog = false },
        )
    }
}

@Composable
private fun TripRecordCard(trip: OfferRecord, currency: String) {
    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(trip.acceptedAt.takeIf { it > 0 } ?: trip.timestamp))
    val method = when (trip.paymentMethod) {
        OfferRecord.PaymentMethod.CASH -> "EFECTIVO"
        OfferRecord.PaymentMethod.CARD -> "TARJETA"
        else -> "SIN ESPECIFICAR"
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("$time · ${trip.platform.ifBlank { "Viaje" }}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                VerdictChip(trip.verdict)
            }
            Text(
                "Bruta ${money(trip.fare, currency)}  −  app ${money(trip.platformWithheld, currency)}  →  recibes ${money(trip.payout, currency)}",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                "$method${if (trip.tip > 0) " · propina ${money(trip.tip, currency)}" else ""}${if (trip.bonus > 0) " · bono ${money(trip.bonus, currency)}" else ""}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Combustible -${money(trip.fuelCost, currency)}", style = MaterialTheme.typography.bodySmall)
                Text("Neto ${money(trip.net, currency)}", fontWeight = FontWeight.Bold, color = Color(0xFF1DB954), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun AcceptTripDialog(
    repository: AppRepository,
    platformSettings: PlatformSettings,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val currency = platformSettings.currency
    val latest = repository.latestOffer
    var useLatest by remember { mutableStateOf(latest != null && repository.latestOfferRecordId != 0L) }
    var method by remember { mutableStateOf(OfferRecord.PaymentMethod.CASH) }
    var tipText by remember { mutableStateOf("0") }
    var bonusText by remember { mutableStateOf("0") }
    var fareText by remember { mutableStateOf("") }
    var kmText by remember { mutableStateOf("") }
    var minText by remember { mutableStateOf("") }
    val tip = tipText.toDoubleOrZero()
    val bonus = bonusText.toDoubleOrZero()

    val manualAnalysis = FareAnalyzer.analyze(
        distanceKm = kmText.toDoubleOrZero(),
        minutes = minText.toDoubleOrZero(),
        fare = fareText.toDoubleOrZero(),
        vehicle = repository.vehicle,
        settings = repository.settings,
        platform = platformSettings.activeRate(),
        platformName = platformSettings.activeLabel(),
    )
    val preview = if (useLatest && latest != null) latest else manualAnalysis

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar viaje aceptado") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (latest != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = useLatest, onClick = { useLatest = true }, label = { Text("Última oferta") })
                        FilterChip(selected = !useLatest, onClick = { useLatest = false }, label = { Text("Manual") })
                    }
                }
                if (!useLatest) {
                    OutlinedTextField(value = fareText, onValueChange = { fareText = it }, label = { Text("Tarifa bruta") }, suffix = { Text(currency) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = kmText, onValueChange = { kmText = it }, label = { Text("Distancia") }, suffix = { Text("km") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = minText, onValueChange = { minText = it }, label = { Text("Tiempo") }, suffix = { Text("min") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }

                Text(
                    "${platformSettings.activeLabel()} · bruta ${money(preview.grossFare, currency)} · app -${money(preview.platformCommission + preview.platformDiscount, currency)} · recibes ${money(preview.payout, currency)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text("Forma de cobro", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = method == OfferRecord.PaymentMethod.CASH,
                        onClick = { method = OfferRecord.PaymentMethod.CASH },
                        label = { Text("Efectivo") },
                    )
                    FilterChip(
                        selected = method == OfferRecord.PaymentMethod.CARD,
                        onClick = { method = OfferRecord.PaymentMethod.CARD },
                        label = { Text("Tarjeta") },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = tipText, onValueChange = { tipText = it }, label = { Text("Propina") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = bonusText, onValueChange = { bonusText = it }, label = { Text("Bono") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Text(
                    "Neto estimado: ${money(preview.payout + tip + bonus - preview.fuelCost, currency)}",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1DB954),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (useLatest && latest != null && repository.latestOfferRecordId != 0L) {
                        repository.acceptTrip(repository.latestOfferRecordId, method, tip, bonus)
                    } else if (preview.grossFare > 0.0) {
                        repository.addAcceptedTrip(
                            OfferRecord(
                                source = "manual",
                                distanceKm = preview.distanceKm,
                                minutes = preview.minutes,
                                fare = preview.fare,
                                fuelCost = preview.fuelCost,
                                net = preview.payout + tip + bonus - preview.fuelCost,
                                netPerKm = preview.netPerKm,
                                netPerHour = preview.netPerHour,
                                verdict = preview.verdict,
                                platform = platformSettings.activeLabel(),
                                commission = preview.platformCommission,
                                discount = preview.platformDiscount,
                                payout = preview.payout,
                                paymentMethod = method,
                                tip = tip,
                                bonus = bonus,
                                rawText = "Registro manual",
                            )
                        )
                    }
                    onSaved()
                },
                enabled = preview.grossFare > 0.0,
            ) { Text("Guardar viaje") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
