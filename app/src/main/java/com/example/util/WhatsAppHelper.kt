package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.entity.BookingEntity
import com.example.data.entity.PassengerEntity
import com.example.data.entity.RefundEntity
import com.example.data.entity.TrainEntity
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

object WhatsAppHelper {

    /**
     * Launch WhatsApp or fallback to generic share with prefilled message.
     */
    fun openWhatsAppMessage(context: Context, mobileWithCountryCode: String?, message: String) {
        try {
            val encodedMessage = URLEncoder.encode(message, StandardCharsets.UTF_8.toString())
            val cleanPhone = mobileWithCountryCode?.replace(Regex("[^0-9]"), "") ?: ""
            val formattedPhone = if (cleanPhone.length == 10) "91$cleanPhone" else cleanPhone

            val whatsappUri = if (formattedPhone.isNotEmpty()) {
                Uri.parse("https://api.whatsapp.com/send?phone=$formattedPhone&text=$encodedMessage")
            } else {
                Uri.parse("https://api.whatsapp.com/send?text=$encodedMessage")
            }

            val whatsappIntent = Intent(Intent.ACTION_VIEW, whatsappUri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

            // Try WhatsApp directly first
            whatsappIntent.setPackage("com.whatsapp")
            if (whatsappIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(whatsappIntent)
                return
            }

            // Try WhatsApp Business next
            whatsappIntent.setPackage("com.whatsapp.w4b")
            if (whatsappIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(whatsappIntent)
                return
            }

            // Fallback: Open in browser/system chooser
            val browserIntent = Intent(Intent.ACTION_VIEW, whatsappUri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            if (browserIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(browserIntent)
            } else {
                // Generic share fallback
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share via"))
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Could not open WhatsApp: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Send 6-digit WhatsApp OTP verification message
     */
    fun sendOtpViaWhatsApp(context: Context, mobile: String, otp: String) {
        val msg = """
            🚂 *RAILSMART VERIFICATION OTP* 🚂
            ━━━━━━━━━━━━━━━━━━━━━
            Your 6-digit login OTP is: *${otp}*
            
            ⏱️ Valid for 10 minutes.
            🔒 Never share your OTP with anyone.
            
            Welcome to Indian Railways Smart Reservation!
        """.trimIndent()

        openWhatsAppMessage(context, mobile, msg)
    }

    /**
     * Send E-Ticket confirmation via WhatsApp
     */
    fun shareTicketViaWhatsApp(
        context: Context,
        booking: BookingEntity,
        train: TrainEntity?,
        passengers: List<PassengerEntity>
    ) {
        val paxListText = passengers.joinToString("\n") { p ->
            val berthInfo = if (p.allocatedCoach.isNotBlank()) "${p.allocatedCoach}/${p.allocatedBerth} (${p.berthType})" else "WL/RAC"
            "• ${p.name} (${p.gender}/${p.age}) - *${p.currentStatus}* [$berthInfo]"
        }

        val msg = """
            🎫 *RAILSMART E-TICKET CONFIRMATION*
            ━━━━━━━━━━━━━━━━━━━━━
            📌 *PNR:* ${booking.pnr}
            🚆 *Train:* ${booking.trainNumber} - ${train?.name ?: "Indian Railways"}
            📅 *Journey Date:* ${booking.journeyDate}
            🚩 *Route:* ${booking.fromStationCode} ➔ ${booking.toStationCode}
            🏷️ *Class:* ${booking.coachClass} | *Fare:* ₹${String.format(Locale.US, "%.2f", booking.totalFare)}
            📋 *Status:* ${booking.status}
            
            👥 *PASSENGERS:*
            $paxListText
            
            ━━━━━━━━━━━━━━━━━━━━━
            Wish you a safe & comfortable journey! 🇮🇳
            Verify on NTES / RailSmart App
        """.trimIndent()

        openWhatsAppMessage(context, booking.userMobile, msg)
    }

    /**
     * Share live PNR Status via WhatsApp
     */
    fun sharePnrStatusViaWhatsApp(
        context: Context,
        pnr: String,
        train: TrainEntity?,
        booking: BookingEntity,
        passengers: List<PassengerEntity>
    ) {
        val paxListText = passengers.joinToString("\n") { p ->
            val seat = if (p.isCancelled) "CANCELLED" else "${p.allocatedCoach} ${p.allocatedBerth} (${p.currentStatus})"
            "• ${p.name}: $seat"
        }

        val msg = """
            🔍 *RAILSMART LIVE PNR STATUS*
            ━━━━━━━━━━━━━━━━━━━━━
            📌 *PNR:* $pnr
            🚆 *Train:* ${booking.trainNumber} - ${train?.name ?: "Express"}
            📅 *Date:* ${booking.journeyDate} (${booking.fromStationCode} ➔ ${booking.toStationCode})
            🏷️ *Class:* ${booking.coachClass}
            
            👥 *PASSENGER STATUS:*
            $paxListText
            
            ━━━━━━━━━━━━━━━━━━━━━
            Tracked in Real-Time on RailSmart Portal
        """.trimIndent()

        openWhatsAppMessage(context, booking.userMobile, msg)
    }

    /**
     * Share Refund & Cancellation Receipt via WhatsApp
     */
    fun shareRefundReceiptViaWhatsApp(
        context: Context,
        pnr: String,
        train: TrainEntity?,
        booking: BookingEntity,
        refunds: List<RefundEntity>
    ) {
        val totalOrig = refunds.sumOf { it.originalFare }
        val totalDeduction = refunds.sumOf { it.originalFare - it.refundAmount }
        val totalRefund = refunds.sumOf { it.refundAmount }

        val refundBreakdown = refunds.joinToString("\n") { r ->
            val fee = (r.originalFare - r.refundAmount).coerceAtLeast(0.0)
            "• ${r.passengerName}: Refund ₹${String.format(Locale.US, "%.2f", r.refundAmount)} (Fee: ₹${String.format(Locale.US, "%.2f", fee)})"
        }

        val msg = """
            🧾 *RAILSMART CANCELLATION & REFUND RECEIPT*
            ━━━━━━━━━━━━━━━━━━━━━
            📌 *PNR:* $pnr
            🚆 *Train:* ${booking.trainNumber} - ${train?.name ?: "Train"}
            📅 *Journey Date:* ${booking.journeyDate}
            
            ❌ *CANCELLED PASSENGERS:*
            $refundBreakdown
            
            💰 *REFUND SUMMARY:*
            • Total Ticket Fare: ₹${String.format(Locale.US, "%.2f", totalOrig)}
            • Railway Deductions: ₹${String.format(Locale.US, "%.2f", totalDeduction)}
            • *Net Refund Amount:* *₹${String.format(Locale.US, "%.2f", totalRefund)}*
            
            Status: Refund has been initiated to your original payment method (${booking.paymentMethod}).
            Expected settlement: 3-5 banking days.
            ━━━━━━━━━━━━━━━━━━━━━
            RailSmart Passenger Support
        """.trimIndent()

        openWhatsAppMessage(context, booking.userMobile, msg)
    }
}
