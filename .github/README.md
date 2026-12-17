# ShopiBag 6.0 – Android-Umstellung (Entwicklungsstand)

**Status:** Quellcode-Patch für den zuvor eingesehenen Stand 5.4.0, kein gebautes APK und noch kein auf zwei Android-Geräten getestetes Release. Die vollständige aktuelle Repository-Kopie war beim Erstellen nicht abrufbar. Ein fehlgeschlagener Vorabcheck verändert keine Dateien. Den Patch auf einem eigenen Branch anwenden. Das alte PWA-Release und vorhandene Daten bleiben bis zur bewusst ausgeführten Veröffentlichung erhalten. Nicht vor einem erfolgreichen Gerätetest veröffentlichen.

## Installation des Quellcode-Patches

1. Repository `Dellansy/shopibag` in der Version 5.4.0 auschecken, neuen Branch erstellen (`git switch -c android-v6`). Bei einer anderen Version nicht die Versionsprüfung entfernen; Patch entsprechend anpassen.
2. Den Ordner mit `apply-android.mjs` und `templates/` **neben** das Repository entpacken. Aus der Wurzel des Repositorys ausführen:

   ```sh
   node ../ShopiBag-Android-Umstellung/apply-android.mjs --dry-run
   node ../ShopiBag-Android-Umstellung/apply-android.mjs
   npm install
   npm test
   ```

3. Änderungen prüfen (`git status`, `git diff`), einschließlich entfernter Google-Dateien, deaktivierter alter Pages-Workflows und Datenschutzerklärung. Historische Drive-Modellhelfer verbleiben ohne aktive Netzwerkanbindung für alte Datenformat-Tests. `package-lock.json` durch `npm install` aktualisieren und committen. Falls alte UI-/PWA-Tests nach dem Umbau erwartungsgemäß fehlschlagen, auf das neue Verhalten umstellen, nicht ignorieren. Das Test-APK kann trotz alter Regressionstest-Fehler gebaut werden, die Veröffentlichung hingegen nicht.
4. Commit/Push und Pull Request erstellen. Die Datei `.github/workflows/shopibag-android.yml` muss im Standardbranch liegen, damit `workflow_dispatch` verfügbar ist. Unter Actions → ShopiBag Android → Run workflow (publish ausgeschaltet) das Test-APK bauen. Das Artifact ist für berechtigte GitHub-Nutzer verfügbar. Alternativ lokal mit Node 22, JDK 21, Android SDK 35: `npm run android:prepare`, dann `cd android` und `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`). Das Android-Projekt wird aus der Capacitor-Vorlage erzeugt; eigener Java-Code steht in `native-android/`. Capacitor 7 verwendet Android SDK 35; beim Test-Build die aktuellen aufgelösten 7.x-Versionen im Lockfile fixieren.

## Bluetooth bedienen

- Beide Geräte in den Android-Bluetooth-Einstellungen koppeln. Die App sucht nicht nach ungekoppelten Geräten und benötigt deshalb in diesem Entwurf keine Standortfreigabe. Unter Android 12+ wird `BLUETOOTH_CONNECT` bei Nutzung angefragt; ältere Versionen verwenden die normale Manifest-Berechtigung `BLUETOOTH`.
- Beide öffnen ShopiBag, Einkauf, Drei-Punkte-Menü, Bluetooth. Gekoppelte Geräte anzeigen und das jeweils andere Handy auswählen.
- Empfänger tippt zuerst „Liste empfangen“, Sender danach „Aktuelle Liste senden / abgleichen“. Empfänger bestätigt die angezeigte Liste. Bei derselben Listen-ID werden Produkte inklusive Änderungszeit, Löschmarkierungen und Akteur zusammengeführt und der zusammengeführte Stand wird an den Sender zurückgesendet. Bei erster Übertragung wird die Liste übernommen. Verschiedene Listen-IDs bleiben getrennt.
- Es wird nur die ausgewählte, validierte Einkaufsliste übertragen; kein Katalog, keine Vorlage, keine Kundenkarten, kein Tresor. Authentifizierter RFCOMM-Socket (kein unsicherer Socket), Nachrichtenlänge begrenzt auf 1 MiB, Verbindungszeitlimit ca. 90 Sekunden. Manuell abbrechbar. Es ist kein zusätzliches Anwendungsschlüsselsystem eingebaut; die Verbindung nutzt die Bluetooth-Sicherheit von Android und die explizite Geräteauswahl. Ein bereits gekoppeltes Gerät ist nicht automatisch ein Teilnehmer: beide Seiten müssen den Abgleich starten.
- Kein Hintergrunddienst, keine automatische Übertragung bei geschlossener App, keine Fernsynchronisation. Bei gleichzeitigen Änderungen desselben Produkts greift der bisherige Merge-Algorithmus (Zeitstempel und Tie-Break-Regel); stark unterschiedliche Geräteuhren können die Auflösung beeinflussen. Bei verlorenem Antwortpaket erneut abgleichen; lokaler Stand bleibt erhalten.

