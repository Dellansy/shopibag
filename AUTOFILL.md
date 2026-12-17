# ShopiBag 6.3.4 – Automatisches Ausfüllen

## Einrichten

1. Vor dem Update eine verschlüsselte Tresor-Sicherung erstellen. Nicht deinstallieren,
   wenn die App mit demselben Signaturschlüssel aktualisiert werden kann.
2. ShopiBag öffnen, zum **Tresor** wechseln. Der vorhandene verschlüsselte Tresor wird
   einmalig als „Privat“ registriert; das Master-Passwort bleibt gleich.
3. Tresor entsperren, oben rechts **⋮** öffnen. Unter **Automatisch ausfüllen** → **Autofill in Android einrichten** die
   Android-Systemauswahl bestätigen. Alternativ Android-Einstellungen → Passwörter /
   automatisch ausfüllen → bevorzugter Dienst. Android 9+ und ein Gerät mit Autofill-Unterstützung. Nach der einmaligen
   Auswahl erscheint „Autofill aktiv“; keine weitere Aktivierung in der App nötig.
4. Optional im Tresor-Menü **Profil / Fingerabdruck** → **Fingerabdruck einrichten / verwalten** wählen, Master-Passwort eingeben,
   dann den Android-Biometrie-Dialog bestätigen. Nur starke Biometrie (z.B. Fingerabdruck
   bei geeignetem Sensor), kein unsicherer eigener PIN-Ersatz. Master-Passwort bleibt verfügbar. Danach erscheint am gesperrten Tresor direkt
   „Mit Fingerabdruck entsperren“. Dieselbe Einrichtung gilt für Tresor und Autofill.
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
  Prüfung der erwarteten Vorgängerversion. Bei der normalen Migration und beim Speichern wird nur die verschlüsselte Datei
  ausgetauscht. Für die neue biometrische Tresor-Entsperrung wird der authentifizierte
  abgeleitete AES-Schlüssel einmalig an die lokale HTTPS-WebView übergeben und dort
  als nicht exportierbarer WebCrypto-Schlüssel im RAM importiert. Die nativen
  temporären Schlüsselbytes werden gelöscht; Bridge-Protokollierung ist abgeschaltet.
  Abbruch beim Verlassen, geänderter Tresor oder falscher Schlüssel führen nicht zur
  Entsperrung. Keine dauerhafte Klartextspeicherung, keine Server-Kommunikation.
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
- Tresor per Fingerabdruck öffnen, Eintrag ändern, sperren, mit Master-Passwort erneut öffnen.
  Während biometrischer Authentifizierung App verlassen: keine verspätete Entsperrung.
  Nach App-Neustart und Systemwechsel den Autofill-Status kontrollieren.
- Zugang ändern/löschen, App sperren/neu starten; keine veralteten Zugangsdaten anbieten.
- Weiterhin Karten, Bluetooth-Synchronisation, Katalog, Einkaufslisten und Zurück-Taste testen.

73 lokale automatisierte Tests bestanden, inkl. Java/WebCrypto-Interoperabilität mit
Unicode-Master-Passwort, falsches Passwort, manipulierte Daten, Host-Matching und
verschlüsselte Migration. Android SDK und Gerät sind in der Entwicklungsumgebung
nicht vorhanden; der vollständige APK-Build und die realen Android-Tests stehen aus.
Keine unabhängige Sicherheitsprüfung. Zunächst mit Testdaten ausprobieren.

## Diagnose (6.2.1)

Im entsperrten Tresor ⋮ → „Automatisch ausfüllen“ → „Autofill-Diagnose starten“ drücken, im Browser das Anmeldefeld antippen,
zu ShopiBag zurückkehren, erneut entsperren und im selben Menü „Diagnose anzeigen“ wählen. Keine Anfrage bedeutet,
dass Android den Dienst nicht aufgerufen hat (z. B. Browser-Einstellung oder
fehlende Browser-Unterstützung). Bei fehlendem HTTPS-Host oder unklaren Feldern
bleibt die Sicherheitsprüfung aktiv. Die Diagnose speichert nur feste Statusmeldungen
und einen Zeitpunkt, keine Domains, Formularwerte oder Passwörter.

Bei genau einem passenden Zugang werden die Felder direkt nach der Auswahl von
ShopiBag und erfolgreicher Entsperrung gefüllt. Mehrere Zugänge erfordern eine Auswahl.
Das automatische Sperren beim Verlassen der ShopiBag-Oberfläche bleibt unverändert.
Samsung Internet kann je nach Version Drittanbieter-Autofill einschränken. Diese
Version erzwingt keine Unterstützung durch den Browser. Zum Vergleich Chrome mit
aktiviertem Drittanbieter-Autofill testen.

## Browserauswahl ab 6.2.3

