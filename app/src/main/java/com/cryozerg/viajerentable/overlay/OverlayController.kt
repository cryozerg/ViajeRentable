package com.cryozerg.viajerentable.overlay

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
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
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
 * Globo flotante "Glass Verdict" (v1.5.0):
 * - Burbuja collapsada (pequeña, pegable a los bordes, como Uber/DiDi).
 * - Al tocar la burbuja se despliega el panel con el cálculo real.
 * - Si no hay viaje, la burbuja se queda collapsada (plegada).
 */
class OverlayController private constructor(private val context: Context) {
    private val TAG = "OverlayVR"
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val metrics = context.resources.displayMetrics
    private val density = metrics.density
    private val screenWidth = metrics.widthPixels
    private val screenHeight = metrics.heightPixels

    private var currentAnalysis: Analysis? = null
    private var onOpenCallback: (() -> Unit)? = null
    private var onCloseCallback: (() -> Unit)? = null
    private var currency = "$"
    private var todayNet = 0.0
    private var todayTrips = 0

    private var bubble: View? = null          // estado collapsado (burbuja pegable)
    private var panel: View? = null           // estado expandido (panel)
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var isExpanded = false

    // Centro de la burbuja collapsada (para mantener posición al alternar)
    private var currentX = (32f * density).toFloat()
    private var currentY = (120f * density).toFloat()

    private val handler = Handler(Looper.getMainLooper())
    private val autoHideRunnable = Runnable { hide() }
    private var lastShownSignature = ""

    fun canDraw(): Boolean = Settings.canDrawOverlays(context)

    /**
     * Recibe una nueva oferta. Guarda el análisis y muestra/actualiza la burbuja collapsada.
     * Si el panel está expandido, lo reconstruye con los nuevos datos.
     */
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
        Log.d(TAG, "show() fare=${analysis.fare} dist=${analysis.distanceKm} isExpanded=$isExpanded")

        this.onOpenCallback = onOpen
        this.onCloseCallback = onClose
        this.currency = currency
        this.todayNet = todayNet
        this.todayTrips = todayTrips
        this.currentAnalysis = analysis

        val signature = "${analysis.fare}|${analysis.distanceKm}|${analysis.minutes}|${analysis.verdict}|${analysis.net}|$todayNet|$todayTrips"
        if (isExpanded && signature == lastShownSignature) {
            rebuildPanel()
            return
        }
        lastShownSignature = signature

