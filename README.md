# 🐝 ShopiBag 6.3.4

**Kleine Biene. Große Ordnung.**

Vollständiger Quellcode der Android-App. ShopiBag verbindet Einkaufslisten,
Kundenkarten, Gutscheine und einen verschlüsselten Passwort-Tresor. Die App
läuft lokal mit React in einer Android-WebView (Capacitor 7) und verwendet
native Java-Schnittstellen für Bluetooth, Hintergrundabgleich, Dateispeicherung
die Android-Zurück-Taste und den Android-Autofill-Dienst. Kein Benutzerkonto, kein eigener Server, keine
Cloud-Datenbank. GitHub Pages dient ausschließlich als APK-Downloadseite.

## Funktionen

- Bevorzugter Browser unter Einstellungen: Android-Standardbrowser, Google Chrome, Samsung Internet oder jedes Mal nachfragen. Gilt für Links aus dem Tresor und Kundenkarten, ohne Android-Standardeinstellungen zu verändern.

- In der Einkaufsliste markiert ein Rahmen in der gewählten App-Farbe Produkte, die im lokalen Katalog fehlen. Lange drücken: Menge/Notizen bearbeiten oder fehlende bzw. abweichende Produktdaten unverändert in den Katalog übernehmen. Die eigentliche Produktbearbeitung erfolgt nur im Katalog.

- Katalogbearbeitung: bestehende Produkte antippen, Name, Kategorie und Symbol ändern oder nach Bestätigung aus dem Katalog löschen. Änderungen werden an gleichnamigen aktiven Listeneinträgen übernommen; Vorlagen bleiben unverändert.

- Produktkatalog mit durchgehendem Seitenscrollen, fixierter Suche und jederzeit erreichbarem Auswahl-Button.

- Einkaufslisten, 409 Katalogprodukte und 97 lokal enthaltene SVG-Produkticons,
  Vorlagen, Suche, Filter, Mengen, Notizen und Abhaken.
- Übertragene Produktkategorie und Symbol sind direkt in der Einkaufsliste
  sichtbar. Per langem Drücken lassen sich die Listendaten in den lokalen
  Produktkatalog übernehmen oder ein vorhandener Katalogeintrag aktualisieren.
  Änderungen am Katalog und anderen Listen bleiben ansonsten lokal.
- Kundenkarten, Coupons, Gutscheine, Bilder, QR-Codes, Kategorien, Favoriten,
  Mehrfachauswahl und Kartenexport/-import.
- Mehrere getrennte Passwort-Tresore mit jeweils eigenem Master-Passwort, verschlüsselter Speicherung,
  optionaler Kartenverknüpfung und verschlüsselter Sicherung.
- Android-Autofill-Dienst (Android 9+, einmalige Systemfreigabe): exakter HTTPS-Domain-Abgleich
  in überprüften Browsern, Master-Passwort oder optional starke Biometrie
  über Android Keystore. Anleitung und Grenzen: [AUTOFILL.md](AUTOFILL.md).
- Automatischer bidirektionaler Bluetooth-Abgleich einer ausdrücklich ausgewählten
  gemeinsamen Einkaufsliste mit einem gekoppelten Gerät. Kein manuelles Senden
  oder Empfangen. Nativer Vordergrunddienst mit sichtbarer Benachrichtigung
  und Pausenfunktion; auch bei minimierter App bzw. gesperrtem Bildschirm,
  soweit Android und die Geräte-Energiesparfunktionen dies zulassen.
- Native Android-Zurück-Taste und Zurück-Geste: Dialoge, Karten-Scan, Katalog,
  Einkaufslisten-Unteransichten, Einstellungen (Rückkehr zum vorherigen Bereich)
  und Tresorformulare. Am Hauptbildschirm wird die App in den Hintergrund gelegt.

## Projektstruktur

```text
.github/workflows/shopibag-android.yml   APK-Build und Veröffentlichung
src/                                     React, CSS, Modelle, Bluetooth-UI
public/                                  App-HTML, Bilder, Icons, Rechtstexte
native-android/                          eigener nativer Java-Code
scripts/                                 Build und Erzeugung des Android-Projekts
download/index.html                      öffentliche APK-Downloadseite
tests/                                   automatisierte Regressionstests
capacitor.config.json                    Android-Paket und WebView-Einstellungen
package.json                             Abhängigkeiten und Build-Befehle
```

