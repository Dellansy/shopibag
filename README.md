# ShopiBag 3.4 🐝

Lokale React-PWA für Kundenkarten, Coupons, Gutscheine und einen separaten Passwort-Tresor. Die Kartenverwaltung und der Tresor sind nur im Standalone-Modus verfügbar. Dies ist eine UI-Sperre, keine Zugriffskontrolle auf Browserspeicherebene.

## Upgrade auf GitHub Pages

Vor dem Update die Karten in deiner bisherigen ShopiBag-Version unter Profil → Datensicherung exportieren. Entpacke die ZIP und überschreibe die gleichnamigen Dateien im bisherigen Repository, einschließlich `src/`, `public/`, `scripts/` und `package.json`. Die vorhandene `.github/workflows/deploy.yml` und den bisherigen Repository-Namen beibehalten. Der bisherige Workflow mit `npm install` und `npm run build` funktioniert grundsätzlich weiter. Wenn du inzwischen `npm ci` nutzt, musst du zuerst eine aktualisierte `package-lock.json` erzeugen und committen.

Nach erfolgreichem Deployment die App vollständig schließen und wieder öffnen (gegebenenfalls zweimal, einmal online). Die Service-Worker-Cache-Version wurde auf v3.1 erhöht. IndexedDB-Name, Schema und bisherige Einstellungen wurden beibehalten. Nicht deinstallieren und keine Website-Daten löschen. Daten bleiben bei unverändertem Origin und App-Speicher in der Regel erhalten; das Backup ist zusätzliche Sicherheit.

## Lokal bauen

```
npm install
npm run build
npm run dev
```

Öffne http://localhost:5173. Auf dem Handy benötigst du HTTPS. Die neuen Dateien crop.js und vault.js sowie die lokal gebündelte jsQR-Bibliothek werden automatisch nach dist kopiert und vom Service Worker gecacht.

## Karten und Screenshots

- Foto oder Screenshot wählen. Der Browser versucht QR-Codes/Barcodes mit BarcodeDetector zu erkennen, bei fehlender oder erfolgloser nativer Erkennung versucht jsQR einen QR-Code zu erkennen.
- BarcodeDetector ist nicht in allen Browsern verfügbar. Ohne native Erkennung müssen lineare Barcodes manuell zugeschnitten werden. Bei mehreren nativen Treffern kannst du den gewünschten Code auswählen.
- Den vorgeschlagenen Rahmen kontrollieren, bei Bedarf mit dem Finger einen neuen Rahmen ziehen oder die vier Ränder per Regler ändern. Originalbild behalten ist ebenfalls möglich. Der Ausschnitt wird als PNG mit weißem Rand gespeichert. Vor der ersten Verwendung den Code mit einem echten Scanner testen.
- Profil → Alle Karten exportieren oder teilen. Einzelne Karten lassen sich in der Detailansicht teilen/exportieren. Wenn das System kein Dateiteilen unterstützt, wird eine JSON-Datei heruntergeladen. Empfänger importieren sie unter Profil → Sicherung importieren (ShopiBag v3.1). Der Import unterstützt v1, v2, v3 und v4; erneuter Import erzeugt Kopien.
- Karten-Exporte (Format v4) enthalten nur die erlaubten Kartenfelder: Name, Kategorie, Bild, Website, Farbe, Favorit, Ablaufdatum und Erstellungsdatum. Keine Zugangsdaten, PINs oder separat eingegebenen Gutscheincodes. URL-Parameter und Fragmente werden beim Export entfernt. Bilder selbst können vertrauliche Informationen enthalten. Karten ohne Bild bleiben als Platzhalter importierbar. Alte v1–v3-Backups können weiterhin deren Gutscheincodes importieren. Webseiten werden direkt an der Karte eingetragen, nicht aus dem Tresor gelesen.
- Android-Zurück schließt zuerst den Bildzuschnitt, dann das Kartenfenster und danach gegebenenfalls den Unterbereich. Die normale Zurück-Navigation bleibt auf der Hauptseite erhalten. Die History enthält nur Navigationsmarker, keine Kartendaten.

## Passwort-Tresor

