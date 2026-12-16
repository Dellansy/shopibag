# ShopiBag 3.3 – Tresor-Import, PDF & Teilen 🐝

Kostenlose lokale React-PWA für Kundenkarten, Coupons, Gutscheine und einen separaten verschlüsselten Passwort-Tresor. Diese Version erweitert die bisherige 3.1 um Kartenauswahl, PDF-Transfer und einen Android-Share-Target.

## GitHub Pages aktualisieren

1. Bestehende Karten vorsichtshalber exportieren; Tresor bei Bedarf separat verschlüsselt sichern.
2. ZIP entpacken und alle Projektdateien (`src/`, `public/`, `scripts/`, `package.json`) im **bisherigen** Repository überschreiben. `.github/workflows/deploy.yml` und Repository-Namen unverändert lassen. Der Workflow mit `npm install` und `npm run build` funktioniert weiterhin; keine neuen npm-Abhängigkeiten.
3. Commit, unter Actions auf grünen Build prüfen. App online schließen und erneut öffnen (ggf. erneut nach Service-Worker-Update). Manifest-Änderungen werden bei bereits installierten Android-PWAs möglicherweise erst verzögert übernommen. Nicht deinstallieren oder Website-Daten löschen: lokale Karten und Tresor könnten dadurch verloren gehen.
4. Datenbank `shopibag-local`, Schema 1 und lokale Einstellungen/Tresor bleiben unverändert. Kein Backend nötig.

## Karten teilen

- Tasche → Exportieren → Karten auswählen (einzelne, mehrere oder alle) → PDF erstellen → Über WhatsApp / andere Apps teilen. Einzelne Karten auch über ihre Detailansicht auswählen.
- PDF ist eine normale lesbare A4-Datei mit sichtbaren Karten, und enthält eine standardkonforme eingebettete JSON-Datei mit den vollständigen Originalbildern. Bilder auf den PDF-Seiten sind gerendert; der Rückimport nutzt die unveränderten Originalbilder, nicht den PDF-Screenshot. Abgelaufene Karten erscheinen ohne sichtbaren Einlösecode, ihre Originalbilder sind im eingebetteten Backup weiterhin vorhanden.
- Alternativ Datei herunterladen oder eine bisherige JSON-Sicherung erstellen. PDF maximal 200 Karten und 100 MB, JSON maximal 100 MB. Bei großen Bildern kleinere Gruppen wählen.
- Empfänger: PDF in WhatsApp öffnen, im Teilen-Menü **ShopiBag** wählen, Karten prüfen und importieren. Direkte Empfangsfunktion benötigt eine installierte PWA und kompatiblen Android-Browser/Share Target. Bereits installierte Apps erhalten Manifest-Änderungen ggf. verzögert.
- Alternativ im PDF-Viewer die Datei speichern (oder aus dessen Teilen-Menü weitergeben), anschließend in ShopiBag → Importieren die PDF auswählen. Die exakten Menüpunkte hängen vom Android-Gerät und der WhatsApp-/Viewer-Version ab.
- Nur unveränderte ShopiBag-PDFs werden importiert. Neu gespeicherte, gedruckte oder durch andere Programme umgeschriebene PDFs können die eingebetteten Daten verlieren bzw. das Format verändern. Alte JSON-Backups v1–v4 werden akzeptiert. Beliebige fremde PDFs sind nicht importierbar.
- Vorschau und Auswahl vor der Speicherung. Exakte Duplikate (Name, Kategorie, Bild, Website, Ablaufdatum) werden übersprungen; abweichende Karten werden nicht überschrieben. Die App-Farbe bleibt erhalten. Eigene Kategorien der ausgewählten Karten werden ergänzt.
- Nur explizit erlaubte Kartenfelder werden exportiert: Name, Kategorie, Bild, Website (ohne URL-Parameter/Fragment), Farbe, Favorit, Ablaufdatum, Erstellungsdatum. Keine Benutzernamen, Passwörter, separat eingetragenen Codes/PINs oder Tresordaten. Auch aus alten Kartensicherungen werden solche Felder nicht importiert. **Bilder, Kartennamen und Webseitenpfade können selbst vertrauliche Informationen enthalten.** PDF und JSON sind unverschlüsselt; nur an vertrauenswürdige Personen weitergeben. PDF-Erstellung und -Import erfolgen lokal. Das Versenden über WhatsApp nutzt dessen Dienst.
- Der Service Worker verarbeitet den Share-Target-POST lokal und legt die Datei kurz im geräteeigenen Cache ab. Nach Übernahme wird sie gelöscht; abgelaufene Einträge werden bei Aktivierung bzw. nächstem Empfang bereinigt. Es gibt keinen Upload-Endpunkt auf GitHub Pages.

