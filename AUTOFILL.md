# ShopiBag 6.2.0 – Automatisches Ausfüllen

## Einrichten

1. Vor dem Update eine verschlüsselte Tresor-Sicherung erstellen. Nicht deinstallieren,
   wenn die App mit demselben Signaturschlüssel aktualisiert werden kann.
2. ShopiBag öffnen, zum **Tresor** wechseln. Der vorhandene verschlüsselte Tresor wird
   einmalig in den nativen privaten Speicher übernommen; das Master-Passwort bleibt gleich.
3. Unter **Automatisch ausfüllen** → **ShopiBag als Autofill-Dienst aktivieren** die
   Android-Systemauswahl bestätigen. Alternativ Android-Einstellungen → Passwörter /
   automatisch ausfüllen → bevorzugter Dienst. Android 9+ und ein Gerät mit Autofill-Unterstützung.
4. Optional **Fingerabdruck einrichten / verwalten** wählen, Master-Passwort eingeben,
   dann den Android-Biometrie-Dialog bestätigen. Nur starke Biometrie (z.B. Fingerabdruck
   bei geeignetem Sensor), kein unsicherer eigener PIN-Ersatz. Master-Passwort bleibt verfügbar.
5. In Chrome gegebenenfalls Einstellungen → Autofill-Dienste → **Autofill mit einem
   anderen Dienst** aktivieren und Chrome neu starten. Andere Browser können entsprechende
   Einstellungen erfordern.
6. Einen Zugang mit der exakten HTTPS-Anmelde-URL speichern, z.B.
   `https://www.example.org/login`. Webseite öffnen, Anmeldefeld antippen, ShopiBag wählen,
   mit Master-Passwort oder eingerichteter Biometrie entsperren, den Zugang auswählen.
   Android füllt die passenden Felder. Die Anmeldung selbst bleibt deine Entscheidung.

Der Vorschlag erscheint vor der Entsperrung ohne Kontonamen oder Passwörter. Erst dann
sucht ShopiBag im Tresor nach der passenden Domain. Kein Eintrag wird übertragen,
wenn die Zuordnung nicht passt.

## Sicherheitsgrenzen / Implementierung

- Unterstützte Browser-Paketnamen mit fest eingebauten Release-Signaturprüfsummen:
  Chrome Stable, Firefox Stable, Brave Stable, Edge Stable und Samsung Internet Stable.
  Quelle: https://www.gstatic.com/gpm-passkeys-privileged-apps/apps.json (17.12.2026).
  Die tatsächliche Form-Unterstützung der einzelnen Browser muss auf Geräten geprüft
  werden. Nicht passende Zertifikate, unbekannte Apps oder Browser, fehlendes HTTPS-Schema,
  unklare oder mehrdeutige Felder werden nicht ausgefüllt. Keine native App-Zuordnung
  per bloßer Behauptung einer Web-Domain. Keine Unterstützung für Passkeys oder Auto-Save.
- Nur exakt übereinstimmende HTTPS-Hostnamen. `example.org`, `www.example.org` und
  `login.example.org` sind verschieden; die gespeicherte URL muss zur tatsächlichen
  Anmeldedomain passen. Android liefert nicht zwingend einen vollständigen URL-Pfad
  oder Port; ShopiBag prüft den vom Browser gemeldeten Host und das HTTPS-Schema,
  speichert nur den Standard-HTTPS-Port als unterstützten Zieltyp. Kein HTTP-Autofill.
- Privater, nicht exportierter Authentifizierungsbildschirm, kurzlebige Einmal-Anfrage,
  Abbruch beim Verlassen und nach zwei Minuten. Android 12+ erhält ein flüchtiges Dataset,
  sodass das System die authentifizierten Vorschlagswerte nicht weiter im Autofill-Cache
  aufbewahren soll. Bei Android 9–11 kann Android im selben Formular-Kontext bereits
  freigegebene Werte zwischenspeichern. Das Formular und der Browser sehen die eingefügten Werte.
- WebCrypto-Vault bleibt AES-256-GCM mit PBKDF2-HMAC-SHA256 (600000 Durchläufe).
  Nativer privater Speicher ist nach Migration maßgeblich; Schreibvorgänge atomar mit
  Prüfung der erwarteten Vorgängerversion. Nur die verschlüsselte Datei wird zwischen
  lokaler WebView und nativer Schnittstelle ausgetauscht. Keine Speicherung im Klartext,
  keine Server-Kommunikation. Java entsperrt die kompatible Datei nur im Auth-Dialog.
- Optionaler biometrischer Keystore: nur verschlüsselte Kopie des abgeleiteten AES-Schlüssels;
  per-operation crypto authentication, starke Biometrie, Invalidierung bei Änderung der
  biometrischen Registrierung. Keine Speicherung des Master-Passworts. Bei Problemen
  Master-Passwort verwenden und Biometrie erneut einrichten. Die Keystore-Kopie gehört
  nicht zur exportierten Tresor-Sicherung; nach Wiederherstellung ggf. neu einrichten.
- Abschalten: Android-Autofill-Dienst abwählen. Unter **Fingerabdruck einrichten / verwalten**
  kann der biometrische Schlüssel gelöscht werden, ohne den Tresor zu löschen.
- Die bestehende Einkaufslisten-Synchronisation überträgt keine Tresordaten.

Android-Dokumentation: https://developer.android.com/identity/autofill/autofill-services
und https://developer.android.com/reference/android/service/autofill/AutofillService .

## Tests vor Freigabe (nur fiktive Zugangsdaten)

- Signiertes Update über bisherige App; Tresor-Sicherung vorher erstellen. Bestehende
  Daten, Master-Passwort und Export/Import prüfen.
- Chrome (aktuelle Version, Drittanbieter-Autofill aktiviert): HTTPS-Login mit Testzugang,
  sowohl beide Felder gemeinsam als auch getrennte Login-Schritte testen. Falsche Domain,
  HTTP, Subdomain, fremde App, Mehrfachfelder und Abbrechen dürfen keine Werte freigeben.
- Falsches Master-Passwort, biometrischer Abbruch, geänderte Biometrie und Deaktivierung testen.
- Zugang ändern/löschen, App sperren/neu starten; keine veralteten Zugangsdaten anbieten.
- Weiterhin Karten, Bluetooth-Synchronisation, Katalog, Einkaufslisten und Zurück-Taste testen.

44 lokale automatisierte Tests bestanden, inkl. Java/WebCrypto-Interoperabilität mit
Unicode-Master-Passwort, falsches Passwort, manipulierte Daten, Host-Matching und
verschlüsselte Migration. Android SDK und Gerät sind in der Entwicklungsumgebung
nicht vorhanden; der vollständige APK-Build und die realen Android-Tests stehen aus.
Keine unabhängige Sicherheitsprüfung. Zunächst mit Testdaten ausprobieren.