Dieses Repository ist eigenständig: Kein alter Git-Commit und kein Patch aus
Version 5.4 oder 6.0 werden beim Build benötigt. `android/` wird aus der
Capacitor-Vorlage generiert; alle eigenen nativen Quellen sind enthalten.
`node_modules/`, SDK, Gradle-Cache und gebaute APK sind keine Quellcodedateien
und nicht Teil dieses ZIP. npm und Gradle beziehen ihre Abhängigkeiten beim Build.

## GitHub-Update

1. Bestehendes Repository sichern (z.B. einen Backup-Branch erstellen). Das ZIP
   entpacken und den **Inhalt** in die Wurzel des bestehenden Repositories kopieren.
   `package.json`, `src/` und `.github/` müssen direkt dort liegen. Die alten
   Patch-Dateien `apply-android.mjs`, `upgrade-*.mjs`, `templates/`, `sync-v61/`
   sowie alte PWA-Deploy-Workflows werden nicht mehr benötigt. Entfernen, wenn
   noch vorhanden. Keine alten Workflow-Dateien in `.github/workflows/` behalten.
2. Änderungen committen und nach `main` pushen. GitHub Pages weiterhin auf
   **GitHub Actions** eingestellt lassen.
3. Actions → ShopiBag Android → Run workflow. Ohne `publish` wird eine
   debug-signierte Test-APK erzeugt. Die Webseite bleibt unverändert.
4. Erst nach erfolgreichem Build und Gerätetest erneut mit `publish` starten.
   Der Workflow baut und signiert die Release-APK und veröffentlicht
   `ShopiBag.apk` plus Downloadseite unter https://dellansy.github.io/shopibag/ .

Die Paket-ID `de.shopibag.app` bleibt gleich. Version 6.3.4, versionCode 60304.
Die vier bestehenden GitHub Actions Repository Secrets bleiben unverändert:
`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`,
`ANDROID_KEY_PASSWORD`. Den vorhandenen privaten Signaturschlüssel behalten;
niemals in den Quellcode, in ein ZIP oder öffentlich ins Repository aufnehmen.
Eine mit dem gleichen Schlüssel signierte Version kann normalerweise direkt
über die bestehende Release-App installiert werden. Eine debug-signierte APK
kann nicht über eine anders signierte Release-App installiert werden.

## Lokal bauen

Voraussetzungen: Node.js 22, JDK 21, Android SDK 35 mit Build Tools 35.0.0.

```sh
npm install
npm test
npm run android:prepare
cd android
./gradlew assembleDebug
```

Unter Windows `gradlew.bat assembleDebug`. Ergebnis:
`android/app/build/outputs/apk/debug/app-debug.apk`.

## Bluetooth und Gerätetest

Einrichtung auf beiden Geräten und Grenzen siehe [SYNC-6.1.md](SYNC-6.1.md).
Die einmalige Rollenwahl (Liste bereitstellen / mit gemeinsamer Liste verbinden)
ist nur für die Einrichtung erforderlich. Danach können beide Seiten die Liste
bearbeiten. Andere Listen, Karten, Tresor, Produktkatalog und Vorlagen werden
nicht übertragen. Der Dienst kann durch Android beendet werden; nach Neustart
oder erzwungenem Stopp die App erneut öffnen. Der Dienst kann Akku verbrauchen.

Vor einem Update die bisherigen Karten, Listen und Tresordaten sichern. Der
Kartenexport schließt separat eingegebene Codes/PINs und Zugangsdaten bewusst
aus; fehlende Daten separat sichern. PWA und native App haben getrennte Speicher.
Eine automatische PWA-Datenmigration ist nicht enthalten. Die Android-Version
nutzt denselben Paketnamen und lokalen Speicher wie die signierte Version 6.0.
Native Dateifreigabe und Import, Kamera/QR, Tresor, Navigation und Bluetooth auf
Samsung/Xiaomi testen. Auf dem Hauptbildschirm muss die Bluetooth-Benachrichtigung
beim Zurückgehen erhalten bleiben, sofern der Dienst aktiv ist.

## Tresor und Autofill ab 6.2.2

