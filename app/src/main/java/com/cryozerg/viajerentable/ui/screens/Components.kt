package com.cryozerg.viajerentable.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.cryozerg.viajerentable.data.Verdict
import com.cryozerg.viajerentable.domain.Analysis
import java.util.Locale

private val GlassDarkStart = Color(0xFF0D1714)
private val GlassDarkEnd = Color(0xFF122A22)
private val MintHighlight = Color(0xFF6EE7A8)
private val CoralWithheld = Color(0xFFFF918C)

@Composable
fun SectionCard(
    title: String,
    color: androidx.compose.ui.graphics.Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = color ?: MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content(this)
        }
    }
}

@Composable
fun VerdictChip(verdict: Verdict) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(verdict.color.copy(alpha = 0.16f))
            .border(1.dp, verdict.color.copy(alpha = 0.65f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = verdictIcon(verdict),
            color = verdict.color,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = verdict.label,
            color = verdict.color,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** Tarjeta principal de análisis: mismo lenguaje del globo, con desglose de la plataforma. */
@Composable
fun VerdictHeroCard(analysis: Analysis, modifier: Modifier = Modifier, currency: String = "$") {
    val verdictColor = analysis.verdict.color
    val ratio = if (analysis.targetPerKm > 0.0) analysis.effectivePerKm / analysis.targetPerKm else 0.0
    val withheld = analysis.platformCommission + analysis.platformDiscount

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(GlassDarkStart, GlassDarkEnd)))
            .border(1.5.dp, verdictColor.copy(alpha = 0.75f), RoundedCornerShape(24.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = verdictIcon(analysis.verdict),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(verdictColor),
            )
            Spacer(Modifier.size(10.dp))
            VerdictChip(analysis.verdict)
            Spacer(Modifier.weight(1f))
            Text(
                text = "${formatInt(analysis.effectivePerKm)} /km",
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        val platformName = analysis.platformName.ifBlank { "Plataforma" }
        Text(
            text = if (withheld > 0.0) {
                "$platformName · app se queda ${money(withheld, currency)} · descuentos ${money(analysis.platformDiscount, currency)}"
            } else {
                "$platformName · sin comisión cargada"
            },
            color = CoralWithheld,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
        )

        Text(
            text = "\$/h real ${formatInt(analysis.effectivePerHour)}  ·  ${formatInt(analysis.minutes)} min  ·  " +
                "${String.format(Locale.getDefault(), "%.1f", analysis.distanceKm)} km  ·  recibes ${money(analysis.payout, currency)}",
            color = Color(0xFFD6E6DD),
            style = MaterialTheme.typography.bodyMedium,
        )

        if (analysis.targetPerKm > 0.0) {
            LinearProgressIndicator(
                progress = { ratio.coerceIn(0.0, 1.0).toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = verdictColor,
                trackColor = Color(0xFF23362D),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Meta ${formatInt(analysis.targetPerKm)} \$/km real", color = Color(0xFF9FB5A9), style = MaterialTheme.typography.labelSmall)
                Text("${formatInt(ratio * 100.0)}% meta", color = verdictColor, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF16382B))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Neto tras combustible", color = MintHighlight, style = MaterialTheme.typography.bodySmall)
            Text(money(analysis.net, currency), color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

fun verdictIcon(verdict: Verdict): String = when (verdict) {
    Verdict.GOOD -> "✓"
    Verdict.FAIR -> "!"
    Verdict.BAD -> "✕"
    Verdict.UNKNOWN -> "?"
}

fun money(value: Double, currency: String = "$"): String = String.format(Locale.getDefault(), "%s %.2f", currency, value)
fun formatNumber(value: Double): String = String.format(Locale.getDefault(), "%.2f", value)
fun formatInt(value: Double): String = String.format(Locale.getDefault(), "%.0f", value)

@Composable
fun LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    suffix: String = "",
    keyboardType: KeyboardType = KeyboardType.Decimal,
    hidden: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        suffix = { if (suffix.isNotBlank()) Text(suffix) },
        singleLine = true,
        visualTransformation = if (hidden) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier.fillMaxWidth(),
    )
}

fun String.toDoubleOrZero(): Double = replace(",", ".").toDoubleOrNull() ?: 0.0
