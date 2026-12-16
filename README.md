# 🐝 ShopiBag

**Kleine Biene. Große Ordnung.**

ShopiBag ist eine kostenlose, installierbare Progressive Web App (PWA) für
Kundenkarten, QR-Codes, Barcodes, Coupons und Gutscheine. Sie vereint eine
digitale Einkaufstasche mit einem separaten, verschlüsselten Passwort-Tresor.
Die App läuft ohne eigenes Backend, Benutzerkonto oder Cloud-Datenbank. Karten
und Tresordaten werden lokal auf dem jeweiligen Gerät gespeichert.

## Funktionen

- Kundenkarten, Coupons, Gutscheine und Geschenkkarten mit Bildern, Website,
  Ablaufdatum und optionalem verdecktem Code verwalten.
- QR-Codes automatisch erkennen und zuschneiden; bei unterstützten Browsern
  auch Barcodes, sonst manueller Zuschnitt.
- Suche, Favoriten, eigene Kategorien und vier Farbthemen; unbenutzte Kategorien
  lassen sich löschen. Unter Profil → Kategorien verwalten lässt sich jede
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

## Version 4.1.0

Neu: individuell sichtbare Kategorienfilter in Tasche und Favoriten. Die
Einstellung bleibt lokal gespeichert; alle Kategorien bleiben zuordenbar.
„Alle“ bleibt immer sichtbar. Keine Änderung an Karten oder Tresor.

## Version 4.0.0

Neu: strukturierte README, Lizenzentwurf, Drittanbieter-Hinweise und Lizenzlink
auf der Landingpage und im Profil. Keine Änderung an Karten- oder Tresordaten.
Frühere Entwicklungsnotizen: [CHANGELOG.md](CHANGELOG.md).
