# Money Manager Android

An Android personal finance and expense tracking application built with **Kotlin** and **Jetpack Compose**.

## Features

- **Daily Transactions (`DailyScreen`)**: Record income, expenses, and transfers; view transactions by day, calendar, monthly summary, and notes; search and filter transactions; export reports to Excel (`.xlsx`) using `fastexcel`.
- **Statistics (`StatsScreen`)**: Visual breakdown of income and expenses with interactive donut charts and period filters.
- **Accounts (`AccountsScreen`, `AccountDetailScreen`)**: Manage multiple accounts (cash, bank, credit, etc.), inspect per-account balances and charts, and reorder or configure account types.
- **Bank Notification Parsing (`BankNotificationListenerService`, `BankNotificationParser`)**: Optional notification listener integration to parse incoming bank transaction alerts.
- **Settings & Utilities (`MoreScreen`)**:
  - Category management (`CategoryListScreen`, `CategoryFormScreen`)
  - Backup & restore (`BackupRestoreScreen`)
  - Passcode lock (`PasscodeScreen`)
  - General settings, localization (`LocaleHelper`), web/PC sync, and help center
  - Play In-App Review & In-App Update integration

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
