package com.cryozerg.viajerentable.accessibility

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.cryozerg.viajerentable.analysis.OfferProcessor
import com.cryozerg.viajerentable.repository.AppRepository

class RideAccessibilityService : AccessibilityService() {
    @Volatile private var lastTextHash = 0
    @Volatile private var lastTextAt = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        AppRepository.get(this).accessibilityConnected = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString().orEmpty()
        if (pkg == packageName) return
        if (!isRideHailingPackage(pkg)) return
        val builder = StringBuilder(512)
        val rideWindows = windows.orEmpty().filter {
            val wp = it.root?.packageName?.toString()
            wp != null && wp != packageName && isRideHailingPackage(wp)
        }
        if (rideWindows.isNotEmpty()) {
            rideWindows.forEach { window ->
                val root = window.root ?: return@forEach
                collectText(root, builder)
            }
        } else {
            val root = rootInActiveWindow ?: event.source ?: return
            val rootPkg = root.packageName?.toString().orEmpty()
            if (rootPkg.isNotBlank() && !isRideHailingPackage(rootPkg)) return
            collectText(root, builder)
        }
        if (builder.isBlank()) return
        val text = builder.toString()
        val hash = text.hashCode()
        val now = android.os.SystemClock.elapsedRealtime()
        if (hash == lastTextHash && now - lastTextAt < 700L) return
        lastTextHash = hash
        lastTextAt = now
        OfferProcessor.process(this, text.take(4000), "accesibilidad:$pkg")
    }

    private fun isRideHailingPackage(packageName: String): Boolean =
        packageName.startsWith("com.ubercab") ||
            packageName.startsWith("com.didi") ||
            packageName.startsWith("com.cabify") ||
            packageName.startsWith("com.indriver") ||
            packageName.startsWith("in.driver") ||
            packageName.startsWith("com.didiglobal") ||
            packageName.startsWith("sinet.startup.inDriver") ||
            packageName.startsWith("com.ninetynine") ||
            packageName.startsWith("com.taxis99") ||
            packageName.startsWith("br.com.99") ||
            packageName.startsWith("com.bolt") ||
            packageName.startsWith("ee.mtakso") ||
            packageName.startsWith("taxi.android.client")

    private fun collectText(node: AccessibilityNodeInfo?, builder: StringBuilder) {
        if (node == null || builder.length >= 4000) return
        node.text?.toString()?.takeIf { it.isNotBlank() }?.let { builder.append(it).append(" | ") }
        node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let { builder.append(it).append(" | ") }
        for (i in 0 until node.childCount) {
            collectText(node.getChild(i), builder)
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        AppRepository.get(this).accessibilityConnected = false
        super.onDestroy()
    }
}
