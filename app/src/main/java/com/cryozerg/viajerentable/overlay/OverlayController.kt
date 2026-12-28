package com.cryozerg.viajerentable.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.cryozerg.viajerentable.data.Verdict
import com.cryozerg.viajerentable.domain.Analysis
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Globo flotante "Glass Verdict" (v1.3.0): veredicto sobre el dinero REAL que queda
 * después de comisión + descuentos/promos de la plataforma elegida, más Total de hoy.
 */
class OverlayController private constructor(private val context: Context) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val density = context.resources.displayMetrics.density
    private var bubble: View? = null
    private var currentX = 16
    private var currentY = 120
    private val handler = Handler(Looper.getMainLooper())
    private val autoHideRunnable = Runnable { hide() }
    private var lastShownSignature: String = ""

    fun canDraw(): Boolean = Settings.canDrawOverlays(context)

    fun show(
        analysis: Analysis,
        onOpen: () -> Unit,
        onClose: () -> Unit,
        currency: String = "$",
        todayNet: Double = 0.0,
        todayTrips: Int = 0,
    ) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            handler.post { show(analysis, onOpen, onClose, currency, todayNet, todayTrips) }
            return
        }
        if (!canDraw()) return
        val signature = "${analysis.fare}|${analysis.distanceKm}|${analysis.minutes}|${analysis.verdict}|${analysis.net}|$todayNet|$todayTrips"
        if (bubble != null && signature == lastShownSignature) {
            handler.removeCallbacks(autoHideRunnable)
            handler.postDelayed(autoHideRunnable, AUTO_HIDE_MS)
            return
        }
        lastShownSignature = signature
        hide()

        val accent = verdictAccent(analysis.verdict)
        val accentText = verdictTextColor(analysis.verdict)
        val (card, grip, close) = buildCard(accent, accentText, analysis, currency, todayNet, todayTrips)
        val params = WindowManager.LayoutParams(
            (344f * density).roundToInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = currentX
            y = currentY
        }

        attachDrag(card, params, card, close, onOpen)
        close.setOnClickListener {
            hide()
            onClose()
        }

        bubble = card
        runCatching {
            windowManager.addView(card, params)
            handler.postDelayed(autoHideRunnable, AUTO_HIDE_MS)
        }.onFailure {
            bubble = null
            Toast.makeText(context, "No se pudo mostrar el globo. Revisa el permiso de superposición.", Toast.LENGTH_LONG).show()
        }
    }

    private fun buildCard(
        accent: Int,
        accentText: Int,
        analysis: Analysis,
        currency: String,
        todayNet: Double,
        todayTrips: Int,
    ): Triple<LinearLayout, View, View> {
        val border = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 26f * density
            setColor(Color.argb(238, 13, 23, 20))
            setStroke((1.8f * density).roundToInt(), Color.argb(225, Color.red(accent), Color.green(accent), Color.blue(accent)))
        }

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = border
            elevation = 14f * density
            outlineProvider = ViewOutlineProvider.BACKGROUND
            setPadding(dp(16), dp(13), dp(14), dp(12))
        }

        // Fila 1: agarre + veredicto + $/km REAL + cerrar
        val top = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val grip = TextView(context).apply {
            text = "⠿"
            textSize = 16f
            setTextColor(Color.rgb(110, 138, 124))
            setPadding(dp(2), 0, dp(8), 0)
        }
        top.addView(grip)

        val badge = TextView(context).apply {
            text = verdictIcon(analysis.verdict)
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(accentText)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(accent)
            }
            val size = dp(28)
            layoutParams = LinearLayout.LayoutParams(size, size).apply { rightMargin = dp(8) }
        }
        top.addView(badge)

        val verdictLabel = TextView(context).apply {
            text = analysis.verdict.label
            textSize = 14f
            setTextColor(accentText)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, dp(6), 0)
        }
        top.addView(verdictLabel)
        top.addView(View(context).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })

        val perKmText = TextView(context).apply {
            text = buildPerKmLabel(analysis)
            textSize = 24f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, dp(6), 0)
        }
        top.addView(perKmText)

        val close = TextView(context).apply {
            text = "✕"
            textSize = 17f
            setTextColor(Color.rgb(159, 181, 169))
            setPadding(dp(4), dp(2), dp(2), dp(2))
        }
        top.addView(close)
        card.addView(top)

        // Fila 2: cuánto se queda la plataforma
        val platformLine = TextView(context).apply {
            text = buildPlatformLine(analysis, currency)
            textSize = 12f
            setPadding(dp(22), dp(5), 0, dp(2))
        }
        card.addView(platformLine)

        // Fila 3: $/h real · min · km · recibes
        val metrics = TextView(context).apply {
            text = buildMetricsLine(analysis, currency)
            textSize = 12f
            setPadding(dp(22), dp(3), 0, dp(8))
        }
        card.addView(metrics)

        // Fila 4: barra vs meta sobre $/km REAL
        if (analysis.targetPerKm > 0.0) {
            val ratio = analysis.effectivePerKm / analysis.targetPerKm
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(ProgressBarView(context).apply {
                fraction = ratio.coerceIn(0.0, 1.0).toFloat()
                barColor = accent
                layoutParams = LinearLayout.LayoutParams(0, dp(6), 1f)
            })
            row.addView(TextView(context).apply {
                text = String.format(Locale.getDefault(), "%.0f%% meta", ratio * 100.0)
                textSize = 10.5f
                setTextColor(accentText)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(8), 0, 0, 0)
            })
            card.addView(row)
        }

        // Pie: ganancia real de hoy
        if (todayTrips > 0 || todayNet != 0.0) {
            val footer = TextView(context).apply {
                text = buildTodayLine(currency, todayNet, todayTrips)
                textSize = 11f
                setPadding(dp(22), dp(8), 0, 0)
            }
            card.addView(footer)
        }

        return Triple(card, grip, close)
    }

    private fun attachDrag(
        handle: View,
        params: WindowManager.LayoutParams,
        card: View,
        close: View,
        onOpen: () -> Unit,
    ) {
        var startX = 0f
        var startY = 0f
        var startParamX = 0
        var startParamY = 0
        var moved = false
        handle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    // Dejar que el botón cerrar reciba su click.
                    val loc = IntArray(2)
                    close.getLocationOnScreen(loc)
                    val x = event.rawX.toInt()
                    val y = event.rawY.toInt()
                    val onClose = x >= loc[0] - dp(8) && x <= loc[0] + close.width + dp(8) &&
                        y >= loc[1] - dp(8) && y <= loc[1] + close.height + dp(8)
                    if (onClose) return@setOnTouchListener false

                    startX = event.rawX
                    startY = event.rawY
                    startParamX = params.x
                    startParamY = params.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - startX).toInt()
                    val dy = (event.rawY - startY).toInt()
                    if (abs(dx) > 6 || abs(dy) > 6) moved = true
                    if (moved) {
                        params.x = startParamX + dx
                        params.y = startParamY + dy
                        runCatching { windowManager.updateViewLayout(card, params) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    currentX = params.x
                    currentY = params.y
                    if (!moved) {
                        hide()
                        onOpen()
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun buildPerKmLabel(analysis: Analysis): SpannableString {
        val perKm = formatInt(analysis.effectivePerKm)
        val full = "$perKm /km"
        return SpannableString(full).apply {
            val start = perKm.length + 1
            setSpan(ForegroundColorSpan(Color.rgb(159, 181, 169)), start, full.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private fun buildPlatformLine(analysis: Analysis, currency: String): SpannableString {
        val platform = analysis.platformName.ifBlank { "Plataforma" }
        val withheld = analysis.platformCommission + analysis.platformDiscount
        val pct = if (analysis.grossFare > 0.0) {
            String.format(Locale.getDefault(), "%.0f", analysis.platformCommission / analysis.grossFare * 100.0)
        } else "0"
        val full = if (withheld > 0.0) {
            "$platform · app se queda ${money(withheld, currency)} ($pct%) · promos ${money(analysis.platformDiscount, currency)}"
        } else {
            "$platform · sin comisión cargada (${money(0.0, currency)})"
        }
        val flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        return SpannableString(full).apply {
            val start = full.indexOf("app se queda")
            if (start >= 0) {
                setSpan(ForegroundColorSpan(Color.rgb(255, 145, 140)), start, start + "app se queda".length, flags)
                setSpan(StyleSpan(Typeface.BOLD), start, start + "app se queda".length, flags)
            }
        }
    }

    private fun buildMetricsLine(analysis: Analysis, currency: String): SpannableString {
        val perHour = formatInt(analysis.effectivePerHour)
        val minutes = formatInt(analysis.minutes)
        val distance = String.format(Locale.getDefault(), "%.1f", analysis.distanceKm)
        val payout = formatInt(analysis.payout)
        val full = "\$/h real $perHour  ·  ${minutes} min  ·  ${distance} km  ·  recibes $currency$payout"

        val flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        return SpannableString(full).apply {
            val hourStart = "\$/h real ".length
            setSpan(ForegroundColorSpan(Color.rgb(143, 184, 255)), hourStart, hourStart + perHour.length, flags)
            val minStart = full.indexOf("${minutes} min")
            setSpan(ForegroundColorSpan(Color.rgb(200, 215, 205)), minStart, minStart + "${minutes} min".length, flags)
            val distStart = full.indexOf("${distance} km")
            setSpan(ForegroundColorSpan(Color.rgb(255, 224, 150)), distStart, distStart + "${distance} km".length, flags)
            val payoutStart = full.indexOf("recibes ")
            setSpan(ForegroundColorSpan(Color.rgb(110, 231, 168)), payoutStart, full.length, flags)
            setSpan(StyleSpan(Typeface.BOLD), payoutStart, full.length, flags)
        }
    }

    private fun buildTodayLine(currency: String, todayNet: Double, todayTrips: Int): SpannableString {
        val full = "Hoy: ${money(todayNet, currency)} neto · $todayTrips viajes"
        return SpannableString(full).apply {
            val start = full.indexOf("${money(todayNet, currency)}")
            setSpan(ForegroundColorSpan(Color.rgb(110, 231, 168)), start, start + money(todayNet, currency).length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), start, start + money(todayNet, currency).length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private fun verdictAccent(verdict: Verdict): Int = when (verdict) {
        Verdict.GOOD -> Color.rgb(29, 185, 84)
        Verdict.FAIR -> Color.rgb(245, 166, 35)
        Verdict.BAD -> Color.rgb(229, 57, 53)
        Verdict.UNKNOWN -> Color.rgb(144, 164, 174)
    }

    private fun verdictTextColor(verdict: Verdict): Int = when (verdict) {
        Verdict.GOOD -> Color.rgb(110, 231, 168)
        Verdict.FAIR -> Color.rgb(255, 206, 110)
        Verdict.BAD -> Color.rgb(255, 150, 145)
        Verdict.UNKNOWN -> Color.rgb(190, 205, 212)
    }

    private fun verdictIcon(verdict: Verdict): String = when (verdict) {
        Verdict.GOOD -> "✓"
        Verdict.FAIR -> "!"
        Verdict.BAD -> "✕"
        Verdict.UNKNOWN -> "?"
    }

    private fun formatInt(value: Double): String = String.format(Locale.getDefault(), "%.0f", value)
    private fun money(value: Double, currency: String): String = String.format(Locale.getDefault(), "%s %.0f", currency, value)
    private fun dp(value: Int): Int = (value * density).roundToInt()

    private inner class ProgressBarView(context: Context) : View(context) {
        var fraction: Float = 0f
            set(value) { field = value; invalidate() }
        var barColor: Int = Color.rgb(29, 185, 84)
            set(value) { field = value; invalidate() }

        private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(35, 54, 45) }
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            val h = height.toFloat()
            val r = h / 2f
            canvas.drawRoundRect(0f, 0f, width.toFloat(), h, r, r, trackPaint)
            val fillWidth = (width * fraction).coerceAtLeast(h)
            fillPaint.color = barColor
            canvas.drawRoundRect(0f, 0f, fillWidth, h, r, r, fillPaint)
        }
    }

    fun hide() {
        handler.removeCallbacks(autoHideRunnable)
        bubble?.let { runCatching { windowManager.removeView(it) } }
        bubble = null
        lastShownSignature = ""
    }

    companion object {
        private const val AUTO_HIDE_MS = 20_000L

        @Volatile
        @Suppress("StaticFieldLeak")
        private var instance: OverlayController? = null

        fun get(context: Context): OverlayController = instance ?: synchronized(this) {
            instance ?: OverlayController(context.applicationContext).also { instance = it }
        }
    }
}
