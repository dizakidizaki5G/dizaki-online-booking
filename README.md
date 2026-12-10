# Dizaki Express (Android, Kotlin + Jetpack Compose)

Native passenger bus-booking app. 100% Compose, no WebView.

## Run
1. Open this folder in Android Studio (Koala or newer, JDK 17).
2. Let Gradle sync, pick a device or emulator (API 24+), press Run.
3. Command line: `gradle assembleDebug` (needs Gradle 8.9 and the Android SDK). APK: `app/build/outputs/apk/debug/`.
   To create the wrapper jar locally: `gradle wrapper --gradle-version 8.9`.

## CI
`.github/workflows/ci.yml` builds the debug APK on every push and pull request, runs lint, and uploads the APK as an artifact.

## Structure
- `data/Data.kt` models, mock routes/buses/pricing, local storage (swap for a real API)
- `ui/AppViewModel.kt` booking state, payment simulation, booking rules
- `ui/Components.kt`, `Theme.kt` design system
- `ui/Screens*.kt` all screens, `ui/AppNav.kt` navigation and transitions

## Simulated
Payments (numbers ending in 0 fail), OTP (123456), bus tracking, support and refunds.
Needed for production: auth + database, real-time seat availability, mobile-money gateway, SMS/email, GPS, admin dashboard.

## Permissions
Declared: INTERNET, ACCESS_NETWORK_STATE (for the future backend), POST_NOTIFICATIONS (asked at launch on Android 13+), VIBRATE.
The app does not call any server yet.

## Shared ticket
`ui/TicketFormat.kt` builds the plain-text e-ticket (title, booking reference, passenger, journey, fare, important information, QR line). Edit the text there.