## Tresor-Sicherung wiederherstellen (3.3)

- Tresor → Tresor-Sicherung → **Verschlüsselten Tresor importieren** ist immer sichtbar, auch wenn bereits ein Tresor eingerichtet oder gesperrt ist.
- Verschlüsselte JSON-Tresor-Sicherung auswählen, Master-Passwort der Sicherung eingeben und Import bestätigen. Falls ein vorhandener Tresor ein anderes Master-Passwort hat, dieses zusätzlich eingeben. Ohne gültige Entschlüsselung wird nichts gespeichert.
- Bei einem vorhandenen Tresor werden neue Einträge ergänzt, exakte Duplikate übersprungen und abweichende Einträge separat erhalten (auch bei identischer ID). Das bisherige Master-Passwort bleibt erhalten. Bei einem neuen Tresor gilt das Passwort der Sicherung.
- Nach erfolgreichem Import wird der Tresor gesperrt. Normale Karten-PDFs/JSON-Dateien sind keine Tresor-Sicherungen. Zugangsdaten bleiben vom Kartenexport getrennt.
- Test: `node tests/vault-restore.test.cjs` prüft Wiederherstellung, Zusammenführen, Duplikate, ID-Konflikte, falsche Passwörter und beschädigte Sicherungen mit Web Crypto.

## Bisherige Funktionen

Installationssperre (Standalone-UI, keine harte Zugriffskontrolle auf Browserspeicherebene), QR-/Barcode-Zuschnitt, eigene Kategorien, Farbthemen, Favoriten, Gültigkeit, verdeckte Codes, Android-Zurück-Navigation bleiben erhalten. Automatischer QR-Zuschnitt mit jsQR; lineare Barcodes abhängig von BarcodeDetector, sonst manueller Zuschnitt. Tresor weiterhin separat mit PBKDF2-HMAC-SHA-256 (600.000 Iterationen), AES-256-GCM, Master-Passwort, automatischer Sperre und separater verschlüsselter Sicherung. Webseite öffnen und Zugangsdaten einzeln kopieren; keine Browser-Autofill-Integration. Nicht unabhängig sicherheitsgeprüft, für wichtige Zugangsdaten etablierten Passwortmanager verwenden.

## Lokaler Build

```
npm install
npm run build
npm run dev
```

http://localhost:5173; auf einem Smartphone HTTPS verwenden. `npm run build` kopiert auch `transfer.js` und den aktualisierten Service Worker nach `dist`.

## Prüfstand

- `node tests/transfer.test.cjs`: Kartenauswahl, Export-Whitelist, URL-Bereinigung, Import-Vorschau, Teilauswahl, alte Geheimfelder ausgeschlossen, Duplikaterkennung, fehlerhafte Sicherungen und Standalone-Sperre im simulierten App-Zustand geprüft.
- PDF-Erstellung mit echtem Chromium-Canvas und Rückimport geprüft; Poppler öffnet die PDF mit korrektem A4-Layout und erkennt die JSON-Anlage. JavaScript-Syntax geprüft.
- Vollständige npm-Installation/React-Build nicht lokal möglich (Registry/DNS gesperrt). Lokale Browser-Navigation zur Service-Worker-Testseite war ebenfalls durch die Testumgebung gesperrt; Android-/WhatsApp-Teilen-Menü und neuer Share-Target müssen auf realen Geräten geprüft werden. Der direkte Dateiimport steht unabhängig vom Share-Target bereit.
