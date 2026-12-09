# Neue Version veröffentlichen (GitHub Releases)

Einmalig: Das Repository muss **öffentlich** sein, sonst findet die App kein Release.
Der Signier-Schlüssel (Secrets) muss eingerichtet sein, sonst bricht das Release ab.

1. Neuen Code hochladen (inkl. `.github/workflows/build.yml`) und warten, bis „APK bauen“ grün ist.
2. Auf der Repo-Startseite rechts **Releases** → **Draft a new release**.
3. **Choose a tag** → genau `v` + Versionsnummer eintippen, z. B. `v2.09` → **Create new tag on publish**.
4. Titel und Beschreibung nach Wunsch, dann **Publish release**.
5. Der Workflow läuft erneut (ca. 5 Min.) und hängt `ValutaCheck-2.09.apk` an das Release an.

Ab dann sehen alle mit einer älteren GitHub-Version (ab v2.09) innerhalb eines Tages unter
„Über die App“ den Knopf „Update vom <Datum> verfügbar“. Tippen lädt die APK im Browser,
die Installation übernimmt die bestehende App samt Einstellungen.

Hinweis: v2.09 selbst ist die erste Version mit Update-Hinweis. Wer noch v2.08 oder älter hat,
muss einmal von Hand aktualisieren.
