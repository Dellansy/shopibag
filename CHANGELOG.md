# ShopiBag 3.9 – Impressum und Datenschutz 🐝

Kostenlose lokale React-PWA für Kundenkarten, Coupons, Gutscheine und einen separaten verschlüsselten Passwort-Tresor. Diese Version erweitert die bisherige 3.1 um Kartenauswahl, PDF-Transfer und einen Android-Share-Target.

## Vor Veröffentlichung: Rechtliche Angaben ergänzen

- `public/impressum.html` und `public/datenschutz.html` enthalten Entwürfe mit Platzhaltern für Name/Firma, ladungsfähige Anschrift und Kontakt. In beiden Dateien die tatsächlichen Betreiberangaben eintragen, ggf. weitere Pflichtangaben ergänzen und den Entwurfshinweis erst nach Prüfung entfernen. Keine private Anschrift oder E-Mail wurde automatisch eingesetzt. Die Angaben sind bei einem öffentlichen Repository auch im Quellcode öffentlich.
- Die Datenschutzerklärung berücksichtigt GitHub Pages, lokale Speicherung, Tresor, Zwischenablage, PDF-/JSON-Transfer und externe Links. Hostingrolle, Aufbewahrung, Drittlandübermittlung, ggf. Auftragsverarbeitung, Kontaktverarbeitung und die zutreffende Aufsichtsbehörde anhand der tatsächlichen Betreiberkonstellation prüfen. Keine Rechtsberatung oder Zusicherung rechtlicher Vollständigkeit.
- Beide Seiten sind ohne Installation und ohne JavaScript über die Landingpage erreichbar und zusätzlich im Profil verlinkt; relative Links funktionieren unter dem GitHub-Pages-Projektpfad. Beide Seiten werden offline mitgecached. Keine neuen Abhängigkeiten oder Datenbankänderungen.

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

## Version 3.4 – Mehrfachauswahl
Karte etwa 500 ms gedrückt halten oder auf „Auswählen“ tippen. Anschließend weitere Karten durch Antippen markieren/abwählen. „Sichtbare auswählen“ berücksichtigt die aktuelle Suche/Kategorie; bereits ausgewählte, ausgefilterte Karten bleiben markiert und werden mitgezählt. Unten Exportieren (PDF/JSON mit vorausgewählter Auswahl) oder Löschen (mit Bestätigung) wählen. Löschen erfolgt in einer einzigen IndexedDB-Transaktion; der Tresor wird nicht verändert. Android-Zurück schließt zunächst die Bestätigung bzw. den Export und dann die Auswahl. Datenbank, Manifest und App-Adresse bleiben unverändert.

## Version 3.5 – Passwortmanager
Zugangsdaten unabhängig von Karten speichern; optional eine Karte per stabiler ID verknüpfen, ändern oder lösen. Leere Namens-/Webseitenfelder können bei Kartenauswahl übernommen werden. Alte Tresore ohne Verknüpfung bleiben lesbar. Fehlende Karten (z. B. nach Löschen oder Import auf ein anderes Gerät) werden angezeigt, ohne Zugangsdaten zu löschen. Kartenexport bleibt unverändert und enthält keine Tresordaten. Benutzername und Passwort einzeln per Knopfdruck kopieren; Webseite über den direkten Link öffnen. Kein automatisches Ausfüllen fremder Webseiten. Der Tresor sperrt weiterhin beim Verlassen der App; die Systemzwischenablage kann kopierte Daten weiterhin enthalten.

## Version 3.6 – Aufgeräumte Favoriten

In Favoriten bleiben Suche, Kategorien und Karten. Hinzufügen (auch das zentrale Plus), Import/Export und der explizite Auswahl-Button sind in der normalen Favoritenübersicht verborgen. Langes Drücken öffnet weiterhin die Mehrfachauswahl mit Export und Löschen. Die Tasche behält alle Aktionen. Die Installationshilfe wurde nur aus dem Profil entfernt; die Hilfe auf der öffentlichen Installationsseite bleibt verfügbar. Datenbank, Tresor und Sicherungsformate bleiben unverändert.

## Version 3.7 – Zentrales Plus in allen Tabs

Der zentrale Plus-Button in der Hauptnavigation ist auch bei Favoriten wieder sichtbar und öffnet wie in den anderen Tabs das Formular für eine neue Karte. Die zusätzlichen Aktionen innerhalb der Favoritenansicht bleiben verborgen; Suche, Filter und Mehrfachauswahl bleiben erhalten. Der Auswahlmodus behält seine eigenen Sammelaktionen. Keine Änderung an gespeicherten Daten oder Tresor.

## Version 3.8 – Kategorien verwalten
Profil → Kategorien verwalten: Jede Standard- oder selbst erstellte Kategorie zeigt die Anzahl aller zugehörigen Karten, einschließlich abgelaufener Karten und Favoriten. Der Löschbutton ist nur bei 0 Karten aktiv. Nach Bestätigung wird der aktuelle IndexedDB-Kartenbestand erneut geprüft. Es werden keine Karten oder Tresordaten gelöscht. Gelöschte Standardkategorien bleiben ausgeblendet und können mit ihrem Namen neu erstellt werden. Falls alle Kategorien gelöscht werden, muss vor dem Anlegen einer Karte eine neue Kategorie erstellt werden. Beim Import einer Karte wird ihre Kategorie wieder verfügbar. Vorhandene Einstellungen werden ohne Datenbankmigration ergänzt.

- Neuer Test: `node tests/categories.test.cjs` (Kartenanzahl, Löschsperre, Bestätigung, erneute Datenbankprüfung, Persistenz, Wiederanlegen, Fehler und leere Kategorienliste).
