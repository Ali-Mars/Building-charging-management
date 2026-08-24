# 🏢 مدیریت شارژ ساختمان · Building Charge Manager

<div align="center">

**A modern, Persian-first Android application for building managers to calculate, track, archive, and report monthly building charges — with local-first data storage and a premium iOS-inspired interface.**

[![Android](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](#)
[![Jetpack%20Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](#)
[![Room](https://img.shields.io/badge/Room-2.7.0-6F42C1?style=for-the-badge)](#)
[![RTL](https://img.shields.io/badge/UI-Persian%20%2F%20RTL-FF6F61?style=for-the-badge)](#)
[![License](https://img.shields.io/badge/License-TBD-lightgrey?style=for-the-badge)](#license)

</div>

---

## ✨ What is Building Charge Manager?

**Building Charge Manager** is an Android application designed around a very practical problem: managing a residential building's monthly maintenance charges without relying on spreadsheets, scattered notes, or manual calculations.

The app combines:

- 🧮 A configurable charge-calculation engine
- 🏢 Unit and resident management
- 💰 Payment and expense tracking
- 📱 Persian bank-SMS transaction handling
- 📄 Professional Persian RTL PDF reports
- 📊 Historical analytics and management dashboards
- 🧾 Receipt/invoice image attachments
- 💾 Selective backup and restore
- 🔐 Biometric application security
- 🧩 Android home-screen widgets
- 🔄 Local-network device-to-device transfer
- 📝 Activity history and recovery/trash support
- 🤖 Optional Gemini-powered building assistance

The application is **local-first**: the core building data is stored on the device using Room and can be exported/imported through the application's backup system. The project also contains an **optional Gemini AI integration**, which is the only feature in the current codebase that can communicate with an external service when configured.

---

## 🚀 Highlights

### 🧮 Flexible charge calculation

The calculation engine supports multiple charging models instead of hard-coding a single formula.

For each expense, the manager can choose rules such as:

- Equal distribution across all units
- Equal distribution across occupied units
- Per-capita distribution
- Area-based distribution
- Parking-based distribution
- Custom-ratio distribution
- Optional exemption for the manager/admin unit
- Expenses already covered by the base charge

The calculation engine also handles:

- Previous debt
- Previous credit
- Current-period payments
- Remaining debt
- Excess payment / future credit
- Paid/unpaid status
- Building-level collection percentage

The core implementation lives in `CalculationEngine.kt`, keeping financial logic separate from the UI.

---

## 🏢 Unit management

Each unit can contain more than just a unit number.

The current data model supports:

- Unit number
- Resident count
- Occupancy status
- Manager/admin status
- Previous debt
- Previous credit
- Payment status
- Resident name
- Phone number
- Notes
- Area in square meters
- Parking count
- Floor number
- Custom calculation ratio

This makes the unit model extensible enough for more advanced building-management features.

---

## 💳 Financial tracking

The app separates financial records into structured local entities rather than keeping everything as UI state.

### Payments

Payment transactions can store:

- Unit
- Amount
- Payment date
- Tracking/reference code
- Payer name
- Payment method
- Billing period
- Notes
- Local receipt image path
- Timestamp

### Expenses

Expenses support:

- Amount
- Category
- Division rule
- Admin exemption
- Base-charge coverage
- Receipt/invoice image
- Creation timestamp

Built-in expense categories include:

- 💧 Water
- ⚡ Electricity
- 🔥 Gas
- 🛗 Elevator
- 🧹 Cleaning
- 🔧 Maintenance
- 🧾 Other

---

## 📱 Bank SMS management

The application contains a local SMS-processing workflow for building-related bank notifications.

It includes:

- SMS receiver
- Bank SMS parser
- Rial/Toman amount handling
- Deposit detection
- Account information
- Transaction status
- Unit assignment
- Expense assignment
- Raw SMS preservation
- Notes

This allows the manager to review incoming financial notifications and connect relevant transactions to the building's records.

> **Privacy note:** SMS access is sensitive. The app requests SMS permissions because this feature is explicitly designed around bank transaction messages. The manager should only grant these permissions on a trusted device.

---

## 📄 Persian RTL PDF reporting

PDF generation is implemented as a dedicated module rather than being embedded in the screens.

The project includes a dedicated `BuildingPdfGenerator` and an embedded Persian font (`ravagh_black.ttf`) for Persian text rendering.

Reports are designed for:

- RTL Persian text
- Building-wide charge tables
- Unit-level financial information
- Manager payment instructions
- Professional printable/shareable output

The app also includes a dedicated PDF report screen for preview/report workflows.

---

## 📊 Analytics & history

Historical periods are persisted as first-class records through `PeriodArchiveEntity`.

The application includes an analytics dashboard capable of working with historical building data, including metrics such as:

- Total expenses
- Total income/collection
- Collection percentage
- Paid units
- Unpaid units
- Building financial trends
- Historical period comparisons

The repository also contains an activity-log system that records actions and supports trash/recovery semantics.

---

## 🧩 Android home-screen widgets

The project includes two Android App Widgets:

### 🏢 Building Summary Widget

Provides a quick financial overview without opening the application.

### 👥 Units Quick-Glance Widget

Provides a quick view of unit/debt/payment status.

Widgets are registered directly in the Android manifest and have dedicated provider/layout resources.

---

## 🔐 Security

The application includes biometric authentication support through AndroidX Biometric.

The current project contains:

- Application lock settings
- Biometric helper
- Device biometric/password authentication integration
- Android `USE_BIOMETRIC` permission

The exact authentication experience depends on the security capabilities configured on the Android device.

---

## 💾 Backup & Restore

One of the core architectural goals is to keep building data portable.

The backup system supports selectable data categories including:

- ⚙️ Settings
- 🏢 Units
- 🧾 Expenses
- 💳 Payments
- 📚 Period archives
- 💬 Bank SMS records
- 📝 Activity logs

Backups are exported as ZIP archives containing structured JSON data and locally stored receipt files.

The restore workflow can inspect a backup before applying it and supports selective restoration.

### Backup format

A typical backup is generated with a name similar to:

```text
Building_Backup_20260824_233000.zip
```

The archive contains a structured `backup.json` plus locally stored receipt files when available.

> **Important:** The application currently stores receipt image paths in transaction records and packages files from its local `receipts` directory into the backup. When changing the storage model in future versions, preserve the mapping between attachment metadata and archived files so restores remain portable.

---

## 🔄 Local network synchronization

The project contains a dedicated local-network synchronization layer:

- `LocalNetworkServerManager`
- `LocalNetworkSyncSheet`
- Wi-Fi/network permissions

The intended architecture allows devices on the same local network to exchange building data without requiring a cloud database.

This is deliberately different from a cloud sync architecture: the devices communicate directly over the local network.

---

## 🤖 Optional AI assistant

The project contains a `GeminiBuildingAssistant` and an `AiAdvisorScreen`.

This feature is **optional** and should be considered separate from the local-first core.

If AI functionality is enabled/configured, the project may require a Gemini API key and network access. The core building database, calculation engine, PDF generation, local backup system, widgets, and local-network transfer do not require a custom backend server.

For a completely offline deployment, the AI feature should remain disabled/unconfigured.

---

## 🧱 Architecture

The codebase is organized into functional layers:

```text
app/src/main/java/com/example/
│
├── MainActivity.kt
│
├── ai/
│   └── GeminiBuildingAssistant.kt
│
├── data/
│   ├── dao/
│   │   └── BuildingDao.kt
│   ├── database/
│   │   └── BuildingDatabase.kt
│   ├── models/
│   │   ├── ActivityLogEntity.kt
│   │   ├── BankSmsEntity.kt
│   │   ├── BuildingSettingsEntity.kt
│   │   ├── ExpenseEntity.kt
│   │   ├── PaymentTransactionEntity.kt
│   │   ├── PeriodArchiveEntity.kt
│   │   └── UnitEntity.kt
│   └── repository/
│       └── BuildingRepository.kt
│
├── engine/
│   └── CalculationEngine.kt
│
├── pdf/
│   └── BuildingPdfGenerator.kt
│
├── ui/
│   ├── components/
│   │   └── GlassmorphicComponents.kt
│   ├── screens/
│   │   ├── DashboardScreen.kt
│   │   ├── AnalyticsDashboardScreen.kt
│   │   ├── ExpensesScreen.kt
│   │   ├── FinancialTrackingScreen.kt
│   │   ├── UnitDetailSheet.kt
│   │   ├── PeriodHistorySheet.kt
│   │   ├── BankSmsSheet.kt
│   │   ├── RecordPaymentSheet.kt
│   │   ├── SelectiveBackupSheet.kt
│   │   ├── LocalNetworkSyncSheet.kt
│   │   ├── PdfReportScreen.kt
│   │   ├── SettingsScreen.kt
│   │   └── ActivityLogSheet.kt
│   └── theme/
│       ├── Color.kt
│       ├── Theme.kt
│       └── Type.kt
│
├── utils/
│   ├── BackupRestoreManager.kt
│   ├── BankSmsParser.kt
│   ├── BiometricHelper.kt
│   ├── ImageUtils.kt
│   ├── JalaliCalendar.kt
│   ├── LocalNetworkServerManager.kt
│   ├── PersianUtils.kt
│   ├── SmsReceiver.kt
│   └── ZipUtils.kt
│
├── viewmodel/
│   └── BuildingViewModel.kt
│
└── widget/
    ├── BuildingSummaryWidgetProvider.kt
    └── UnitsQuickGlanceWidgetProvider.kt
```

The project uses a ViewModel + Repository + Room approach, while keeping calculation, PDF, backup, SMS, network-transfer, and widget concerns in dedicated modules.

---

## 🎨 UI / Design

The interface is designed specifically for Persian/RTL workflows and follows a premium, modern visual direction inspired by contemporary iOS/VisionOS aesthetics while remaining a native Android application.

Design characteristics include:

- Large typography
- Rounded surfaces
- Glassmorphism-inspired components
- Light/dark theme support
- Persian RTL layout
- Material 3 foundations
- Bottom-sheet based editing flows
- Dedicated dashboard and analytics surfaces
- Custom Persian typography

The shared UI primitives are concentrated in `GlassmorphicComponents.kt` and the Compose theme package.

---

## 🧰 Tech Stack

| Layer | Technology |
|---|---|
| Platform | Android |
| Language | Kotlin 2.2.10 |
| UI | Jetpack Compose + Material 3 |
| Architecture | ViewModel + Repository |
| Local Database | Room 2.7.0 |
| Async | Kotlin Coroutines |
| Images | Coil |
| Biometrics | AndroidX Biometric |
| PDF | Custom Kotlin PDF generation layer |
| Serialization | Moshi + JSON |
| Networking | OkHttp / Retrofit (used by optional integrations) |
| SMS | Android BroadcastReceiver + local parser |
| Widgets | Android AppWidget framework |
| Local transfer | Local network server/client workflow |
| Testing | JUnit, AndroidX Test, Robolectric, Roborazzi |
| Build | Gradle Kotlin DSL |

The application targets Android API 36 and supports devices from API 24 onward according to the current Gradle configuration.

---

## 📋 Requirements

For development:

- Android Studio
- JDK 11-compatible toolchain
- Android SDK configured for the project's compile/target SDK
- A physical Android device or emulator

The current module configuration specifies:

```text
minSdk    = 24
compileSdk = 36.1
 targetSdk = 36
```

---

## 🛠️ Run locally

1. Clone the repository:

```bash
git clone https://github.com/Ali-Mars/Building-charging-management.git
cd Building-charging-management
```

2. Open the project in Android Studio.

3. Allow Gradle to sync and install the required SDK components.

4. For the **core local-only application**, no custom backend is required.

5. If you want to use the optional Gemini integration, configure the required API key through the project's secrets mechanism and keep that key out of Git.

6. Select a device/emulator and run the `app` configuration.

> Never commit `.env`, API keys, keystores, passwords, or signing credentials to the repository.

---

## 🏗️ Build a release APK

The project contains a dedicated `release` signing configuration driven by environment variables.

Before building a release, configure:

```text
KEYSTORE_PATH
STORE_PASSWORD
KEY_PASSWORD
```

The release key alias currently used by the Gradle configuration is:

```text
upload
```

Then build:

### Windows

```powershell
.\gradlew.bat assembleRelease
```

### macOS / Linux

```bash
./gradlew assembleRelease
```

The generated APK is normally located under:

```text
app/build/outputs/apk/release/app-release.apk
```

For distribution, rename the final artifact to a product/version-oriented name such as:

```text
BuildingChargeManager-v1.0.0.apk
```

---

## 🧪 Testing

The repository includes unit and Android tests, including dedicated tests around the calculation engine.

Run unit tests with:

```bash
./gradlew test
```

On Windows:

```powershell
.\gradlew.bat test
```

For a release candidate, also test manually:

- Charge calculation under every division rule
- Occupied/vacant units
- Admin-unit exemptions
- Previous debt/credit
- Multiple payments in one period
- Overpayment and future credit
- Persian RTL PDF output
- Receipt attachment and restore
- Selective backup/restore
- SMS parsing
- Biometric lock
- Widgets
- Local-network transfer
- Rotation/process recreation
- Dark/light mode

---

## 🔒 Permissions

The current manifest requests permissions for features that require them:

| Permission | Purpose |
|---|---|
| `INTERNET` | Optional network/AI integrations and local-network workflows |
| `ACCESS_WIFI_STATE` | Local-network/device synchronization |
| `ACCESS_NETWORK_STATE` | Network state checks |
| `USE_BIOMETRIC` | Biometric app lock |
| `READ_SMS` | Reading bank transaction messages |
| `RECEIVE_SMS` | Processing incoming bank SMS notifications |
| `POST_NOTIFICATIONS` | Local notifications |

The application should explain sensitive permissions to users clearly before requesting them.

---

## ⚠️ Security & privacy considerations

This repository contains functionality for financial records and bank SMS processing. Treat the application data as sensitive.

Before public distribution, verify that:

- No real API keys are committed
- No signing keys are committed
- No real personal phone numbers/card numbers are used as production defaults
- Example/demo financial data is clearly marked as sample data
- Backup archives are handled as sensitive files
- AI requests, when enabled, do not accidentally transmit private building information without explicit user awareness

The current source contains example/default financial values in backup parsing and initial settings. These should be replaced with neutral placeholders before a public production release.

---

## 🗺️ Roadmap

Potential future improvements include:

- 🔔 More advanced local notification rules
- 📱 Additional interactive widgets
- 📎 General document attachments for all building records
- 📈 Deeper multi-period analytics
- 🏢 Multi-building management
- 🛠️ Maintenance and equipment scheduling
- 🚗 Parking management
- 👤 Owner/tenant profiles
- 🧾 Advanced unit statements
- 🔄 More robust device-to-device migration
- 🔐 Stronger backup encryption
- 🤖 Optional offline intelligence / rule-based recommendations

The project intentionally keeps the core architecture local-first and does not require a custom cloud backend.

---

## 🤝 Contributing

Contributions, bug reports, UI suggestions, and architecture improvements are welcome.

When opening an issue, include:

1. Android version
2. Device model
3. App version
4. Steps to reproduce
5. Expected behavior
6. Actual behavior
7. Screenshots/logs when relevant

Please **never attach real bank SMS messages, real card numbers, personal phone numbers, or private building records** to public issues.

---

## 📦 Project status

**Current status:** Active development / release candidate preparation.

The repository is currently a single-commit public project and contains the full Android application source, tests, resources, embedded Persian font, widgets, local database layer, calculation engine, PDF generator, backup/restore utilities, and local-network synchronization components.

---

## 👨‍💻 Author

**Ali-Mars**

GitHub: [@Ali-Mars](https://github.com/Ali-Mars)

Repository: [Building-charging-management](https://github.com/Ali-Mars/Building-charging-management)

---

## 📄 License

No explicit open-source license file is currently present in the repository.

Until a `LICENSE` file is added, the source should **not** be assumed to be freely reusable, modified, or redistributed under an open-source license.

---

<div align="center">

### 🏢 From spreadsheet-based building management to a dedicated Android application.

**Built for real-world building management. Designed for Persian users. Engineered to work locally.**

</div>
