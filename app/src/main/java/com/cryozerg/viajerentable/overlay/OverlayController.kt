package com.cryozerg.viajerentable.overlay

import android.content.Context
import android.graphics.Color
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
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.cryozerg.viajerentable.data.Verdict
import com.cryozerg.viajerentable.domain.Analysis
import java.util.Locale

class OverlayController private constructor(private val context: Context) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var bubble: View? = null
    private var currentX = 24
    private var currentY = 180
    private val handler = Handler(Looper.getMainLooper())
    private val autoHideRunnable = Runnable { hide() }

    fun canDraw(): Boolean = Settings.canDrawOverlays(context)

    fun show(analysis: Analysis, onOpen: () -> Unit, onClose: () -> Unit) {
        if (!canDraw()) return
        hide()

        val c = analysis.verdict.color
        val color = Color.argb(
            (c.alpha * 255).toInt(),
            (c.red * 255).toInt(),
            (c.green * 255).toInt(),
            (c.blue * 255).toInt(),
        )
        val background = GradientDrawable().apply {
            setColor(color)
            cornerRadius = 36f
        }

        val handle = TextView(context).apply {
            text = "⠿"
            textSize = 28f
            setTextColor(Color.WHITE)
            setPadding(18, 0, 14, 0)
        }

        val label = TextView(context).apply {
            text = buildLabel(analysis)
            setTextColor(Color.WHITE)
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            maxWidth = 760
            setPadding(4, 4, 8, 4)
            setLineSpacing(4f, 1f)
            setOnClickListener { onOpen() }
        }

        val close = TextView(context).apply {
            text = "✕"
            textSize = 26f
            setTextColor(Color.WHITE)
            setPadding(22, 0, 14, 0)
            setOnClickListener { onClose() }
        }

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(14, 24, 14, 24)
            setBackground(background)
            addView(handle)
            addView(label)
            addView(close)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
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

        var startX = 0f
        var startY = 0f
        var startParamX = 0
        var startParamY = 0
        handle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    startY = event.rawY
                    startParamX = params.x
                    startParamY = params.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startParamX + (event.rawX - startX).toInt()
                    params.y = startParamY + (event.rawY - startY).toInt()
                    runCatching { windowManager.updateViewLayout(content, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    currentX = params.x
                    currentY = params.y
                    true
                }
                else -> false
            }
        }

        bubble = content
        runCatching {
            windowManager.addView(content, params)
            handler.postDelayed(autoHideRunnable, AUTO_HIDE_MS)
        }.onFailure {
            bubble = null
            Toast.makeText(context, "No se pudo mostrar el globo. Revisa el permiso de superposición.", Toast.LENGTH_LONG).show()
        }
    }

    fun hide() {
        handler.removeCallbacks(autoHideRunnable)
        bubble?.let { runCatching { windowManager.removeView(it) } }
        bubble = null
    }

    private fun buildLabel(analysis: Analysis): SpannableString {
        val perKm = String.format(Locale.getDefault(), "%.0f", analysis.reportedPerKm)
        val perHour = String.format(Locale.getDefault(), "%.0f", analysis.reportedPerHour)
        val minutes = String.format(Locale.getDefault(), "%.0f", analysis.minutes)
        val distance = String.format(Locale.getDefault(), "%.1f", analysis.distanceKm)
        val fare = String.format(Locale.getDefault(), "%.0f", analysis.fare)

        val metricsLine = "\$/km $perKm     \$/h $perHour"
        val detailsLine = "${minutes}min · ${distance}km · \$$fare"
        val full = "$metricsLine\n$detailsLine"
        val spanned = SpannableString(full)
        val flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE

        val metricsStart = full.indexOf(metricsLine)
        val kmStart = metricsStart + "\$/km ".length
        val hourStart = metricsStart + "\$/km $perKm     \$/h ".length
        spanned.setSpan(ForegroundColorSpan(metricColor(analysis.reportedPerKm, analysis.targetPerKm)), kmStart, kmStart + perKm.length, flags)
        spanned.setSpan(ForegroundColorSpan(metricColor(analysis.reportedPerHour, analysis.targetPerHour)), hourStart, hourStart + perHour.length, flags)
        spanned.setSpan(StyleSpan(Typeface.BOLD), kmStart, kmStart + perKm.length, flags)
        spanned.setSpan(StyleSpan(Typeface.BOLD), hourStart, hourStart + perHour.length, flags)

        val detailsStart = full.indexOf(detailsLine)
        val distanceStart = detailsStart + "${minutes}min · ".length
        val fareStart = distanceStart + "${distance}km · ".length
        spanned.setSpan(ForegroundColorSpan(Color.rgb(170, 220, 255)), detailsStart, distanceStart - 3, flags)
        spanned.setSpan(ForegroundColorSpan(Color.rgb(255, 225, 150)), distanceStart, fareStart - 3, flags)
        spanned.setSpan(ForegroundColorSpan(Color.WHITE), fareStart, full.length, flags)
        return spanned
    }

    private fun metricColor(value: Double, target: Double): Int = when {
        target <= 0.0 -> Color.WHITE
        value >= target -> Color.rgb(140, 255, 180)
        value >= target * 0.65 -> Color.rgb(255, 220, 120)
        else -> Color.rgb(255, 140, 140)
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