        if (isExpanded) {
            rebuildPanel()
        } else {
            showBubbleSafe()
        }
    }

    /** Alterna entre burbuja collapsada y panel expandido. */
    fun toggle() {
        Log.d(TAG, "toggle() isExpanded=$isExpanded currentAnalysis=${currentAnalysis != null}")
        if (isExpanded) {
            collapse()
        } else if (currentAnalysis != null) {
            expand()
        }
    }

    private fun expand() {
        Log.d(TAG, "expand() currentAnalysis=${currentAnalysis != null}")
        if (currentAnalysis == null) return
        runCatching {
            hideViews()
            val accent = verdictAccent(currentAnalysis!!.verdict)
            val accentText = verdictTextColor(currentAnalysis!!.verdict)
            val (card, close, openApp) = buildPanel(accent, accentText, currentAnalysis!!, currency, todayNet, todayTrips)

            // Panel compacto (ancho reducido)
            val width = (metrics.widthPixels * 0.80f).coerceAtMost(280f * density).roundToInt()
            panelParams = WindowManager.LayoutParams(
                width,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = ((screenWidth - width) / 2f).roundToInt()
                y = (100f * density).roundToInt()
            }

            attachPanelDrag(card, panelParams!!, card, close, openApp)
            close.setOnClickListener { hide() }
            openApp.setOnClickListener {
                onOpenCallback?.invoke()
                hide()
            }
            panel = card
            windowManager.addView(card, panelParams!!)
            isExpanded = true
            handler.postDelayed(autoHideRunnable, AUTO_HIDE_MS)
            Log.d(TAG, "expand() panel added")
        }.onFailure { e ->
            Log.e(TAG, "expand() failed", e)
            hide()
        }
    }

    private fun collapse() {
        Log.d(TAG, "collapse() currentAnalysis=${currentAnalysis != null}")
        hideViews()
        if (currentAnalysis != null) showBubbleSafe()
        isExpanded = false
        handler.removeCallbacks(autoHideRunnable)
    }

    fun hide() {
        hideViews()
        bubble = null
        panel = null
        bubbleParams = null
        panelParams = null
        isExpanded = false
        currentAnalysis = null
        onOpenCallback = null
        onCloseCallback = null
        lastShownSignature = ""
        handler.removeCallbacks(autoHideRunnable)
    }

    private fun hideViews() {
        Log.d(TAG, "hideViews() bubble=${bubble != null} panel=${panel != null}")
        handler.removeCallbacks(autoHideRunnable)
        bubble?.let { runCatching { windowManager.removeView(it) } }
        panel?.let { runCatching { windowManager.removeView(it) } }
        bubble = null
        panel = null
    }

    /** Muestra (o reubica) la burbuja pequeña collapsada. */
    private fun showBubble() {
        Log.d(TAG, "showBubble() currentAnalysis=${currentAnalysis != null} bubble=$bubble")
        bubble?.let { runCatching { windowManager.removeView(it) } }
        val analysis = currentAnalysis ?: return
        val accent = verdictAccent(analysis.verdict)

        val bubbleSize = (60f * density).roundToInt()
        val bubbleView = TextView(context).apply {
            text = verdictIcon(analysis.verdict)
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(245, 13, 23, 20))
                setStroke((2.5f * density).roundToInt(), accent)
            }
            layoutParams = ViewGroup.LayoutParams(bubbleSize, bubbleSize)
        }
        val params = WindowManager.LayoutParams(
            bubbleSize,
            bubbleSize,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (currentX - bubbleSize / 2f).roundToInt()
            y = (currentY - bubbleSize / 2f).roundToInt()
        }

        attachBubbleDrag(bubbleView, params, bubbleView)
        bubbleView.setOnClickListener {
            toggle() // collapsado → expandido; expandido → collapsado
        }

        bubble = bubbleView
        bubbleParams = params
        runCatching { windowManager.addView(bubbleView, params) }
        Log.d(TAG, "showBubble() added view, bubbleSize=$bubbleSize")
    }

    private fun showBubbleSafe() {
        runCatching { showBubble() }.onFailure { e ->
            Log.e(TAG, "showBubble() failed", e)
            hide()
        }
    }

    /** Reconstruye el panel expandido con los datos actuales. */
    private fun rebuildPanel() {
        if (!isExpanded || currentAnalysis == null) return
        runCatching {
            hideViews()
            val accent = verdictAccent(currentAnalysis!!.verdict)
            val accentText = verdictTextColor(currentAnalysis!!.verdict)
            val (card, close, openApp) = buildPanel(accent, accentText, currentAnalysis!!, currency, todayNet, todayTrips)

            // Panel alargado y compacto (más ancho, menos alto)
            val width = panelParams?.width ?: (metrics.widthPixels * 0.90f).coerceAtMost(360f * density).roundToInt()
            panelParams = WindowManager.LayoutParams(
                width,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = ((screenWidth - width) / 2f).roundToInt()
                y = (90f * density).roundToInt()
            }

            attachPanelDrag(card, panelParams!!, card, close, openApp)
            close.setOnClickListener { hide() }
            openApp.setOnClickListener {
                onOpenCallback?.invoke()
                hide()
            }
            panel = card
            windowManager.addView(card, panelParams!!)
            handler.postDelayed(autoHideRunnable, AUTO_HIDE_MS)
        }.onFailure { e ->
            Log.e(TAG, "rebuildPanel() failed", e)
            hide()
        }
    }

    private fun buildPanel(
        accent: Int,
        accentText: Int,
        analysis: Analysis,
        currency: String,
        todayNet: Double,
        todayTrips: Int,
    ): Triple<LinearLayout, TextView, TextView> {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 18f * density
                setColor(Color.argb(242, 13, 23, 20))
                setStroke((2f * density).roundToInt(), accent)
            }
            elevation = 14f * density
            outlineProvider = ViewOutlineProvider.BACKGROUND
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }

        // Barra superior compacta
        val top = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(TextView(context).apply {
            text = "🚕"
            textSize = 18f
            setPadding(0, 0, dp(8), 0)
        })
        top.addView(TextView(context).apply {
            text = "Viaje Rentable"
            textSize = 15f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        })
        top.addView(View(context).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
        val close = TextView(context).apply {
            text = "✕"
            textSize = 17f
            setTextColor(Color.rgb(159, 181, 169))
            setPadding(dp(4), dp(1), dp(2), dp(1))
        }
        top.addView(close)
        card.addView(top)

        // Fila 1: veredicto + "Recibes $" grande (centrado)
        card.addView(TextView(context).apply {
            text = analysis.verdict.label
            textSize = 13f
            setTextColor(accentText)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, dp(3), 0, dp(2))
        })
        card.addView(TextView(context).apply {
            val label = "Recibes "
            val amount = money(analysis.payout, currency)
            val full = label + amount
            text = SpannableString(full).apply {
                setSpan(ForegroundColorSpan(Color.rgb(180, 235, 205)), 0, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(ForegroundColorSpan(Color.WHITE), label.length, full.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(StyleSpan(Typeface.BOLD), label.length, full.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            textSize = 24f
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, dp(2), 0, dp(8))
        })

        // Fila 2: Oferta − App = Recibes (colores diferenciados)
        val gross = money(analysis.grossFare, currency)
        val withheld = money(analysis.platformCommission + analysis.platformDiscount, currency)
        val payout = money(analysis.payout, currency)
        val pct = if (analysis.grossFare > 0.0) {
            String.format(Locale.getDefault(), "%.0f", analysis.platformCommission / analysis.grossFare * 100.0)
        } else "0"
        card.addView(buildCompareRow(context, gross, withheld, pct, payout))

        // Fila 3: métricas con colores ($/km, $/h, km, min, meta)
        val perKm = "${money(analysis.effectivePerKm, currency)}/km"
        val perHour = "${money(analysis.effectivePerHour, currency)}/h"
        card.addView(buildMetricsRow(context, perKm, perHour, analysis.effectivePerKm, analysis.distanceKm, analysis.minutes, analysis.targetPerKm, accent))

        // Fila 4: Neto tras combustible + Hoy (colores diferenciados)
        card.addView(buildNetoHoyRow(context, analysis.net, todayNet, todayTrips, accentText))

        // Botón abrir app (más pequeño, al final)
        val openApp = TextView(context).apply {
            text = "Abrir app"
            textSize = 12f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 8f * density
                setColor(accent)
            }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(36)).apply { topMargin = dp(10) }
        }
        card.addView(openApp)

        return Triple(card, close, openApp)
    }

    /** Fila: Oferta (gris) − App (coral) = Recibes (verde) */
    private fun buildCompareRow(context: Context, gross: String, withheld: String, pct: String, payout: String): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(2), 0, dp(6))
        }
        row.addView(TextView(context).apply {
            text = "Oferta "
            textSize = 10.5f
            setTextColor(Color.rgb(180, 190, 185))
        })
        row.addView(TextView(context).apply {
            text = gross
            textSize = 13f
            setTextColor(Color.rgb(220, 230, 225))
            typeface = Typeface.DEFAULT_BOLD
        })
        row.addView(TextView(context).apply {
            text = "  −  "
            textSize = 10.5f
            setTextColor(Color.rgb(159, 181, 169))
        })
        row.addView(TextView(context).apply {
            text = "App $withheld ($pct%)"
            textSize = 10.5f
            setTextColor(Color.rgb(255, 145, 140))
            typeface = Typeface.DEFAULT_BOLD
        })
        row.addView(TextView(context).apply {
            text = "  =  "
            textSize = 10.5f
            setTextColor(Color.rgb(159, 181, 169))
        })
        row.addView(TextView(context).apply {
            text = payout
            textSize = 13f
            setTextColor(Color.rgb(110, 231, 168))
            typeface = Typeface.DEFAULT_BOLD
        })
        return row
    }

    /** Fila: $/km (azul) · $/h (amarillo) · km (gris) · min (gris) · meta (verde) */
    private fun buildMetricsRow(context: Context, perKm: String, perHour: String, effectivePerKm: Double, distanceKm: Double, minutes: Double, targetPerKm: Double, accent: Int): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(2), 0, dp(6))
        }
        row.addView(TextView(context).apply {
            text = "$perKm real"
            textSize = 10.5f
            setTextColor(Color.rgb(143, 184, 255))
            typeface = Typeface.DEFAULT_BOLD
        })
        row.addView(TextView(context).apply {
            text = "  ·  "
            textSize = 10.5f
            setTextColor(Color.rgb(159, 181, 169))
        })
        row.addView(TextView(context).apply {
            text = perHour
            textSize = 10.5f
            setTextColor(Color.rgb(255, 224, 150))
            typeface = Typeface.DEFAULT_BOLD
        })
        row.addView(TextView(context).apply {
            text = "  ·  "
            textSize = 10.5f
            setTextColor(Color.rgb(159, 181, 169))
        })
        row.addView(TextView(context).apply {
            text = "${formatNumber(distanceKm)} km"
            textSize = 10.5f
            setTextColor(Color.rgb(200, 210, 205))
        })
        row.addView(TextView(context).apply {
            text = "  ·  "
            textSize = 10.5f
            setTextColor(Color.rgb(159, 181, 169))
        })
        row.addView(TextView(context).apply {
            text = "${formatInt(minutes)} min"
            textSize = 10.5f
            setTextColor(Color.rgb(200, 210, 205))
        })
        if (targetPerKm > 0.0) {
            val ratio = effectivePerKm / targetPerKm
            row.addView(TextView(context).apply {
                text = "  ·  "
                textSize = 10.5f
                setTextColor(Color.rgb(159, 181, 169))
            })
            row.addView(TextView(context).apply {
                text = "${formatInt(ratio * 100.0)} meta"
                textSize = 10f
                setTextColor(Color.rgb(120, 255, 170))
                typeface = Typeface.DEFAULT_BOLD
            })
        }
        return row
    }

    /** Fila: Neto tras combustible (verde) · Hoy (verde claro) */
    private fun buildNetoHoyRow(context: Context, net: Double, todayNet: Double, todayTrips: Int, accentText: Int): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(2), 0, dp(2))
        }
        row.addView(TextView(context).apply {
            text = "Neto tras combustible "
            textSize = 10f
            setTextColor(Color.rgb(180, 235, 205))
        })
        row.addView(TextView(context).apply {
            text = money(net, "\$")
            textSize = 14f
            setTextColor(accentText)
            typeface = Typeface.DEFAULT_BOLD
        })
        if (todayTrips > 0 || todayNet != 0.0) {
            row.addView(TextView(context).apply {
                text = "  ·  Hoy "
                textSize = 10f
                setTextColor(Color.rgb(159, 181, 169))
            })
            row.addView(TextView(context).apply {
                text = money(todayNet, "\$")
                textSize = 14f
                setTextColor(Color.rgb(110, 231, 168))
                typeface = Typeface.DEFAULT_BOLD
            })
            row.addView(TextView(context).apply {
                text = " · $todayTrips viajes"
                textSize = 10f
                setTextColor(Color.rgb(159, 181, 169))
            })
        }
        return row
    }

    private fun attachBubbleDrag(
        handle: View,
        params: WindowManager.LayoutParams,
        bubble: View,
    ) {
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
                    if (abs(dx) > 6 || abs(dy) > 6) moved = true
                    if (moved) {
                        params.x = startParamX + dx
                        params.y = startParamY + dy
                        runCatching { windowManager.updateViewLayout(bubble, params) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    currentX = (params.x + params.width / 2f).toFloat()
                    currentY = (params.y + params.height / 2f).toFloat()
                    snapToEdge(params, bubble)
                    if (!moved) toggle() // toque corto: desplegar / plegar
                    true
                }
                else -> false
            }
        }
    }

    /** Pega la burbuja al borde izquierdo/derecho si está cerca al soltar. */
    private fun snapToEdge(params: WindowManager.LayoutParams, bubble: View) {
        val bubbleWidth = params.width
        val bubbleHeight = params.height
        val centerX = params.x + bubbleWidth / 2f
        val snapDistance = 140f * density

        var newX = params.x
        var newY = params.y

        if (centerX < screenWidth / 2f) {
            if (centerX < snapDistance) newX = 0
        } else {
            if (screenWidth - centerX < snapDistance) newX = screenWidth - bubbleWidth
        }
        newY = Math.max(0, Math.min(newY.toInt(), screenHeight - bubbleHeight))

        if (newX != params.x || newY != params.y) {
            params.x = newX
            params.y = newY
            runCatching { windowManager.updateViewLayout(bubble, params) }
            currentX = (newX + bubbleWidth / 2f).toFloat()
            currentY = (newY + bubbleHeight / 2f).toFloat()
        }
    }

    private fun attachPanelDrag(
        handle: View,
        params: WindowManager.LayoutParams,
        card: View,
        close: TextView,
        openApp: TextView,
    ) {
        var startX = 0f
        var startY = 0f
        var startParamX = 0
        var startParamY = 0
        var moved = false
        handle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    runCatching {
                        val loc = IntArray(2)
                        val x = event.rawX.toInt()
                        val y = event.rawY.toInt()
                        val onButton = listOf(close, openApp).any { v ->
                            v.getLocationOnScreen(loc)
                            x >= loc[0] && x <= loc[0] + v.width && y >= loc[1] && y <= loc[1] + v.height
                        }
                        if (onButton) return@runCatching false
                    }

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
                    runCatching {
                        currentX = (params.x + params.width / 2f).toFloat()
                        currentY = (params.y + params.height / 2f).toFloat()
                    }
                    if (!moved) {
                        collapse()
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun buildCompareLine(full: String, currency: String, analysis: Analysis): SpannableString {
        val flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        return SpannableString(full).apply {
            val gross = money(analysis.grossFare, currency)
            val withheld = money(analysis.platformCommission + analysis.platformDiscount, currency)
            val payout = money(analysis.payout, currency)
            indexOf(gross).takeIf { it >= 0 }?.let { i ->
                setSpan(ForegroundColorSpan(Color.rgb(220, 230, 225)), i, i + gross.length, flags)
            }
            val appIdx = indexOf("App $withheld")
            if (appIdx >= 0) {
                val end = appIdx + "App $withheld".length
                setSpan(ForegroundColorSpan(Color.rgb(255, 145, 140)), appIdx, end, flags)
                setSpan(StyleSpan(Typeface.BOLD), appIdx, end, flags)
            }
            val eqIdx = indexOf("=  $payout")
            if (eqIdx >= 0) {
                val start = eqIdx + 3
                setSpan(ForegroundColorSpan(Color.rgb(110, 231, 168)), start, start + payout.length, flags)
                setSpan(StyleSpan(Typeface.BOLD), start, start + payout.length, flags)
            }
        }
    }

    private fun buildTodayLine(currency: String, todayNet: Double, todayTrips: Int): SpannableString {
        val full = "Hoy: ${money(todayNet, currency)} neto · $todayTrips viajes"
        return SpannableString(full).apply {
            val start = full.indexOf("${money(todayNet, currency)}")
            setSpan(ForegroundColorSpan(Color.rgb(110, 231, 168)), start, start + money(todayNet, currency).length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(1), start, start + money(todayNet, currency).length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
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
    private fun formatNumber(value: Double): String = String.format(Locale.getDefault(), "%.1f", value)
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