Unter Einstellungen → Bevorzugter Browser kannst du Chrome, Samsung Internet,
den Android-Standardbrowser oder „Jedes Mal nachfragen“ wählen. Dies gilt für
Webseiten aus dem Tresor und Kundenkarten. Bei der Nachfrage werden verfügbare
Chrome-/Samsung-Installationen sowie die Android-Standardoption angeboten. Ist
fest ausgewählter Browser nicht installiert oder deaktiviert, wird ein Hinweis
angezeigt. Androids Standardbrowser und Autofill-Dienst werden nicht geändert.
Die Browserwahl allein garantiert keine Autofill-Kompatibilität.

## Autofill-Feldfokus ab 6.2.4

Android 10+ liefert die ID des Autofill auslösenden Feldes über FillContext.getFocusedId().
ShopiBag verwendet diese ID statt ausschließlich ViewNode.isFocused(). Auf Android 9
bleibt die eindeutige Fokusmarkierung erforderlich. Die ID wird auch beim Entsperren
erneut gegen die Formularstruktur geprüft. Unbekannte oder mehrdeutige Feld-IDs werden
abgelehnt; HTTPS, exakte Domain und Browser-Signatur bleiben verpflichtend. Die eigene
ShopiBag-Oberfläche überschreibt die Browser-Diagnose nicht. Die konkrete Ursache auf
dem Nutzergerät und die Wirkung dieses Fixes sind erst mit einem Gerätetest bestätigt.

## Tresor-Menü ab 6.2.5

Autofill-Einstellungen, Diagnose und Sicherung befinden sich im entsperrten Tresor unter ⋮ oben rechts. Ab 6.2.7 ist die Biometrieverwaltung ein eigener Punkt „Profil / Fingerabdruck“; alle Bereiche öffnen als Pop-up. „Jetzt sperren“ befindet sich ebenfalls dort. Das Sperren schließt die Menüs, deaktiviert aber nicht den Android-Autofill-Dienst. Seit 6.3.0 ist der Export nur nach Entsperrung möglich. Import erfolgt ausschließlich über das gesperrte Tresor-Menü als neuer, separater Tresor.

### Passwortfelder und Generator (6.2.8)

Master-Passwort, Wiederholung, Sicherungs-Passwörter und Zugangseditor sind standardmäßig maskiert. Über das Auge können sie vorübergehend sichtbar gemacht werden. Der native Master-Dialog bietet ebenfalls eine Anzeigeoption. Im Zugangseditor erzeugt „Passwort generieren“ lokal ein zufälliges Passwort aus 20 Zeichen (Groß-/Kleinbuchstaben, Zahlen und Sonderzeichen), ohne bestehende Werte ungefragt zu ersetzen. Erst Speichern übernimmt es verschlüsselt in den Tresor; kein Passwort wird auf einer Webseite geändert. Beim Sperren werden Eingaben und Sichtbarkeit zurückgesetzt.

## Mehrere Tresore ab 6.3.0

Autofill nutzt ausschließlich den zuletzt ausgewählten Tresor. Der native Dienst bindet die Freigabe-Anfrage an dessen ID; beim Wechsel wird eine ausstehende Freigabe für einen anderen Tresor abgelehnt. Die Zuordnung zu Browser, HTTPS-Domain und Formularfeldern bleibt unverändert. Jeder Tresor besitzt eine getrennte verschlüsselte Datei sowie einen eigenen Android-Keystore-Alias und eigene biometrische Einstellungen. Der alte Tresor „Privat“ behält seinen bisherigen Dateipfad und Keystore-Alias. Nach Import eines Backups in einen neuen Tresor muss dessen Biometrie separat eingerichtet werden. Auf dem Gerät sind Tresornamen und ausgewählte ID unverschlüsselte Verwaltungsdaten.

Gerätetest: zwei Tresore mit verschiedenen Master-Passwörtern und Testzugängen derselben Domain anlegen; Autofill darf jeweils nur den ausgewählten Tresor verwenden. Nach einem Wechsel erneut entsperren. Prüfen, dass ein Import einen neuen Tresor erstellt und kein bestehender verändert wird. Native Android-Ausführung und Keystore-Verhalten sind noch nicht praktisch verifiziert.

## Kategorien ab 6.3.1

Das verschlüsselte JSON-Payload unterstützt neben dem alten Array ein Objekt mit `schema: 2`, `entries` und `categories`. Der native Tresor liest beide Varianten; Autofill nutzt ausschließlich die Einträge, nicht die Filter. AES-GCM, PBKDF2, pro-Tresor-Schlüssel und geprüfte Ziel-Domain bleiben unverändert. Alte Sicherungen sind importierbar; alte Apps können neu gespeicherte Schema-2-Sicherungen nicht öffnen. Lokale Java/WebCrypto-Tests prüfen die Entschlüsselung beider Payloads; die tatsächliche Android-JSON-Verarbeitung und Autofill auf dem Gerät müssen noch geprüft werden.
