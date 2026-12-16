# 🐝 ShopiBag

**Kleine Biene. Große Ordnung.**

ShopiBag ist eine kostenlose, installierbare Progressive Web App (PWA) für
Kundenkarten, QR-Codes, Barcodes, Coupons und Gutscheine. Sie vereint eine
digitale Einkaufstasche und Einkaufslisten mit einem separaten, verschlüsselten Passwort-Tresor.
Die App läuft ohne eigenes Backend oder verpflichtendes Benutzerkonto; für gemeinsame Einkaufslisten ist Google Drive optional. Karten
und Tresordaten werden lokal auf dem jeweiligen Gerät gespeichert.

## App-Bereiche auswählen (v5.0)

Vor der Installation können **Einkauf**, **Tasche** und **Tresor** einzeln oder
in beliebiger Kombination ausgewählt werden. Mindestens ein Bereich bleibt aktiv.
Die Auswahl betrifft die Navigation und sichtbaren Funktionen, nicht den Umfang
des PWA-Downloads: Es bleibt eine gemeinsame installierbare App. Falls der Browser
die Vorauswahl nicht an die installierte App weitergibt, erscheint beim ersten
Start eine Auswahl mit allen drei Bereichen als Standard. Auch bestehende
Installationen ohne gespeicherte Auswahl können die Bereiche einmalig bestätigen.
Unter **Einstellungen → App-Bereiche** kann die Auswahl jederzeit geändert werden.
Deaktivierte Bereiche werden ausgeblendet; lokale Daten werden nicht gelöscht.
Geteilte Dateien für deaktivierte Bereiche erfordern deren vorherige Aktivierung.
Der Bienenbanner bleibt in der Tasche und entfällt im Einkauf (v5.1).
Der Katalogbutton trägt ein kontrastreiches weißes Kachelsymbol (v5.2).
Bei der Produktsuche werden die Kategoriefilter dynamisch auf die Kategorien
der Suchtreffer begrenzt. Ein nicht mehr passender Filter wird zurückgesetzt;
beim Leeren der Suche erscheinen alle vorhandenen Kategorien wieder.
Das Profil enthält nur allgemeine App-Einstellungen und rechtliche Links.
Kartenkategorien und Karten-Import/-Export sind im Taschenmenü erreichbar;
Google Drive im Einkaufslisten-Menü, die verschlüsselte Sicherung direkt im Tresor.

## Funktionen

- **Großer Scanmodus (v5.3):** Codebild in der geöffneten Karte antippen oder
  „Groß anzeigen“ wählen. Weißer Hintergrund, vollständiges Bild in der
  Ausgangsansicht, Zoom bis 300 % mit Verschieben und Rücksetzen. Android-Zurück
  schließt zuerst den Scanmodus. Bei Unterstützung hält Screen Wake Lock das
  Display wach; die Gerätehelligkeit lässt sich weiterhin nur am Handy einstellen.

- Kundenkarten, Coupons, Gutscheine und Geschenkkarten mit Bildern, Website,
  Ablaufdatum und optionalem verdecktem Code verwalten.
- QR-Codes automatisch erkennen und zuschneiden; bei unterstützten Browsern
  auch Barcodes, sonst manueller Zuschnitt.
- Suche, Favoriten, eigene Kategorien und vier Farbthemen; unbenutzte Kategorien
  lassen sich löschen. Unter Tasche → Drei-Punkte-Menü → Kategorien verwalten lässt sich jede
  Kategorie für die Filter in Tasche und Favoriten ein- oder ausblenden.
  Karten bleiben unter „Alle“, in der Suche und im Kartenformular verfügbar.
- Mehrfachauswahl durch langes Drücken, Sammel-Export und Löschen.
- Karten als PDF oder JSON exportieren und importieren; Android-Teilen-Menü bei
  kompatiblen Geräten, Importvorschau und Duplikaterkennung.
- Separater Passwort-Tresor mit Master-Passwort, AES-256-GCM, optionaler
  Kartenverknüpfung, Kopierfunktionen und verschlüsselter Sicherung samt Import.
- Offline-Nutzung nach erfolgreicher Installation und Cache-Befüllung;
  Navigation über die Android-Zurück-Taste.

