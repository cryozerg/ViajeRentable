package com.cryozerg.viajerentable.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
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
import kotlin.math.roundToInt

/**
 * Globo flotante "Glass Verdict" (v1.2.0): tarjeta translúcida con borde luminoso
 * según el veredicto, $/km destacado, métricas de viaje y barra vs meta.
 */
class OverlayController private constructor(private val context: Context) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val density = context.resources.displayMetrics.density
    private var bubble: View? = null
    private var currentX = 16
    private var currentY = 140
    private val handler = Handler(Looper.getMainLooper())
    private val autoHideRunnable = Runnable { hide() }

    fun canDraw(): Boolean = Settings.canDrawOverlays(context)

    @SuppressLint("InflateParams")
    fun show(analysis: Analysis, onOpen: () -> Unit, onClose: () -> Unit) {
        if (!canDraw()) return
        hide()

        val accent = verdictAccent(analysis.verdict)
        val accentText = verdictTextColor(analysis.verdict)
        val (card, grip, close) = buildCard(accent, accentText, analysis)
        val width = (344f * density).roundToInt()

        val params = WindowManager.LayoutParams(
            width,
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

        attachDrag(grip, params, card)

        close.setOnClickListener {
            hide()
            onClose()
        }
        card.setOnClickListener {
            hide()
            onOpen()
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

    private fun buildCard(accent: Int, accentText: Int, analysis: Analysis): Triple<LinearLayout, View, View> {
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
            setPadding(dp(16), dp(13), dp(14), dp(13))
        }

        // Fila 1: agarre + insignia de veredicto + $/km destacado + cerrar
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
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(0, 0, dp(6), 0)
        }
        top.addView(verdictLabel)

        val spacer = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }
        top.addView(spacer)

        val perKmText = TextView(context).apply {
            text = buildPerKmLabel(analysis)
            textSize = 25f
            setTextColor(Color.WHITE)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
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

        // Fila 2: $/h · minutos · km · tarifa
        val metrics = TextView(context).apply {
            text = buildMetricsLine(analysis)
            textSize = 12.5f
            setPadding(dp(2), dp(7), 0, dp(9))
        }
        card.addView(metrics)

        // Fila 3: barra de progreso vs meta + porcentaje
        if (analysis.targetPerKm > 0.0) {
            val ratio = analysis.reportedPerKm / analysis.targetPerKm
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val progress = ProgressBarView(context).apply {
                fraction = ratio.coerceIn(0.0, 1.0).toFloat()
                barColor = accent
                layoutParams = LinearLayout.LayoutParams(0, dp(6), 1f)
            }
            row.addView(progress)
            val percent = TextView(context).apply {
                text = String.format(Locale.getDefault(), "%.0f%% meta", ratio * 100.0)
                textSize = 10.5f
                setTextColor(accentText)
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setPadding(dp(8), 0, 0, 0)
            }
            row.addView(percent)
            card.addView(row)
        }

        return Triple(card, grip, close)
    }

    private fun attachDrag(handle: View, params: WindowManager.LayoutParams, card: View) {
        var startX = 0f
        var startY = 0f
        var startParamX = 0
        var startParamY = 0
        var moved = false
        handle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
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
                    if (kotlin.math.abs(dx) > 4 || kotlin.math.abs(dy) > 4) moved = true
                    params.x = startParamX + dx
                    params.y = startParamY + dy
                    runCatching { windowManager.updateViewLayout(card, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    currentX = params.x
                    currentY = params.y
                    if (!moved) handle.performClick()
                    true
                }
                else -> false
            }
        }
    }

    private fun buildPerKmLabel(analysis: Analysis): SpannableString {
        val perKm = formatInt(analysis.reportedPerKm)
        val full = "$perKm /km"
        return SpannableString(full).apply {
            val start = perKm.length + 1
            setSpan(ForegroundColorSpan(Color.rgb(159, 181, 169)), start, full.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private fun buildMetricsLine(analysis: Analysis): SpannableString {
        val perHour = formatInt(analysis.reportedPerHour)
        val minutes = formatInt(analysis.minutes)
        val distance = String.format(Locale.getDefault(), "%.1f", analysis.distanceKm)
        val fare = formatInt(analysis.fare)
        val full = "\$/h $perHour  ·  ${minutes} min  ·  ${distance} km  ·  \$$fare"

        val flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        return SpannableString(full).apply {
            val kmColor = metricColor(analysis.reportedPerKm, analysis.targetPerKm)
            val hourColor = metricColor(analysis.reportedPerHour, analysis.targetPerHour)
            val hourStart = "\$/h ".length
            setSpan(ForegroundColorSpan(hourColor), hourStart, hourStart + perHour.length, flags)
            setSpan(StyleSpan(android.graphics.Typeface.BOLD), hourStart, hourStart + perHour.length, flags)

            val minStart = full.indexOf("${minutes} min")
            setSpan(ForegroundColorSpan(Color.rgb(143, 184, 255)), minStart, minStart + "${minutes} min".length, flags)

            val distStart = full.indexOf("${distance} km")
            setSpan(ForegroundColorSpan(Color.rgb(255, 224, 150)), distStart, distStart + "${distance} km".length, flags)

            val fareStart = full.lastIndexOf("\$$fare")
            setSpan(ForegroundColorSpan(Color.WHITE), fareStart, full.length, flags)
            setSpan(StyleSpan(android.graphics.Typeface.BOLD), fareStart, full.length, flags)
        }
    }

    private fun metricColor(value: Double, target: Double): Int = when {
        target <= 0.0 -> Color.WHITE
        value >= target -> Color.rgb(110, 231, 168)
        value >= target * 0.65 -> Color.rgb(245, 166, 35)
        else -> Color.rgb(255, 130, 130)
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
    private fun dp(value: Int): Int = (value * density).roundToInt()

    /** Mini barra de progreso con marca de meta, dibujada sinPasadas de layout extra. */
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