- Tresor öffnen, Master-Passwort (mindestens 12 Zeichen, besser eine lange zufällige Passphrase) erstellen. Name, Website, Benutzername/E-Mail und Passwort speichern. Kartenname kann als Bezeichnung übernommen werden.
- Web Crypto: PBKDF2-HMAC-SHA-256 (600.000 Iterationen, zufälliges 16-Byte-Salt), AES-256-GCM (neuer 12-Byte-IV pro Speicherung). Nur die verschlüsselte Tresordatei wird dauerhaft in localStorage abgelegt. Entschlüsselte Inhalte und Schlüssel sind im geöffneten Tresor im Arbeitsspeicher. Sperrt nach zwei Minuten Inaktivität, bei Hintergrundwechsel oder Verlassen des Tresor-Tabs.
- Separater verschlüsselter JSON-Export ausschließlich zur eigenen Wiederherstellung, mit zusätzlicher Bestätigung; Import nur wenn noch kein Tresor existiert. Das Master-Passwort ist auch zur Wiederherstellung erforderlich. Es gibt keine Reset-Funktion und keine Cloud.
- Keine Browser-Autofill-Integration, keine unabhängige Sicherheitsprüfung. Kein Ersatz für einen etablierten Passwortmanager bei wichtigen Zugangsdaten. Manipulierter Webseitencode, unsichere Endgeräte, kompromittiertes GitHub-Konto oder ein schwaches Master-Passwort können die Sicherheit gefährden. Normale Karten sind weiterhin nicht verschlüsselt.

## Prüfstand

JavaScript-Syntax, Export-Whitelist und History-Navigation anhand eines simulierten Browser-/React-Zustands geprüft. Die Tresor-Kryptografie ist unverändert gegenüber v3.0. npm-Installation/kompletter Build und echte Browser-, Installations-, Scanner- und Smartphone-Tests waren in der Erstellungsumgebung wegen fehlendem Registry-Zugriff bzw. Browser-Testumgebung nicht möglich. GitHub Actions führt den echten Build aus.

## 3.2 – Login-Komfort
Der Name eines Tresoreintrags und „Webseite öffnen“ öffnen eine gültige HTTP(S)-Adresse in einem neuen Browser-Kontext ohne opener oder Referrer. Benutzername und Passwort lassen sich einzeln und nur nach ausdrücklichem Klick über die Clipboard API kopieren. Die bestehende Sperre beim App-Wechsel bleibt aktiv. Die Zwischenablage kann kopierte Daten behalten. Automatisches Ausfüllen fremder Login-Seiten ist in einer PWA nicht möglich. Kartenexport und Tresorformat bleiben unverändert.

## 3.3 – Karten auswählen, exportieren und importieren
Direkt in der Tasche oder unter Profil → Datensicherung auf Exportieren tippen. Einzelne oder alle Karten auswählen, bei Bedarf suchen und anschließend als eine JSON-Datei exportieren oder über das System teilen. Die Export-Whitelist bleibt unverändert; nur Kategorien der ausgewählten Karten werden mitgegeben, keine Einstellungen oder Tresordaten. Kartenbilder selbst können sensible Informationen enthalten. Beim Import erscheint nach Prüfung der JSON-Datei eine Auswahl mit Vorschau. Erst nach Bestätigung werden die ausgewählten Karten in einer IndexedDB-Transaktion hinzugefügt. Vorhandene Karten werden nicht überschrieben; ein erneuter Import kann Kopien erzeugen. Das lokale Farbdesign bleibt erhalten. Separat gespeicherte Codes/PINs und Zugangsdaten werden auch aus älteren Kartensicherungen nicht übernommen. Android-Zurück schließt die Auswahl. Cache-Version v3.3; Datenbankname und Schema unverändert.

## 3.4 – Impressum und Datenschutz
Rechtliche Links auf der Landingpage und unter Profil → Rechtliche Informationen. Eigenständige HTML-Seiten im App-Scope sind auch ohne JavaScript erreichbar; der Service Worker speichert beide für den Offline-Zugriff. Normale Browser-Zurück-Navigation. Cache v3.4, bestehende Datenbank und Tresor unverändert. Die Dateien in `public/` werden vom bestehenden Build kopiert.

Die Texte gehen vom derzeit kostenlosen, werbefreien Privatprojekt aus. Betreiberangaben sind bewusst öffentlich. Vor einer wirtschaftlichen Nutzung insbesondere § 5 DDG, zusätzlichen unmittelbaren Kontaktweg, Hostingvertragsbedingungen, Datenschutzrollen/Verträge und weitere Pflichten prüfen. Keine anwaltliche Prüfung. Hosting-Protokollierung und Drittlandverarbeitung sind beschrieben; die genaue GitHub-Pages-Protokollfrist ist nicht bekannt.
