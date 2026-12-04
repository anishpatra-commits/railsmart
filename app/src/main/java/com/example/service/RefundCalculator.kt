package com.example.service

import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.max

data class RefundCalculation(
    val hoursRemaining: Double,
    val tierLabel: String,
    val originalFarePerPax: Double,
    val deductionPercentage: Int,
    val clerkageFee: Double,
    val deductionAmount: Double,
    val refundAmountPerPax: Double
)

object RefundCalculator {

    const val CLERKAGE_FEE = 60.0

    fun calculateRefund(
        journeyDate: String,    // YYYY-MM-DD
        departureTime: String,  // HH:mm
        originalFarePerPax: Double,
        passengerStatus: String, // "CNF", "RAC", "WL"
        cancellationTimestamp: Long = System.currentTimeMillis()
    ): RefundCalculation {
        // If ticket is Waitlisted or RAC, flat clerkage applies regardless of hours
        if (passengerStatus == "WL" || passengerStatus == "RAC") {
            val refund = max(0.0, originalFarePerPax - CLERKAGE_FEE)
            return RefundCalculation(
                hoursRemaining = 999.0,
                tierLabel = "$passengerStatus Ticket Cancellation",
                originalFarePerPax = originalFarePerPax,
                deductionPercentage = 0,
                clerkageFee = CLERKAGE_FEE,
                deductionAmount = CLERKAGE_FEE,
                refundAmountPerPax = refund
            )
        }

        val departureMillis = try {
            val format = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            val date = format.parse("$journeyDate $departureTime")
            date?.time ?: (cancellationTimestamp + 48 * 3600 * 1000L)
        } catch (e: Exception) {
            cancellationTimestamp + 48 * 3600 * 1000L
        }

        val millisDiff = departureMillis - cancellationTimestamp
        val hoursRemaining = millisDiff / (1000.0 * 60 * 60)

        val (deductionPct, tierLabel) = when {
            hoursRemaining > 48.0 -> {
                Pair(10, "> 48 Hours before departure (10% + Clerkage)")
            }
            hoursRemaining in 12.0..48.0 -> {
                Pair(25, "12 to 48 Hours before departure (25% + Clerkage)")
            }
            hoursRemaining in 4.0..12.0 -> {
                Pair(50, "4 to 12 Hours before departure (50% + Clerkage)")
            }
            else -> {
                Pair(100, "< 4 Hours before departure (No refund)")
            }
        }

        val percentageDeduction = (originalFarePerPax * deductionPct) / 100.0
        val totalDeduction = if (deductionPct == 100) originalFarePerPax else (percentageDeduction + CLERKAGE_FEE)
        val refundAmount = max(0.0, originalFarePerPax - totalDeduction)

        return RefundCalculation(
            hoursRemaining = hoursRemaining,
            tierLabel = tierLabel,
            originalFarePerPax = originalFarePerPax,
            deductionPercentage = deductionPct,
            clerkageFee = if (deductionPct == 100) 0.0 else CLERKAGE_FEE,
            deductionAmount = totalDeduction,
            refundAmountPerPax = refundAmount
        )
    }
}