## Technologie

React 18, JavaScript, CSS, IndexedDB, LocalStorage, Web Crypto API, Service
Worker, Web App Manifest, jsQR und optional Barcode Detection API. Der eigene
Node.js-Build kopiert die statischen Dateien und Bibliotheken nach `dist/`.

## Lokal ausführen

### Voraussetzungen

Node.js (empfohlen: 22 LTS) und npm. Das Repository klonen oder als ZIP
herunterladen und entpacken. Im Terminal den Projektordner öffnen, in dem sich
`package.json` befindet.

```bash
npm install
npm run build
npm run dev
```

Die lokale Seite ist unter **http://localhost:5173** erreichbar. Der Server
liefert den Ordner `dist/` aus. Nach Änderungen am Quellcode erneut
`npm run build` ausführen und die Seite aktualisieren. `npm run preview` startet
denselben statischen Server. Es gibt keinen Hot Reload.

Die öffentliche Landingpage erscheint im normalen Browser. Für die
Kartenverwaltung muss ShopiBag im Standalone-Modus als installierte PWA geöffnet
werden. Auf einem Smartphone ist für die reguläre Installation eine
HTTPS-Adresse erforderlich; localhost gilt auf dem jeweiligen Gerät als
vertrauenswürdiger Kontext.

## Automatisierte Tests

```bash
npm test
```

Die Tests prüfen Karten-Transfer, Tresor-Wiederherstellung und Verknüpfung,
Mehrfachauswahl, Favoriten, Kategorien und Lizenzintegration. Sie ersetzen keine
Geräte- oder Sicherheitsprüfung.

## GitHub Pages

Das Projekt kann als statische Website auf GitHub Pages bereitgestellt werden.
Für das bestehende Repository bleibt `.github/workflows/deploy.yml` erhalten.
Der Workflow führt `npm install` und `npm run build` aus und veröffentlicht
`dist/`. In Settings → Pages muss als Quelle GitHub Actions ausgewählt sein.

Für ein Update die Projektdateien im bestehenden Repository ersetzen und
committen. Unter Actions den Build kontrollieren. Die App online schließen und
erneut öffnen. Die bisherige Website-Adresse beibehalten; nicht deinstallieren
und keine Browserdaten löschen. Karten und Tresor bleiben auf dem Gerät.
Vor Updates empfiehlt sich eine Karten- und separate Tresor-Sicherung.

GitHub Pages ist nicht für Websites bestimmt, deren Hauptzweck kommerzielle
Transaktionen oder kommerzielle SaaS-Angebote sind. Vor einer späteren
Monetarisierung die Hosting-Bedingungen prüfen und ggf. den Anbieter wechseln.

## Projektstruktur

```text
shopibag/
├── public/                 # Landingpage, Manifest, Service Worker, Icons, Rechtstexte
├── src/                    # React-Oberfläche, CSS, Zuschnitt, Transfer, Tresor
├── scripts/                # Build und lokaler HTTP-Server
├── tests/                  # Automatisierte Tests
├── package.json            # Abhängigkeiten und npm-Befehle
├── LICENSE                 # Lizenzentwurf für ShopiBag
├── THIRD_PARTY_NOTICES.md  # Drittanbieter-Lizenzen
├── CHANGELOG.md            # Historische Entwicklungsnotizen bis 3.9
└── README.md
```

`node_modules/` und `dist/` sind generierte Verzeichnisse und müssen nicht
in das Repository übernommen werden.

## Datenschutz und Sicherheit

Die Karten bleiben lokal; GitHub Pages kann beim Abruf der Website IP-Adressen
verarbeiten. Kartenexporte enthalten keine Benutzernamen, Passwörter oder
separat gespeicherten Codes/PINs; sie sind jedoch unverschlüsselt und Bilder
können selbst vertrauliche Informationen enthalten. Der Passwort-Tresor wird
getrennt verschlüsselt gesichert. Er ist nicht unabhängig sicherheitsgeprüft.
Für besonders wichtige Zugangsdaten einen etablierten Passwortmanager nutzen.
Kein automatisches Befüllen fremder Webseiten; die Zwischenablage kann kopierte
Zugangsdaten enthalten. Die Standalone-Sperre ist eine UI-Beschränkung, keine
zusätzliche Zugriffssicherung für Browserdaten.

