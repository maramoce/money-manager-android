# Money Manager Android

An Android personal finance and expense tracking application built with **Kotlin** and **Jetpack Compose**.

## Implemented Features

- **Daily Transactions (`DailyScreen`, `DailyViewModel`, `AddEditTransactionScreen`)**:
  - Create, edit, and delete income, expense, and transfer transactions persisted in Room (`MoneyRepository`).
  - Sub-tabs for `Daily`, `Day`, `Monthly`, `Summary`, and `Note` views, plus search and multi-criteria filtering.
  - Debt tracking linked to transactions (`unpaidDebtsByTransactionId`).
  - Export transactions to `.xlsx` using `ExcelExporter` (`org.dhatim:fastexcel`) and `FileProvider`.
- **Statistics (`StatsScreen`, `StatsViewModel`)**: Income and expense breakdown backed by Room transactions and categories.
- **Accounts & Account Types (`AccountsScreen`, `AccountsViewModel`, `AccountDetailScreen`, `AccountTypesViewModel`)**:
  - Add, soft-delete, and restore accounts; inspect per-account transaction charts.
  - Create, edit, toggle, and drag-to-reorder custom account types.
- **General Settings & Passcode Lock (`GeneralSettingsViewModel`, `PasscodeViewModel`, `SettingsRepository`)**:
  - Preferences persisted in DataStore (currency format, monthly cycle start, week start, color theme, start screen, input order, swipe gestures, etc.) and per-app locale support (`LocaleHelper`).
  - Passcode lock verification and saving via DataStore.
- **MB Bank Notification Listener (`BankNotificationListenerService`, `BankNotificationParser`)**:
  - Registered in `AndroidManifest.xml` (`BIND_NOTIFICATION_LISTENER_SERVICE`) to parse MB Bank notifications (`BankNotificationParser.MB_BANK_PACKAGE`) and match incoming transfers via `MoneyRepository.matchIncomingTransfer`.
  - Requires manually granting Notification Access in Android Settings (`Settings > Apps > Special app access > Notification access`).

## UI / Partial / In-Progress Features

- **Backup & Restore (`BackupRestoreScreen`, `BackupRestoreViewModel`)**: Only **Reset All Data** (`resetAllData`) is wired to `MoneyRepository`; Google Drive and import/export rows are not yet connected to backend/storage logic.
- **PC / Web Sync (`WebSyncScreen`)**: UI prototype only (toggles local `started` state; no local HTTP server implemented).
- **Referral & Rewards (`ReferralScreen`)**: Local UI state only (hardcoded referral code and in-memory points).
- **Account Config (`AccountConfigScreen`)**: Account types and deleted accounts/types are wired; the "transfer as expense" switch and "account settings" row are UI-only.

## Tech Stack

- **Language**: Kotlin (JVM target 17)
- **UI**: Jetpack Compose (Material 3, Compose BOM `2024.12.01`, Navigation Compose)
- **Architecture**: MVVM with Hilt Dependency Injection
- **Local Storage**: Room (`2.6.1`) & DataStore Preferences (`1.1.1`)
- **Image Loading**: Coil (`2.7.0`, including GIF support)
- **Export**: `org.dhatim:fastexcel` (`0.20.2`)
- **Firebase & Play Services**: Firebase Crashlytics, Google Services, Play In-App Review, Play In-App Update, Install Referrer

## Project Structure

```text
├── app/                    # Main Android application module
│   └── src/main/java/com/camera/qrscanner/barcode/
│       ├── ads/            # Ad management & frequency helpers
│       ├── data/           # Room database, DAOs, entities, models, repositories
│       ├── di/             # Hilt dependency injection modules
│       ├── platform/       # Android services & locale helpers
│       └── ui/             # Compose screens, ViewModels, navigation, theme
├── base-application/       # Base SDK/application module
├── gradle/                 # Gradle wrapper
├── build.gradle.kts
└── settings.gradle.kts
```

## Getting Started

### Prerequisites

- **Android Studio** (Ladybug or newer recommended)
- **JDK 17**
- **Android SDK**: `minSdk 28`, `compileSdk 35`, `targetSdk 35`

### Setup

1. Clone the repository:
   ```bash
   git clone https://github.com/maramoce/money-manager-android.git
   ```
2. Add your own `app/google-services.json` file (ignored by Git for security).
3. Open the project in Android Studio and sync Gradle, or build from the command line:
   ```bash
   ./gradlew assembleDebug
   ```
