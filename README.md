# RAILSMART – Railway Ticket Availability & Booking System

RailSmart is a production-style, native Android railway reservation system built with Jetpack Compose, Material Design 3, Room SQLite persistence, and dual-mode AI trip assistance (Gemini API with an intelligent local fallback).

---

## 🚆 System Highlights & Features

1. **Station Search & Interactive Autocomplete**:
   - Pre-seeded with 30 major Indian railway junctions (NDLS, HWH, MMCT, CSMT, MAS, SBC, PNBE, CNB, ADI, HYB, SC, BSB, LKO, PUNE, JP, GHY, TVC, BPL, NGP, BBS, RNC, JAT, AGC, BRC, SUR, CDG, GKP, PRYJ, ASR, DDU).
   - Fast instant search dialog filtering by station name, city, and station code.

2. **Train Search & Live Quota Engine**:
   - 20 high-demand Express, Rajdhani, Shatabdi, and Vande Bharat trains.
   - Live availability badges calculated dynamically across 60 days of journey dates:
     - `AVL <count>`: Confirmed berths available (Forest Green).
     - `RAC <count>`: Reservation Against Cancellation seats (Amber).
     - `WL <count>`: Waitlist positions (Ruby Red).
     - `REGRET`: Booking closed.
   - Class-wise fare breakdowns across SL, 3A, 2A, 1A, and CC coaches.

3. **Multi-Passenger Booking & Berth Allocation**:
   - Book tickets for 1 to 6 passengers per transaction.
   - Captures Name, Age, Gender, and Berth Preference (Lower, Middle, Upper, Side Lower, Side Upper, Window).
   - Deterministic seat allocation algorithm allocating coach prefixes (e.g. `B2-19`, `S3-42`, `RAC-4`, `WL-2`).
   - Generates authentic, unique 10-digit PNR numbers.

4. **Simulated Payment Gateway**:
   - Multi-tab checkout with UPI ID validation and Credit/Debit Card form.
   - Simulated transaction processing with immediate confirmation receipts.

5. **Live PNR Tracker & E-Ticket Slip**:
   - 10-digit PNR lookup with quick-access chips for recent trips.
   - Electronic Reservation Slip with coach/berth allocation, journey countdown timer, and simulated QR ticket pass.
   - Native Android Intent share action.

6. **Tiered Cancellation & Waitlist Promotion**:
   - Partial or full passenger cancellation.
   - Automatic refund calculation based on time to departure:
     - `> 48 hours`: 90% refund (10% cancellation charge minus ₹60 clerkage).
     - `12 to 48 hours`: 75% refund (25% cancellation charge minus ₹60 clerkage).
     - `4 to 12 hours`: 50% refund (50% cancellation charge minus ₹60 clerkage).
     - `< 4 hours`: 0% refund.
     - Waitlist/RAC tickets: Flat ₹60 clerkage fee per passenger, full remainder refunded.
   - **Automated Waitlist Promotion Cascade**: Cancelling a confirmed passenger immediately promotes the top RAC passenger to Confirmed and allocates the freed berth; in turn, the top Waitlisted passenger is promoted to RAC.

7. **In-App Notification Center**:
   - Tracks booking confirmations, waitlist promotions, cancellation refunds, and journey alerts.
   - Visual badges and read/unread status toggles.

8. **RailSmart AI Assistant**:
   - Floating assistant accessible from anywhere in the app.
   - Seamlessly queries the live Room SQLite database for PNR status, train schedules, refund policies, and fare breakdowns.
   - Operates 100% offline via its built-in rule engine, or via Gemini API when configured.

9. **Admin Console & Quota Management**:
   - Real-time revenue, total bookings, and cancellation statistics.
   - Live quota inspector allowing direct adjustments to available, RAC, and WL seats.

10. **Authentication & Profile Management**:
   - User Registration (Name, Email, 10-digit Mobile, Password) and Sign In.
   - **Password Complexity Validator**: Enforces at least 8 characters, at least 1 number (0-9), and at least 1 special character (`!@#$%^&*`).
   - Real-time visual checklist indicators during registration.
   - Profile card with avatar, role pill (Passenger / Administrator), and SMS notification toggle.
   - Pre-seeded Demo Logins with one-tap quick-fill buttons:
     - 👤 **Test User**: `user@railsmart.in` / `User@123`
     - 🛡️ **Admin User**: `admin@railsmart.in` / `Admin@123`

11. **Light & Dark Mode Preference**:
   - Persistent Theme preference: **System Default**, **Light Mode**, or **Dark Mode**.
   - Accessible via the Account settings screen with interactive preview tiles.
   - Instant 1-tap quick toggle button in the top navigation header on every screen.

---

## 🛠️ Tech Stack & Architecture

- **Language**: Kotlin 2.2
- **UI Toolkit**: Jetpack Compose with Material Design 3
- **Local Persistence**: Room SQLite Database (with KSP annotation processor)
- **Architecture**: MVVM with Repository Pattern and reactive Kotlin Coroutine `Flow` streams
- **AI Engine**: Firebase AI Logic (Gemini API) + Local Regex & Intent Fallback
- **System Theme**: Indian Railway Navy (`#0D3B66`) and Heritage Saffron (`#F4A261`)

---

## 🚀 Setup & Execution

### Pre-requisites
- Android Studio Ladybug / Meerkat (or AI Studio streaming emulator)
- Android SDK 36 (minSdk 24)
- JDK 17 / 21

### Run the App
```bash
# Assemble debug APK via Gradle wrapper
./gradlew assembleDebug

# Run Android unit & Robolectric tests
./gradlew :app:testDebugUnitTest

# Run Python data importer & model tests
python -m pip install -r requirements.txt
python -m pytest -v
```

> **Debug Signing**: `app/build.gradle.kts` expects `debug.keystore` at the project root for `assembleDebug`. If missing on a fresh clone, generate it with:
> `keytool -genkeypair -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"`

---

## 🧪 Testing Checklist & Verification

1. **Train Search**:
   - Search `NDLS` (New Delhi) to `HWH` (Howrah).
   - Verify `12302 New Delhi Howrah Rajdhani` appears with live availability badges and operating-day matching.
2. **Booking & Seat Allocation**:
   - Tap `3A` on `12302` -> Add 2 passengers -> Enter simulated UPI ID or Card details -> Pay.
   - Confirm unique 10-digit PNR is generated and berths are allocated (e.g. `B2-x`).
3. **PNR Status Tracking**:
   - Navigate to the PNR tab -> Select your recent booking chip or enter your generated 10-digit PNR.
   - Verify Electronic Reservation Slip displays all passengers, coach/berth, and status.
4. **Cancellation & Waitlist Promotion**:
   - Tap "Cancel Ticket / Refund" on PNR screen.
   - Select 1 passenger -> Inspect the live refund estimation -> Tap "Confirm Cancel".
   - Notice the refund is logged and the passenger status turns to `CAN`.
   - Check the Alerts tab to see the cancellation confirmation.
5. **AI Assistant**:
   - Tap the floating "Ask AI Assistant" button.
   - Tap "Check my bookings" or type "What are the refund rules?".
   - Verify instantaneous, accurate response grounded in user-scoped database facts.
6. **Admin Console**:
   - Sign in as Admin (`admin@railsmart.in` / `Admin@123`) and tap the Admin icon.
   - Verify Revenue, Total Bookings, and Cancellations metrics update dynamically.
   - Edit a train's quota to test RAC and Waitlist scenarios.

---

> **Notice**: Payment processing, seat reservations, and SMS notifications in RailSmart are simulated locally within the app for demonstration and educational purposes.
