package com.cryozerg.viajerentable.data

import androidx.compose.ui.graphics.Color

enum class Verdict(val label: String, val color: Color) {
    GOOD("CONVIENE", Color(0xFF1DB954)),
    FAIR("JUSTO", Color(0xFFF5A623)),
    BAD("NO CONVIENE", Color(0xFFE53935)),
    UNKNOWN("FALTAN DATOS", Color(0xFF607D8B)),
}
