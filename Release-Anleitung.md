# Neue Version veröffentlichen

Stand: v2.66. So kommt eine neue Version als Update zu allen Nutzern der GitHub-Version.

1. Die neue Version ist in `main` gemergt (Claude merged nach grünem Build selbst und schickt dann den Link).
   Wichtig: erst **nach** dem Merge veröffentlichen, sonst zeigt der Tag auf alten Code.
2. Den vorausgefüllten Link öffnen, z. B. für v2.66:
   https://github.com/huberbernd/ValutaCheck/releases/new?tag=v2.66&target=main&title=ValutaCheck%20v2.66
   Tag (`v<versionName>`), Ziel `main` und Titel sind schon eingetragen.
3. **Publish release** antippen.
4. Unter **Actions** startet „APK bauen“. Nach ca. 5 Min. hängt `ValutaCheck-<Version>.apk` am Release.
   Der Lauf bricht mit einer Meldung ab, wenn der Tag nicht zu `versionName` passt oder kein Signier-Schlüssel eingerichtet ist.
5. Die App (GitHub-Version) prüft höchstens einmal am Tag. In den Einstellungen erscheint dann
   „Update auf vX.YY verfügbar“. Antippen lädt die APK in der App und öffnet das Installationsfenster von Android.

Wenn ein Tag falsch gesetzt wurde: Release löschen **und** auf der Seite „Tags“ den Tag löschen („…“ → Delete tag).
Nur das Release zu löschen reicht nicht, beim nächsten Veröffentlichen würde der alte Tag wiederverwendet.
Kann der Tag nicht gelöscht werden, die nächste Versionsnummer verwenden.

Voraussetzungen (einmalig, bereits erledigt): Repository öffentlich, Secrets `VC_KEYSTORE_BASE64`,
`VC_KEYSTORE_PASSWORD`, `VC_KEY_ALIAS`, `VC_KEY_PASSWORD` eingerichtet.
