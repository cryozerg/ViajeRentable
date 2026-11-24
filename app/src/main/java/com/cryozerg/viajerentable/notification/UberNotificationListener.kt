package com.cryozerg.viajerentable.notification

import android.app.Notification
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.cryozerg.viajerentable.analysis.OfferProcessor
import com.cryozerg.viajerentable.repository.AppRepository

class UberNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        AppRepository.get(this).listenerConnected = true
    }

    override fun onListenerDisconnected() {
        AppRepository.get(this).listenerConnected = false
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!isRideHailingPackage(sbn.packageName)) return
        val text = extractText(sbn.notification)
        if (text.isBlank()) return
        OfferProcessor.process(this, text, sbn.packageName)
    }

    private fun extractText(notification: Notification): String {
        val extras = notification.extras ?: return notification.tickerText?.toString().orEmpty()
        val messages = @Suppress("DEPRECATION")
        extras.getParcelableArrayList<Bundle>(Notification.EXTRA_MESSAGES)
            ?.mapNotNull { it.getCharSequence(Notification.EXTRA_TEXT)?.toString() }
            .orEmpty()
        return (
            listOf(
                Notification.EXTRA_TITLE,
                Notification.EXTRA_TITLE_BIG,
                Notification.EXTRA_TEXT,
                Notification.EXTRA_BIG_TEXT,
                Notification.EXTRA_SUB_TEXT,
                Notification.EXTRA_SUMMARY_TEXT,
            ).mapNotNull { key -> extras.getCharSequence(key)?.toString()?.takeIf { it.isNotBlank() } } + messages
            ).distinct()
            .joinToString(" | ")
            .ifBlank { notification.tickerText?.toString().orEmpty() }
    }

    private companion object {
        fun isRideHailingPackage(packageName: String): Boolean =
            packageName.startsWith("com.ubercab") ||
                packageName.startsWith("com.didi") ||
                packageName.startsWith("com.cabify") ||
                packageName.startsWith("com.indriver") ||
                packageName.startsWith("in.driver")
    }
}
