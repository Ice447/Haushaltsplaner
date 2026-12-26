# Haushaltsplaner

Eine schlanke, **offline-first Android-App** zur Verwaltung von Einnahmen, Ausgaben, Fixkosten und Tankdaten – im modernen **Google Material 3 / Material You** Design.

![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)

## Features

- **Anpassbare Übersicht:** Monatssaldo, Monatsbudget, Kategorie-Diagramm, 6-Monats-Verlauf, Sparquote & Tagesschnitt, anstehende Fixkosten und größte Ausgaben – frei ein-/ausblendbar und sortierbar.
- **Schnelleingabe:** Von der unteren Leiste oder dem `+`-Button nach oben wischen – das Betragsfeld und die Tastatur öffnen sich sofort.
- **Buchungen & Fixkosten:** Suche, Filter und automatische wiederkehrende Buchungen (monatlich, wöchentlich, vierteljährlich, halbjährlich, jährlich oder benutzerdefiniert).
- **Tanken & Fahrzeug:** Eigene Tank-Kategorie mit Kraftstofftyp, Menge, Kilometerstand und Volltankung – inklusive **Ø Verbrauch/100 km**, **Kosten/100 km** und Verlaufsgraph.
- **Backup & Export:** Lokales JSON-Backup, Excel-/LibreOffice-kompatibler CSV-Export und **WebDAV-Backup** für Self-Hosted Server (OpenCloud, Nextcloud, ownCloud u. a.) mit Android-Keystore-Verschlüsselung.
- **Material You & Einstellungen:** Dynamische Farben (Android 12+), 6 Farbpaletten, AMOLED-Dunkelmodus, Währungen (`EUR`, `CHF`, `USD`, `GBP`), Kompaktansicht, Tagessummen und einstellbare Animationsgeschwindigkeit.

## WebDAV mit OpenCloud

1. In OpenCloud unter **Konto → Einstellungen** die Option **„WebDAV-Informationen anzeigen“** aktivieren und die Space-URL kopieren (z. B. `https://cloud.example.com/remote.php/dav/spaces/<SPACE-ID>/`).
2. Unter **Einstellungen → App-Tokens** ein neues App-Token erstellen.
3. In der App unter **Mehr → Backup, WebDAV & Export** die URL, den Benutzernamen und das App-Token als Passwort eintragen.

## Build & Tests

Voraussetzung: **Android Studio** oder **JDK 17** mit Android SDK.

```bash
git clone https://github.com/Ice447/Haushaltsplaner.git
cd Haushaltsplaner

# Debug-APK bauen
./gradlew assembleDebug

# Unit-Tests ausführen
./gradlew testDebugUnitTest
```

## Tech-Stack

- **UI:** Kotlin, Jetpack Compose, Material 3, Navigation Compose
- **Daten & Logik:** Room, Kotlin Coroutines / Flow, Kotlinx Serialization
- **Netzwerk:** OkHttp (WebDAV)

## KI-Hinweis

Diese App sowie diese README wurden mit Unterstützung von KI entwickelt. Trotz automatisierter Builds und Unit-Tests sollte der Code vor dem Einsatz für kritische Finanzdaten eigenständig geprüft und getestet werden. Für eventuelle Fehler oder Datenverluste wird keine Haftung übernommen – bitte regelmäßig Backups anlegen.