## Lizenz

**ShopiBag Source-Available License – Entwurf 1.0** (siehe [LICENSE](LICENSE)).
Vorgesehen sind kostenlose eigene Nutzung, auch interne berufliche Nutzung,
und vorbehaltene kommerzielle Verwertung des ShopiBag-Quellcodes durch Dritte.
Die Lizenz ist keine Open-Source-Lizenz im OSI-Sinn. Zukünftige Versionen können
anders lizenziert oder kostenpflichtig angeboten werden; bereits wirksam
gewährte Rechte bleiben unberührt. Öffentliche GitHub-Repositories dürfen im
Rahmen der GitHub-Bedingungen angesehen und geforkt werden.

**Vor Freigabe:** Rechteinhaber und endgültige Bedingungen bestätigen und den
Entwurfsstatus entfernen. Die bestehende App wird derzeit kostenlos angeboten.
Die Drittanbieter-Komponenten behalten ihre eigenen Lizenzen, siehe
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

Impressum und Datenschutzerklärung befinden sich in `public/impressum.html`
und `public/datenschutz.html`. Betreiberangaben vor Veröffentlichung ergänzen
und Rechtstexte sowie Lizenz abschließend prüfen.

## Version 4.2.0

QR-Erkennung mit mehreren Auflösungen und Teilbereichen langer Screenshots,
zusätzlicher jsQR-Fallback und Unterstützung invertierter QR-Codes im Fallback.
Manueller Zuschnitt mit Vorschau, weißem Rand und größerer Scan-Ansicht.
Keine neuen Abhängigkeiten oder Datenbankänderungen.

## Version 4.1.0

Neu: individuell sichtbare Kategorienfilter in Tasche und Favoriten. Die
Einstellung bleibt lokal gespeichert; alle Kategorien bleiben zuordenbar.
„Alle“ bleibt immer sichtbar. Keine Änderung an Karten oder Tresor.

## Version 4.0.0

Neu: strukturierte README, Lizenzentwurf, Drittanbieter-Hinweise und Lizenzlink
auf der Landingpage und im Profil. Keine Änderung an Karten- oder Tresordaten.
Frühere Entwicklungsnotizen: [CHANGELOG.md](CHANGELOG.md).

## Einkaufslisten und Twemoji (v4.3)

Im eigenen Tab **Einkauf** (Einkaufslisten) können mehrere lokale Listen erstellt, 409 vorgefertigte Produkte gesucht und per Touch hinzugefügt/entfernt, eigene Produkte und Kategorien angelegt, Katalogprodukte gelöscht, Mengen und Notizen bearbeitet sowie Einkäufe abgehakt werden. Vorlagen lassen sich aus einer Liste speichern und erneut übernehmen. Der Katalog bleibt beim Löschen von Listenprodukten erhalten. Die 97 Twemoji-SVGs liegen lokal in `public/products/` und sind offline verfügbar. JSON-Export/-Import, JSON-Dateifreigabe (auch als Android Share-Target bei unterstützten Geräten) und Text-Teilen sind unabhängig von Drive nutzbar.

### Optionale Google-Drive-Anbindung (Einrichtung durch den Betreiber)

Ohne Konfiguration funktionieren alle lokalen Listen. Für gemeinsam bearbeitbare JSON-Dateien:

1. In der [Google Cloud Console](https://console.cloud.google.com/) ein Projekt erstellen; Google Drive API und Google Picker API aktivieren.
2. OAuth-Zustimmungsbildschirm konfigurieren, zunächst Testnutzer hinzufügen. OAuth-Client vom Typ **Webanwendung** erstellen. Die autorisierte JavaScript-Quelle ist die Origin ohne Repository-Pfad, z. B. `https://USERNAME.github.io` (für lokale Tests ggf. `http://localhost:5173`).
3. API-Schlüssel für Picker erstellen, auf die benötigte API und die erlaubten Website-Referrer beschränken. Die numerische Cloud-Projektnummer notieren.
4. In `public/drive-config.js` `clientId`, `apiKey`, `appId` (Projektnummer) eintragen. Das sind öffentliche Client-Kennungen; niemals Client-Secret oder Zugriffstoken ins Repository schreiben. Deploy wie gewohnt.
5. Alternativ zur neuen Link-Verbindung in der installierten App unter Einkauf → Drei-Punkte-Menü → Google Drive – Einkaufslisten zuerst Google-Verbindung vorbereiten und dann **Mit Google verbinden**. Bei einer Liste „Gemeinsam über Drive“ wählen, danach die andere Google-E-Mail-Adresse einladen. Die andere Person verbindet ihr eigenes Konto und wählt im Google-Drive-Menü des Einkaufs die freigegebene JSON-Datei mit Google Picker aus. Google kann für einen öffentlichen Rollout zusätzliche OAuth-Vorgaben verlangen.

**Neue Liste über einen Drive-Link (v5.4):** Einkauf → Plus neben der Listenauswahl → Google Drive. In Drive eine echte JSON-Datei (kein Google-Dokument) hochladen, mit den gewünschten Google-Konten als Bearbeiter teilen und den Dateilink kopieren. Die App bietet eine leere Vorlage `ShopiBag-Einkaufslisten.json` (`{"format":"shopibag-lists-v1","lists":[]}`) zum Herunterladen an. Bei leerer Vorlage einen Listennamen eingeben, bei bestehender Datei den Link einfügen, um alle enthaltenen Listen zu verbinden. Optional „Zusätzlich eine neue Liste in dieser Datei anlegen“ aktivieren. Vorhandene Exporte im Format `shopibag-list-v1` werden ebenfalls erkannt. Nach der Google-Anmeldung kann eine zusätzliche Dateifreigabe per Google Picker nötig sein; dabei genau die verlinkte Datei auswählen. Auf weiteren Geräten denselben Link verwenden. Neu hinzugekommene Listen über erneutes Verbinden des Links übernehmen. Eine lokale Löschung entfernt keine Liste aus der Drive-Datei. Eine andere Person muss mit ihrem eigenen Google-Konto Bearbeitungsrechte besitzen. Die leere Vorlage ist absichtlich nicht öffentlich beschreibbar: Freigabelinks ersetzen keine OAuth-Autorisierung.

Die App nutzt nur `drive.file`, speichert das Zugriffstoken im Arbeitsspeicher und verlangt nach Ablauf/Neustart eine erneute Autorisierung. Sync findet bei geöffneter Einkaufslistenansicht ungefähr alle 10 Sekunden statt; manuelle Synchronisation ist zusätzlich möglich. Offline-Änderungen bleiben lokal gespeichert. Beim Abgleich werden Produkt-IDs, Änderungszeiten und Löschmarkierungen zusammengeführt. Bei gleichzeitigen Änderungen desselben Produkts gewinnt die neuere Änderung, mit deterministischer Tie-Break-Regel. Google Drive ist keine transaktionale Datenbank: gleichzeitige Ganzdatei-Updates sind nicht garantiert konfliktfrei, und der Abgleich hängt von Gerätezeit und erneuter Erreichbarkeit beider Geräte ab. Keine Karten, Passwörter oder Produktkataloge werden an Drive gesendet. Listen und deren JSON-Dateien sind nicht Ende-zu-Ende-verschlüsselt. Verbindungen trennen löscht keine Cloud-Dateien oder Freigaben. Vor einem öffentlichen Rollout Datenschutzerklärung (Abschnitt 6a) und OAuth-Konfiguration prüfen.

### Versionswechsel

Bestehende personalisierte Impressums-, Datenschutz- und Lizenzangaben sowie `.github/workflows/deploy.yml` beibehalten; den neuen Datenschutzabschnitt bei Bedarf manuell übernehmen. Die Karten- und Tresorspeicher werden nicht migriert oder gelöscht. Einkaufslisten verwenden einen eigenen LocalStorage-Schlüssel (`shopibag-shopping-v1`).

### Navigation (v4.4)

Einkauf und Tasche sind separate Ansichten. Seit v4.8 befindet sich die Aktion „Hinzufügen“ ausschließlich in Tasche → Alle Karten; Favoriten sind eine interne Taschenansicht. Geteilte Einkaufslisten öffnen nach dem Import den Einkauf-Tab.

### Kompakte Einkaufslisten (v4.6)

Die Einkauf-Ansicht zeigt nur eine Überschrift, die Produktsuche und die aktuellen Produkte. Alle Listenaktionen sind im Drei-Punkte-Menü oben rechts: neue Liste, Vorlagen, Häkchen zurücksetzen, Erledigte entfernen, Text/JSON teilen, Import, Google Drive und Löschen. Bei mehreren Listen bleibt eine kompakte Auswahl sichtbar. Die Suche filtert vorhandene Listenprodukte und bietet passende Katalogprodukte zum direkten Hinzufügen an. Enter fügt einen neuen Namen unmittelbar nur zur Einkaufsliste hinzu. Ein Kreuz entfernt Produkte direkt. Langes Drücken (500 ms) auf ein Produkt blendet Bearbeiten (Menge und Notizen) und bei noch nicht im Katalog vorhandenen Produkten zusätzlich die Option zum freiwilligen Speichern im Katalog ein. Dort sind Kategorie und Twemoji-Symbol wählbar. Der blaue Katalogbutton rechts neben der Suche öffnet die vollständige Touch-Auswahl mit Kategorienfiltern, Suche, Katalogbearbeitung und Auswahl übernehmen. Die bisherigen kombinierten Standardkategorien werden in Haushalt, Drogerie, Baumarkt und Sonstiges getrennt; Brot & Backwaren wird zu Brot & Backen. Eigene Produkte bleiben erhalten. Android-Zurück schließt zuerst die Zusatzansicht oder den Dialog. Die untere Hauptnavigation und alle anderen Tabs bleiben erhalten.

### Mehrere Listen und Listenfilter (v4.7)

Die kompakte Listenauswahl mit kleinem Plus steht im Einkauf-Tab immer bereit. Jede Liste speichert eigene Produkte, Mengen, Notizen und Häkchen. Der Filterbutton zwischen Suche und Katalog öffnet die kombinierbaren Kategorie- und Statusfilter (Alle, Offen, Erledigt). Nur Kategorien der aktuellen Liste werden angeboten; freie Produkte ohne Zuordnung erscheinen unter Sonstiges. Filter verändern keine gespeicherten Produkte. Beim manuellen Listenwechsel werden sie zurückgesetzt. Kategorien neuer Listeneinträge werden auch im JSON gespeichert; ältere Einträge werden anhand des lokalen Katalogs zugeordnet. Bestehende JSON-Dateien bleiben lesbar. Keine neuen Abhängigkeiten.

### Kompakte Hauptnavigation (v4.8)

Die untere Navigation enthält nur Einkauf, Tasche und Tresor. In Tasche wechseln „Alle Karten“ und „Favoriten“ die Ansicht; die Suche, Kategorienfilter und Mehrfachauswahl bleiben erhalten. Neue Karten werden über „Hinzufügen“ in Alle Karten angelegt. Das Profil ist weiterhin über das Zahnrad im oberen Banner erreichbar. Keine Datenmigration.

### Kompaktes Taschenmenü (v4.9)

In Tasche → Alle Karten liegen PDF-/JSON-Import und -Export im Drei-Punkte-Menü neben „Hinzufügen“. Der gezeichnete Bienen-Schriftzug und der ursprüngliche Begrüßungsbanner bleiben erhalten. Im Mehrfachauswahlmodus gibt es oben „Alle auswählen“, „Auswahl leeren“ und „Exportieren“. „Alle auswählen“ markiert in Alle Karten den gesamten Kartenbestand und in Favoriten alle Favoriten, auch außerhalb eines aktiven Such- oder Kategorienfilters. Nicht sichtbare markierte Karten werden ausdrücklich angezeigt. Der Exportdialog übernimmt die markierten Karten; die bisherigen unteren Sammelaktionen und die Löschbestätigung bleiben erhalten. Android-Zurück schließt auch das Taschenmenü. Keine Datenmigration oder neuen Abhängigkeiten.