## Daten aus der PWA übernehmen

Android-App und bisherige PWA nutzen getrennte lokale Speicher. Es gibt keine automatische Migration. Vor der Umstellung auf jedem Gerät alle Einkaufslisten als JSON exportieren, Karten sichern und verschlüsselte Tresorsicherung erstellen. Prüfe, welche Felder der vorhandene Kartenexport tatsächlich enthält (insbesondere Code/QR-Daten) und sichere fehlende Daten separat. Katalog und Vorlagen haben möglicherweise keinen vollständigen Export. Die PWA nicht löschen und Browserdaten nicht zurücksetzen, bis alles kontrolliert ist. Die native App enthält einen Android-Speicherdialog für Blob-Exporte (bis 20 MiB). Systemfreigabe als PWA-Share-Target entfällt; direkte Dateifreigabe und Import müssen am Gerät geprüft werden. Der neue Speicherort ist unabhängig von der PWA.

## Testcheckliste vor Veröffentlichung

- Samsung und Xiaomi: App öffnen, Modulwahl, Navigation und Einstellungen; Bluetooth deaktiviert, Berechtigung verweigert, gekoppelte Geräte anzeigen; Empfang und Abgleich, verschiedene Listen-IDs, Änderungen auf beiden Geräten, Löschmarkierungen, Abbruch, außer Reichweite, erneuter Abgleich. Prüfen, ob beim Abgleich ausschließlich Einkaufslistendaten übertragen werden.
- Karten: Kamera/QR-Scan, Anzeige, Bildimport, PDF/JSON-Export und -Import, Menü/Zurück-Taste. Tresor: PIN/Passwort, verschlüsselte Sicherung, Wiederherstellung, Kopieren. Native WebView ist nicht identisch mit Chrome; insbesondere Kamera, Downloads, Teilen und Navigation müssen tatsächlich getestet werden. Die PWA-Systemfreigabe wird nicht automatisch zu einem Android-Intent-Empfänger. Ein natives Passwort-Autofill ist nicht Bestandteil dieses Patches.
- Offline, App-Neustart, Installation und Update. Test-APK aus GitHub Actions ist debug-signiert; der Schlüssel kann sich zwischen Läufen ändern, daher nicht als dauerhaftes Release verwenden.

## APK dauerhaft bereitstellen (erst nach Tests)

Die Android-App muss immer mit demselben privaten Schlüssel signiert werden. Kein Google-Konto nötig. Einmalig mit einem JDK einen Schlüssel erzeugen (Passwörter interaktiv eingeben):

```sh
keytool -genkeypair -v -keystore shopibag.jks -alias shopibag -keyalg RSA -keysize 3072 -validity 10000
```

Sichere eine Offline-Kopie der Keystore-Datei und der Passwörter. Niemals ins Repository oder den Chat hochladen. Für Linux/macOS kann man die Datei zur Übernahme in GitHub Secrets als Base64 kodieren: `base64 < shopibag.jks | tr -d '\n'`. Im Repository Settings → Secrets and variables → Actions vier Repository-Secrets anlegen: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`. Den Keystore niemals als öffentliches Artifact speichern. Die Signatur muss bei jedem Update dieselbe bleiben; die `versionCode` in `scripts/setup-android.mjs` pro Release erhöhen. Eine bereits installierte Debug-App kann nicht durch eine anders signierte Release-App aktualisiert werden: vor dem Wechsel Daten sichern, Debug-App deinstallieren, Release installieren, Daten importieren.

GitHub Pages unter Settings → Pages auf GitHub Actions stellen. Workflow „ShopiBag Android“ mit `publish` eingeschaltet starten. Er baut, signiert und prüft das APK und veröffentlicht die reine Android-Downloadseite inklusive Impressum/Datenschutz/Lizenz und `ShopiBag.apk`. Der Button lautet nur „Android-App herunterladen“. Der alte Pages-Deploy wird durch den Patch deaktiviert, aber die bisherige Website wird erst beim erfolgreichen neuen Deployment ersetzt. Alte bereits installierte PWAs können noch einen alten Service-Worker-Cache haben; erst nach Sicherung der Daten entfernen. Bei privatem Repository hängen öffentliche Pages-Verfügbarkeit und GitHub-Actions-Limits vom Tarif ab.

Paketname: `de.shopibag.app` (für diese erste Android-Version gewählt; vor der endgültigen Signierung bei Bedarf festlegen und danach nicht ändern). Version 6.0.0. Kein zusätzlicher Backend-Server.