Nach einmaliger biometrischer Einrichtung erscheint direkt am gesperrten Tresor der
Button „Mit Fingerabdruck entsperren“. Das Master-Passwort bleibt als Alternative.
Ist ShopiBag in Android als Autofill-Dienst ausgewählt, bleibt dieser Dienst automatisch
verfügbar; in der App erscheint nur der Status „Autofill aktiv“. Bei Abwahl im System
ist die einmalige Systemauswahl erneut erforderlich. Der Tresor sperrt weiterhin beim
Verlassen und nach Inaktivität.

## Prüfstatus dieses Quellcode-ZIP

Die Version 6.3.4 basiert auf dem vollständigen Quellcode 6.3.3 und benennt die Überschrift der Produktauswahl in „Produktkatalog“ um. Lokale Tests prüfen
auch den PDF-Import mit mehreren Listen, Sonderzeichen, fehlerhaften Dateien und
Zusammenführung anhand der bisherigen Listen-IDs. 79 lokale Tests erfolgreich;
PDF-Export und Rückimport von zwei Listen in Chromium praktisch geprüft. Der Android-APK-Build und der praktische
WhatsApp-Teiledialog auf einem Gerät sind noch nicht geprüft. Keine unabhängige
Sicherheitsprüfung durchgeführt. Vor dem Update wichtige Daten sichern.

Lizenz und Drittanbieterhinweise: `LICENSE`, `THIRD_PARTY_NOTICES.md` sowie die
Rechtstexte in `public/`. npm und Gradle laden Drittanbieterabhängigkeiten separat.

### Bluetooth-Verbindung entfernen (6.1.7)

Beim Entfernen der Verbindung verschwindet die empfangene Liste auf dem beitretenden Gerät. Auf dem bereitstellenden Gerät bleibt die ursprüngliche Liste erhalten. Pausieren und vorübergehende Funkunterbrechungen behalten die Liste; andere Einkaufslisten und der Katalog bleiben unberührt. Nicht abgeglichene Änderungen in der entfernten Kopie gehen verloren.

### Tresor-Menü (6.2.5)

Nach dem Entsperren: ⋮ oben rechts → Automatisch ausfüllen oder Tresor-Sicherung. Ab 6.2.7 öffnen sich die Bereiche als Pop-ups; bei Sperre werden Menü und Einstellungen ausgeblendet. Autofill bleibt als Android-Dienst unabhängig von der Oberfläche aktiv. Seit 6.3.0 erscheint im gesperrten Tresor ein eigenes Menü zum Erstellen und Importieren eines neuen Tresors; bestehende Tresore werden nicht überschrieben. Export ausschließlich im entsperrten Tresor.

### Katalog-Plus (6.2.6)

Beim Übernehmen eines unbekannten Einkaufslistenprodukts erscheint nur das Pluszeichen. Die farbliche Markierung, die Übernahme und die übrigen Aktionen bleiben unverändert.

### Tresor-Oberfläche (6.2.7)

Kompakte Zugangskarten mit Suche nach Name, Webseite, Benutzername und verknüpfter Karte. Antippen öffnet die Details mit maskiertem Passwort, Kopieren und Webseitenaufruf. Das seitliche ⋮ bietet Zugang ansehen, Webseite öffnen (falls vorhanden), Bearbeiten und Löschen. Das globale ⋮ öffnet Profil / Fingerabdruck, Autofill, Tresor-Sicherung und Jetzt sperren. Alle Dialoge schließen beim Sperren. Kein neuer Browser und keine Änderung am nativen Autofill.

### Passwortfelder und Generator (6.2.8)

Master-Passwort, Wiederholung, Sicherungs-Passwörter und Zugangseditor sind standardmäßig maskiert. Über das Auge können sie vorübergehend sichtbar gemacht werden. Der native Master-Dialog bietet ebenfalls eine Anzeigeoption. Im Zugangseditor erzeugt „Passwort generieren“ lokal ein zufälliges Passwort aus 20 Zeichen (Groß-/Kleinbuchstaben, Zahlen und Sonderzeichen), ohne bestehende Werte ungefragt zu ersetzen. Erst Speichern übernimmt es verschlüsselt in den Tresor; kein Passwort wird auf einer Webseite geändert. Beim Sperren werden Eingaben und Sichtbarkeit zurückgesetzt.

### Mehrere Tresore (6.3.0)

