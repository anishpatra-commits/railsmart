# RailSmart fixes applied

## Changes
- App now starts signed out; it no longer restores the seeded default test user on startup.
- Removed the seeded Rahul Sharma sample booking, passengers and alerts from fresh installs.
- Added cleanup of the legacy demo PNR 4829104812 on startup for installations that already ran the older build.
- My Bookings now displays only bookings matching the signed-in user's mobile number (admins retain the all-bookings view).
- Notifications now display only alerts linked to the signed-in user's bookings (admins retain the all-alerts view).
- Added a delete icon to each alert and a confirmation dialog before deletion.
- Added DAO and repository support for deleting alerts.

## Important limitations / next steps
- This project currently uses a local Room database and locally simulated login/WhatsApp OTP, not a secure production identity backend.
- Mobile-number scoping prevents ordinary UI cross-account display in this demo app, but is not a substitute for server-side authorization.
- Existing users' old local database is retained; the known globally seeded demo PNR is cleaned up.
- The project ZIP did not include Gradle wrapper scripts/JAR, and this environment has no Gradle installation, so a full Android build could not be run here. Open the project in Google AI Studio or Android Studio and build/test it before distributing.
