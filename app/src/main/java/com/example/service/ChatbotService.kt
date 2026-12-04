package com.example.service

import com.example.data.entity.UserEntity
import com.example.data.repository.RailRepository
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.regex.Pattern

class ChatbotService(private val repository: RailRepository) {

    private val model by lazy {
        try {
            Firebase.ai.generativeModel("gemini-2.5-flash")
        } catch (e: Throwable) {
            null
        }
    }

    suspend fun processMessage(userQuery: String, currentUser: UserEntity? = null): String = withContext(Dispatchers.IO) {
        val trimmed = userQuery.trim()

        // Attempt Firebase AI generation if available
        try {
            val activeModel = model
            if (activeModel != null) {
                val dbContext = buildSystemContext(trimmed, currentUser)
                val prompt = """
                    You are RailSmart AI, an expert Indian Railways reservation assistant.
                    Here is accurate railway data from the local database:
                    $dbContext
                    
                    Answer the passenger query concisely, accurately, and professionally.
                    Query: $trimmed
                """.trimIndent()
                val response = activeModel.generateContent(prompt)
                val reply = response.text
                if (!reply.isNullOrBlank()) {
                    return@withContext reply
                }
            }
        } catch (e: Throwable) {
            // Fall back to rule-based engine below
        }

        // Robust Local Rule-Based Engine
        val ruleReply: String = evaluateRuleEngine(trimmed, currentUser)
        return@withContext ruleReply
    }

    private suspend fun buildSystemContext(query: String, currentUser: UserEntity?): String {
        val sb = StringBuilder()
        val pnrPattern = Pattern.compile("\\b(\\d{10})\\b")
        val matcher = pnrPattern.matcher(query)
        if (matcher.find()) {
            val pnr = matcher.group(1) ?: ""
            val booking = repository.getBookingByPnr(pnr)
            if (booking != null) {
                val canView = currentUser?.isAdmin == true ||
                    (currentUser != null && booking.userMobile == currentUser.mobile)
                if (canView) {
                    val passengers = repository.getPassengersList(pnr)
                    sb.append("PNR: $pnr | Train: ${booking.trainNumber} | Date: ${booking.journeyDate} | Status: ${booking.status}\n")
                    passengers.forEach {
                        sb.append("Passenger: ${it.name}, Status: ${it.currentStatus}, Coach: ${it.allocatedCoach}, Berth: ${it.allocatedBerth} (${it.berthType})\n")
                    }
                } else {
                    sb.append("PNR $pnr belongs to another passenger account and cannot be disclosed.\n")
                }
            }
        }
        return sb.toString()
    }