- Der bisherige Tresor wird beim ersten Öffnen nach dem Update als „Privat“ registriert. Die vorhandene verschlüsselte Datei, das Master-Passwort und die bisherige biometrische Einrichtung bleiben erhalten.
- Gesperrt: „Tresor auswählen“ und ⋮ → Neuen Tresor erstellen / Tresor-Sicherung importieren. Ein neuer oder importierter Tresor startet gesperrt. Jeder Name muss eindeutig sein.
- Entsperrt: nur der ausgewählte Tresor, kein Wechsel, kein Import, keine Neuerstellung. ⋮ → Profil / Fingerabdruck, Automatisch ausfüllen, Tresor-Sicherung (nur Export), Jetzt sperren. Zum Wechsel erst sperren.
- Import prüft das Master-Passwort der Sicherung und legt einen neuen Tresor an. Andere Tresore bleiben unverändert. Exportdateien enthalten nur den geöffneten Tresor; der Name erscheint im Dateinamen.
- Autofill verwendet nur den zuletzt ausgewählten Tresor und erfordert weiterhin Freigabe. Biometrie pro Tresor einrichten; die biometrische Einrichtung ist nicht Teil einer Sicherung. Tresornamen und Auswahl sind lokale, unverschlüsselte Verwaltungsdaten, keine Zugangsdaten.
- Vor dem Update unbedingt verschlüsselte Sicherung erstellen. Kein Downgrade auf die Ein-Tresor-Version mit mehreren Tresoren, da diese die neuen Tresore nicht kennt. Auf einem Testgerät Migration, zwei unterschiedliche Master-Passwörter, getrennte Biometrie, Wechsel, Import, Export und Autofill mit fiktiven Daten prüfen.

### Tresor-Kategorien (6.3.1)

Nach dem Entsperren erscheinen dieselben horizontalen Filter-Chips wie in der Tasche. Suche und Filter wirken gemeinsam. Unter ⋮ → Kategorien verwalten können Kategorien erstellt, umbenannt, im Filter ausgeblendet oder (wenn unbenutzt) gelöscht werden. Beim Erstellen/Bearbeiten eines Zugangs ist die Kategorie optional, auch eigene Kategorien sind dort anlegbar. Alte Zugänge bleiben erhalten und erscheinen unter „Ohne Kategorie“. Kategorien und Sichtbarkeit sind pro Tresor verschlüsselt gespeichert und Bestandteil seiner Sicherung.

Sicherungen aus älteren Versionen sind weiterhin importierbar. Der neue verschlüsselte Inhalt (Schema 2) wird beim nächsten Speichern erzeugt; ältere App-Versionen können diese neuen Sicherungen nicht öffnen. Vor dem Update eine separate alte Sicherung aufbewahren. Die native Autofill-Entschlüsselung unterstützt beide Inhaltsformate; die Domain- und Authentifizierungslogik bleibt unverändert. Android-Build und Gerätetest stehen aus.

### Einkaufslisten exportieren und importieren (6.3.3)

Einkauf → ⋮ → Einkaufslisten exportieren: Listen suchen, einzeln oder alle auswählen.
PDF erstellen oder JSON-Sicherung erstellen, danach über WhatsApp/andere Apps teilen
oder Datei speichern. PDF ist eine lesbare A4-Druckansicht mit Mengen, Notizen und
Häkchen und eingebetteter JSON-Sicherung. Beide Formate enthalten die vollständigen
ausgewählten Listendaten, einschließlich interner Löschmarkierungen; keine Karten
oder Tresordaten. Einkauf → ⋮ → Einkaufslisten importieren (PDF / JSON) akzeptiert
einzelne oder mehrere Listen. Bestehende Listen-IDs werden wie zuvor zusammengeführt.
PDFs aus 6.3.2 waren reine Druckansichten und müssen neu exportiert werden.
Nur unveränderte ShopiBag-Einkaufslisten-PDFs ab 6.3.3 werden unterstützt.
Keine Texterkennung für fremde PDFs oder Scans.
Text teilen bleibt unverändert. PDF maximal 20 MiB / 100 Seiten, JSON maximal 5 MB
und 100 Listen; bei größeren Exporten kleinere Gruppen wählen. Der Android-Teiledialog
verwendet einen privaten, begrenzten Cache-Pfad und temporäre Lesezugriffe.
