# Haushaltsplaner

[![Release](https://img.shields.io/github/v/release/Ice447/Haushaltsplaner?label=Release)](https://github.com/Ice447/Haushaltsplaner/releases)
![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Compose-7F52FF?logo=kotlin&logoColor=white)
[![License](https://img.shields.io/badge/License-GPL--3.0%2B-7f52ff)](LICENSE)

A lightweight, offline-first Android budget and expense tracker built with Material 3 / Material You.

> [!NOTE]
> **AI Disclaimer:** This app and its documentation were created with the assistance of AI. It is provided **as-is** without warranty. Please review the code before relying on it for important financial data and keep regular backups.

---

## Features

- Overview dashboard with monthly income, expenses, budgets, and customizable cards
- Quick transaction entry with search, filters, and custom categories
- Recurring expenses and income management
- Statistics, spending trends, and vehicle fuel/mileage tracking
- Local JSON backups, CSV export, and optional WebDAV cloud backup
- Material 3 / Material You design with light, dark, and dynamic color themes
- Completely offline-first — no account required

---

## Download & Install

1. Download the latest `.apk` from [GitHub Releases](https://github.com/Ice447/Haushaltsplaner/releases).
2. Open the file on your Android device and allow **Install unknown apps** if prompted.

---

## Build from Source

Requires **Android Studio** or **JDK 17** with the Android SDK.

```bash
git clone https://github.com/Ice447/Haushaltsplaner.git
cd Haushaltsplaner
./gradlew assembleDebug
```

---

## Notes

- **Offline-first:** All data stays on your device unless you explicitly configure WebDAV cloud backups.
- **WebDAV backups:** Compatible with services such as OpenCloud and Nextcloud, including optional automatic backups.

---

## License

Licensed under the [GNU General Public License v3.0 or later](LICENSE) (GPL-3.0-or-later).
