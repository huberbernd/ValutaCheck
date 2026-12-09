# Update-Test: v2.09 → v2.10

Voraussetzung: v2.09 ist auf dem Handy installiert (Einstellungen → oben unter dem Logo steht „ValutaCheck - V 2.09“),
das Repository ist öffentlich, die Signier-Secrets sind eingerichtet.

1. Inhalt von ValutaCheck-v2.10 hochladen (inkl. `.github/workflows/build.yml`), warten bis „APK bauen“ grün ist.
2. Repo-Startseite → **Releases** → **Draft a new release**.
3. **Choose a tag** → `v2.10` eintippen → **Create new tag on publish**. Target: der Branch mit dem neuen Code (main).
4. **Publish release**. Unter „Actions“ startet ein neuer Lauf; nach ca. 5 Min. hängt `ValutaCheck-2.10.apk` am Release.
5. Am Handy ValutaCheck ganz schließen (aus den letzten Apps wegwischen) und neu öffnen.
6. ca. 10 Sekunden warten, dann Einstellungen öffnen und ganz nach unten scrollen:
   unter „Über die App“ steht „Update vom 09.12.2026 verfügbar“.
7. Tippen → Browser lädt die APK → öffnen → „Aktualisieren“. Danach zeigt die App „V 2.10“, Einstellungen bleiben erhalten.

Wichtig: Die App prüft nach einer erfolgreichen Abfrage erst 24 Stunden später wieder.
Wurde schon ein Release v2.09 veröffentlicht und die App danach geöffnet, erscheint der Knopf erst am nächsten Tag
(oder nach Android-Einstellungen → Apps → ValutaCheck → Speicher → „Speicher leeren“, das löscht aber auch die Einstellungen).
Solange es noch kein Release gibt, prüft die App bei jedem Start erneut.
