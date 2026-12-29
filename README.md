# Haushaltsplaner

Eine schlanke, **offline-first Android-App** zur einfachen Verwaltung deiner persönlichen Finanzen im modernen **Material 3 / Material You** Design.

[![Release](https://img.shields.io/github/v/release/Ice447/Haushaltsplaner?label=Release)](https://github.com/Ice447/Haushaltsplaner/releases)
![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Compose-7F52FF?logo=kotlin&logoColor=white)

> [!NOTE]
> **KI-Hinweis:** Diese App sowie diese README wurden mit Unterstützung von KI erstellt. Trotz Builds und Tests sollte der Code vor dem Einsatz für wichtige Finanzdaten eigenständig geprüft werden. Die Nutzung erfolgt ohne Gewähr – für eventuelle Fehler oder Datenverluste wird keine Haftung übernommen, bitte regelmäßig Backups anlegen.

## Features

- **Übersicht & Budgets:** Monatlicher Überblick über Einnahmen, Ausgaben, Budgets und anpassbare Karten.
- **Schnelle Erfassung:** Einnahmen und Ausgaben in Sekunden eintragen – inkl. Suche, Filtern und Kategorien.
- **Fixkosten:** Automatische Verwaltung wiederkehrender Buchungen.
- **Statistiken & Fahrzeugkosten:** Auswertungen, Trends sowie Verbrauchs- und Kilometerübersicht fürs Auto.
- **Backup & Export:** Lokale Backups, CSV-Export sowie Cloud-Backup über WebDAV (z. B. OpenCloud, Nextcloud).
- **Modernes Design:** Material 3 / Material You mit Hell-, Dunkel- und Farboptionen, komplett offline nutzbar.

## Download / Releases

Die aktuelle APK findest du auf der [GitHub Releases](https://github.com/Ice447/Haushaltsplaner/releases)-Seite.

1. Aktuelle `.apk`-Datei herunterladen.
2. Auf dem Android-Gerät öffnen und ggf. **„Installation aus unbekannten Quellen“** erlauben.

## Selbst bauen

Voraussetzung: **Android Studio** oder **JDK 17** mit Android SDK.

```bash
git clone https://github.com/Ice447/Haushaltsplaner.git
cd Haushaltsplaner
./gradlew assembleDebug
```
