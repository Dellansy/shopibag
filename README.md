# ShopiBag 2.0 🐝

Eine mobile React-PWA für deine persönlichen QR-Bilder, Kundenkarten, Coupons und Gutscheine. Ohne Backend, Benutzerkonto oder externe Ressourcen. Speicherung per IndexedDB im Browser; App-Ressourcen werden durch einen Service Worker offline bereitgestellt.

## Schnell ausprobieren (Desktop)

1. ZIP entpacken.
2. Im Projektordner `npm run dev` ausführen (Node.js erforderlich, für die beigefügte Vorschau keine Installation von Abhängigkeiten nötig).
3. `http://localhost:5173` im Browser öffnen.

Der mitgelieferte Ordner `dist/` enthält eine offline erstellte Vorschau mit der in der Erstellungsumgebung verfügbaren React-Version 16.0.0. Für die Veröffentlichung empfiehlt sich der reguläre Build mit React 18.3.1 aus dem package.json:

```bash
npm install
npm run build
npm run preview
```

## Auf dem Handy installieren

Den nach `npm run build` erzeugten Ordner `dist/` als statische Website auf einem HTTPS-Webhost veröffentlichen (z. B. GitHub Pages, Netlify oder einen eigenen Webserver). Der Inhalt von `dist/` ist das Webroot-Verzeichnis. Das Projekt verwendet relative Pfade und funktioniert auch in Unterverzeichnissen, sofern deren URL mit `/` endet.

- Android / Xiaomi: Website in Chrome öffnen, Installieren im Banner oder im Browser-Menü auswählen.
- iPhone: Website in Safari öffnen, Teilen → Zum Home-Bildschirm.
- Die erste Nutzung muss online erfolgen, damit der Service Worker sämtliche App-Dateien speichern kann.

## Neuerungen in Version 2.0

- Die Website zeigt nur die Installationsseite. Kartenverwaltung und Zugriff auf IndexedDB werden erst im Standalone-Modus (Start über das installierte App-Symbol) freigeschaltet. Das Installationsereignis allein schaltet den Browser nicht frei.
- Optionales Ablaufdatum: gültig einschließlich des angegebenen Tages; danach sind QR-Bild und Code in der Einlöseansicht ausgeblendet. Bearbeiten und Löschen bleiben möglich.
- Optionaler Gutschein-Code/PIN mit Passwortfeld und Anzeigen/Verbergen; eine Karte kann auch nur einen Code ohne Bild enthalten.
- Eigene Kategorien und vier lokal gespeicherte Farbthemen: Blau (Standard), Pink, Grün, Weiß/Schwarz.
- Neue Bienen-Wortmarke und App-Icons. Alte Karten und Sicherungen bleiben kompatibel.

Die Installationssperre ist eine UI-/Kontextprüfung, keine Sicherheitsgrenze gegenüber Entwicklerwerkzeugen oder Zugriff auf Browserdaten. Passwortfelder sind Sichtschutz, keine Verschlüsselung. Bilder und Codes in IndexedDB und Sicherungen sind nicht verschlüsselt. Screenshots, die einen Code enthalten, werden nicht automatisch geschwärzt.

## Daten

Die Bilder werden unverändert als lokale Data-URLs in IndexedDB gespeichert. Es werden keine Bilder an einen Server übertragen. Sie lassen sich auch offline anzeigen. Kategorien, Farben, Suche, Favoriten, Bearbeiten und Löschen sind vorhanden. Unter Einstellungen lassen sich Sicherungen exportieren und importieren. Der Import ergänzt vorhandene Karten; wiederholter Import erzeugt Duplikate. Bei Browserdatenlöschung, Speicherdruck oder Gerätewechsel können lokale Daten verloren gehen; deshalb regelmäßig Sicherungen erstellen. Die JSON-Sicherung enthält die Bilder unverschlüsselt, also sicher aufbewahren. Browser und installierte App können je nach Plattform unterschiedliche Speicherbereiche verwenden.

## Projektstruktur

- `src/app.js` – React-Komponenten, Datenverwaltung und Bedienlogik
- `src/styles.css` – mobile Oberfläche
- `public/` – HTML, Manifest, App-Symbole, Service Worker
- `scripts/` – Build und lokaler HTTP-Server
- `dist/` – mitgelieferte ausführbare Vorschau

## Prüfstatus

JavaScript-Syntax wurde mit Node.js geprüft. Ein simulierter React-Render-Test prüft die gesperrte Landingpage ohne Datenbankzugriff, Formular, eigene Kategorien, Themen, Code-Sichtschutz und Ablaufstatus. Der lokale HTTP-Server und die statischen Dateien sind separat überprüfbar. Die Browser-Testumgebung sperrt Navigation zu localhost und zu lokalen Dateien; deshalb konnten die Funktions- und Installationstests nicht vollständig durchgeführt werden. Der Abruf der aktuellen npm-Pakete war in der Erstellungsumgebung ebenfalls nicht möglich; die beigefügte Vorschau verwendet deshalb eine ältere lokal verfügbare React-Version. Kein öffentliches Hosting eingerichtet.