    private suspend fun evaluateRuleEngine(query: String, currentUser: UserEntity?): String {
        val lower = query.lowercase(Locale.ROOT)

        // 1. Check for 10-digit PNR lookup
        val pnrPattern = Pattern.compile("\\b(\\d{10})\\b")
        val matcher = pnrPattern.matcher(query)
        if (matcher.find()) {
            val pnr = matcher.group(1) ?: ""
            val booking = repository.getBookingByPnr(pnr)
            if (booking != null) {
                val canView = currentUser?.isAdmin == true ||
                    (currentUser != null && booking.userMobile == currentUser.mobile)
                if (!canView) {
                    return "🔒 PNR $pnr is linked to a different passenger mobile number. Sign in with the booking mobile number to view it."
                }
                val train = repository.getTrainByNumber(booking.trainNumber)
                val passengers = repository.getPassengersList(pnr)
                val passSummary = passengers.joinToString("\n") {
                    "• ${it.name} (${it.gender}/${it.age}): ${it.currentStatus} [${it.allocatedCoach}-${it.allocatedBerth}] ${it.berthType}"
                }
                return """
                    📋 PNR Status Details for $pnr:
                    • Train: ${train?.number ?: booking.trainNumber} ${train?.name ?: ""}
                    • From ${booking.fromStationCode} to ${booking.toStationCode}
                    • Date of Journey: ${booking.journeyDate}
                    • Class: ${booking.coachClass} | Booking: ${booking.status}
                    • Passengers:
                    $passSummary
                    • Total Fare Paid: ₹${booking.totalFare}
                """.trimIndent()
            } else {
                return "PNR $pnr was not found in the reservation system. Please verify the 10-digit number."
            }
        }

        // 1b. Check user's own bookings
        if (lower.contains("my booking") || lower.contains("my trip") || lower.contains("my pnr")) {
            val allBookings = repository.allBookings.first()
            val visible = if (currentUser?.isAdmin == true) allBookings
            else allBookings.filter { currentUser != null && it.userMobile == currentUser.mobile }

            if (visible.isEmpty()) {
                return "You have no active or past bookings yet. Search for trains and tap any class card to book a ticket!"
            }
            val list = visible.take(5).joinToString("\n") { b ->
                "• PNR ${b.pnr}: Train #${b.trainNumber} (${b.fromStationCode} ➔ ${b.toStationCode}) on ${b.journeyDate} [${b.coachClass}] — ${b.status}"
            }
            return "🎫 Your Recent RailSmart Bookings:\n\n$list"
        }

        // 2. Cancellation and Refund Rules
        if (lower.contains("refund") || lower.contains("cancellation") || lower.contains("cancel rule")) {
            return """
                📜 Official RailSmart Refund & Cancellation Rules:
                • > 48 Hours before departure: Flat 10% deduction + clerkage (₹60/passenger). 90% refund.
                • 12 to 48 Hours before departure: 25% deduction + clerkage (₹60/passenger). 75% refund.
                • 4 to 12 Hours before departure: 50% deduction + clerkage (₹60/passenger). 50% refund.
                • < 4 Hours before departure: No refund allowed.
                • Waitlist (WL) & RAC Tickets: Flat clerkage deduction (₹60/passenger), remainder refunded in full.
                • Waitlist Promotion: If a confirmed ticket is cancelled, the next RAC passenger is automatically promoted to Confirmed!
            """.trimIndent()
        }

        // 3. Train Search between stations
        val fromStation = findStationMention(lower)
        if (lower.contains("train") || lower.contains("schedule") || fromStation != null) {
            val stations = repository.searchStations("")
            var matchedFrom: String? = null
            var matchedTo: String? = null

            for (st in stations) {
                val nameLower = st.name.lowercase(Locale.ROOT)
                val codeLower = st.code.lowercase(Locale.ROOT)
                val cityLower = st.city.lowercase(Locale.ROOT)
                if (lower.contains(codeLower) || lower.contains(nameLower) || lower.contains(cityLower)) {
                    if (matchedFrom == null) {
                        matchedFrom = st.code
                    } else if (matchedTo == null && st.code != matchedFrom) {
                        matchedTo = st.code
                    }
                }
            }

            if (matchedFrom != null && matchedTo != null) {
                val trains = repository.searchTrains(matchedFrom, matchedTo)
                if (trains.isNotEmpty()) {
                    val list = trains.take(4).joinToString("\n\n") { t ->
                        "🚆 ${t.number} ${t.name}\n  Departure: ${t.departureTime} from ${t.fromStationCode} -> Arrival: ${t.arrivalTime} at ${t.toStationCode}\n  Duration: ${t.durationMinutes / 60}h ${t.durationMinutes % 60}m | Fares: SL ₹${t.baseFareSL}, 3A ₹${t.baseFare3A}, 2A ₹${t.baseFare2A}"
                    }
                    return "Here are trains operating between $matchedFrom and $matchedTo:\n\n$list"
                }
            }
        }

        // 4. Quota / RAC / Waitlist explanation
        if (lower.contains("rac") || lower.contains("waitlist") || lower.contains("wl") || lower.contains("quota")) {
            return """
                ℹ️ Understanding RailSmart Seat Statuses:
                • CNF (Confirmed): Guaranteed reserved berth with coach and seat number.
                • RAC (Reservation Against Cancellation): Guaranteed travel onboard! You share a side-lower berth and automatically get full berth upon any cancellation.
                • WL (Waitlist): Ticket booked after RAC capacity (10%) is filled. You move up dynamically as passengers cancel.
            """.trimIndent()
        }

        // 5. Fare queries
        if (lower.contains("fare") || lower.contains("price") || lower.contains("cost") || lower.contains("ticket")) {
            return """
                💰 Fare Structure Overview:
                • Sleeper (SL): Most budget-friendly non-AC sleeper berths.
                • 3rd AC (3A): Comfortable 3-tier air-conditioned berths with linen.
                • 2nd AC (2A): Spacious 2-tier air-conditioned berths with curtains.
                • 1st AC (1A): Luxury lockable coupe/cabin berths.
                • AC Chair Car (CC): Ergonomic executive seating for day intercity journeys.
                Use the Train Search screen to view exact real-time fares for any journey date.
            """.trimIndent()
        }

        // Default Friendly Greeting / Help
        return """
            👋 Hello! I am RailSmart AI, your personal railway reservation assistant.
            
            You can ask me to:
            • "Check my bookings"
            • "Check PNR <10-digit PNR>"
            • "Find trains between NDLS and HWH"
            • "What are the cancellation & refund rules?"
            • "Explain RAC vs Waitlist"
            • "Show 3A fares on Rajdhani Express"
        """.trimIndent()
    }

    private fun findStationMention(query: String): String? {
        val keywords = listOf("delhi", "ndls", "howrah", "hwh", "mumbai", "mmct", "chennai", "mas", "patna", "pnbe", "bangalore", "sbc", "varanasi", "bsb")
        return keywords.firstOrNull { query.contains(it) }
    }
}
