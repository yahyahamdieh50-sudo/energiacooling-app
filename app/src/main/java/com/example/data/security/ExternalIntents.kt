package com.example.data.security

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.SparePart

object ExternalIntents {
    const val ENERGIA_WHATSAPP_NUMBER = "971508189940" // +971 50 818 9940 (energiacooling.store)
    const val ENERGIA_WEBSITE = "https://www.energiacooling.store"
    private const val CHANNEL_ID = "energia_cooling_updates"

    fun buildWhatsAppUrl(
        productName: String? = null,
        partNumber: String? = null,
        enquiryReference: String? = null,
        customNote: String? = null
    ): String {
        val message = buildString {
            append("Hello Energia Cooling team,")
            if (!enquiryReference.isNullOrBlank()) {
                append("\nEnquiry Ref: $enquiryReference")
            }
            if (!productName.isNullOrBlank()) {
                append("\nProduct: $productName")
            }
            if (!partNumber.isNullOrBlank()) {
                append("\nPart Number: $partNumber")
            }
            if (!customNote.isNullOrBlank()) {
                append("\nDetails: $customNote")
            } else if (productName.isNullOrBlank() && enquiryReference.isNullOrBlank()) {
                append("\nI need assistance sourcing an HVAC spare part.")
            }
        }
        return "https://wa.me/$ENERGIA_WHATSAPP_NUMBER?text=${Uri.encode(message)}"
    }

    fun openWhatsApp(
        context: Context,
        productName: String? = null,
        partNumber: String? = null,
        enquiryReference: String? = null,
        customNote: String? = null
    ) {
        val url = buildWhatsAppUrl(productName, partNumber, enquiryReference, customNote)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    /**
     * Validates Shopify Checkout URL before opening in Custom Tabs / external browser.
     * Strictly enforces HTTPS and expected Shopify/Energia Cooling hosts.
     */
    fun isTrustedCheckoutUrl(url: String): Boolean {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        return host == "energiacooling.store" ||
            host == "www.energiacooling.store" ||
            host.endsWith(".energiacooling.store") ||
            host.endsWith(".myshopify.com") ||
            host == "shop.app" ||
            host.endsWith(".shopify.com")
    }

    fun openShopifyCheckout(context: Context, checkoutUrl: String): Boolean {
        if (!isTrustedCheckoutUrl(checkoutUrl)) return false
        val customTabsBundle = android.os.Bundle().apply {
            putBinder("android.support.customtabs.extra.SESSION", null)
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(checkoutUrl)).apply {
            // Hint Android Custom Tabs when Chrome or compatible browser is present
            putExtras(customTabsBundle)
            putExtra("android.support.customtabs.extra.TOOLBAR_COLOR", 0xFF0B1F3A.toInt())
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun sharePart(context: Context, part: SparePart) {
        val priceText = part.priceAed?.let { "AED ${"%.2f".format(it)}" } ?: "Request Quotation"
        val shareText = buildString {
            append("${part.name}\n")
            append("Part Number: ${part.partNumber}\n")
            append("Manufacturer: ${part.manufacturer}\n")
            append("Price: $priceText\n")
            append("Energia Cooling: $ENERGIA_WEBSITE/products/${part.shopifyProductHandle ?: part.partNumber}")
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        val chooser = Intent.createChooser(sendIntent, "Share HVAC Spare Part").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Energia Cooling Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Quotation status changes, order confirmations, and shipping alerts."
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun postLocalStatusNotification(context: Context, title: String, body: String, notificationId: Int) {
        ensureNotificationChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}
