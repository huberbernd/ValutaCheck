# ValutaCheck – Währungsumrechner für Android

Werbefreier Währungsumrechner für Android – Kotlin + Jetpack Compose.

## Funktionen
- Beliebig viele Währungen in einer Liste, über 150 Währungen mit Flaggen; beim ersten Start passend zum Land des Geräts vorausgewählt (BTC zuerst)
- Zeile antippen → Betrag in dieser Währung eingeben, alle anderen rechnen live um
- Währungscode, ▾ oder **+** oben antippen → Mehrfachauswahl: Währungen hinzufügen oder entfernen (Tabs Währungen/Krypto mit Anzahl)
- Nach links wischen → Chart (BTC → USD), nach rechts wischen oder ⚙ → Einstellungen; Chart-Symbol in einer Zeile → Kursverlauf dieser Währung
- Zeile lange drücken und ziehen → sortieren; auf den Papierkorb ziehen → entfernen
- TalkBack: im Aktionsmenü jeder Zeile Nach oben, Nach unten, An den Anfang, Entfernen, Kursverlauf
- Rechnermodus (+ − × ÷, Punkt vor Strich), „=“ übernimmt das Ergebnis
- %-Taste (Gebühr an/aus), Tastatur ausblenden, Löschtaste (lange drücken = alles löschen)
- Kursverlauf-Diagramm mit festen Zeiträumen bis Max (ab 2000) und eigenem Zeitraum (Von/Bis), Hoch/Tief/Schnitt; nur „Von“ = ein einzelner Tag mit Tagesverlauf (heute mit Uhrzeit, Krypto stündlich); Währungspaar über ▾ wählen, ⇄ tauscht die Richtung – Quellen: fawazahmed0, EZB (Frankfurter), Nationalbank Belarus, für Krypto Binance/Kraken
- „Vergleichen“ (im Chart nach links wischen): bis zu 6 Währungen als %-Verlauf mit Rangliste, auch für einen einzelnen Tag; Chart und Vergleich als Bild teilen oder speichern
- 3 Startbildschirm-Widgets (Liste, Schnellrechner, Kompakt), Aktualisierung etwa alle 30 Minuten; unter „Theme bearbeiten“ eigene Widget-Farben (Text, Akzent) und Icons an/aus
- Plausibilitätsprüfung: weicht ein neuer Kurs stark ab (Währungen > 20 %, Krypto > 40 %), muss eine zweite Quelle ihn bestätigen, sonst bleibt der alte Kurs mit dem Hinweis „Kurs ungeprüft“
- Kursalarme: im Chart über die Glocke anlegen (steigt über, fällt unter, ± % in 24 Std.), mehrere pro Paar, Übersicht unter Einstellungen → Kursalarme, Prüfung etwa alle 30 Minuten im Hintergrund; Krypto-Alarme melden bei jedem neuen Erreichen, „Erneut in 1 Std.“ (Währungen: „Erneut in 1 Tag“)
- Kursquellen:
  - **Marktkurs** (Mittelkurs) – fawazahmed0 currency-api, Fallback open.er-api.com
  - **Notenbanken (Auswahlliste)** – offizielle Tageskurse von EZB, NBRB, Bank of Russia, NBP, NBU, ČNB, BNR, TCMB, NBK, NBG, CBU, CBAR, BNM, NBKR, Bank of Canada, Bank of Israel, Bank Negara Malaysia, Reserve Bank of Australia, Bank Indonesia sowie über Frankfurter CFETS (China), FBIL (Indien) und Bank of Thailand; fehlende Währungen per Marktkurs, Fallback auf gespeicherte Notenbankkurse bzw. Marktkurs
- Offline-Modus mit zuletzt gespeicherten Kursen, Nachkommastellen einstellbar (0/2/3/4/5/6)
- 4 runde Schnellwahl-Buttons oben (z. B. 10/25/50/100): Antippen übernimmt den Wert in die aktive Währung, lange drücken = Wert ändern
- Kopfzeile mit zwei Blasen: „Währungen vom …“ / „Krypto Livekurse · vor X Min.“ (antippen = aktualisieren) und Gebühr (Menü mit 0/1/1,5/2/3 % und −/+ in 0,1-%-Schritten)
- Aussehen einstellbar: 6 Theme-Vorlagen, 8 Akzentfarben, Landschaftsbilder, einfarbig oder eigenes Foto, Schriftgröße 70–115 %
- Liste herunterziehen = Kurse aktualisieren
- 30 Kryptowährungen (BTC, ETH, USDT, SOL, XRP, DOGE, TON …) mit Live-Kursen (Powered by CoinGecko, höchstens alle 10 Minuten; Ausweichquelle Binance)
- Eigene Hex-Farben für Akzent, Hintergrund, Zeilen, Tastenfeld, Text sowie Hintergrund und Karten der Einstellungsseite, mit Farbwähler
- Deckkraft des Hintergrundbildes sowie der Buttons und Blasen einstellbar; „Theme/Widget zurücksetzen“ stellt alles davon wieder auf Standard
- App-Sprache wählbar: 31 Sprachen (Deutsch, English, Русский, Беларуская, Українська, Polski, Lietuvių, Latviešu, Eesti, Français, Español, Italiano, Português, Nederlands, Türkçe, Čeština, Magyar, Română, Български, Ελληνικά, Svenska, Suomi, Қазақша, ქართული, 中文, 日本語, 한국어, العربية, עברית, हिन्दी, Tiếng Việt) – Währungsnamen erscheinen automatisch in der gewählten Sprache
- Freiwillige Bitcoin-Spende mit QR-Code, Kopieren und „In Wallet öffnen“ (nur GitHub-Version)
- Update-Karte in den Einstellungen (nur GitHub-Version): „Update auf vX.YY verfügbar“, Antippen lädt und installiert die neue Version
- Rechtliches in den Einstellungen: Datenquellen mit Namensnennung, Haftungsausschluss, Datenschutz, Impressum/Kontakt (Angaben in `ui/Contact.kt`), Open-Source-Lizenzen
- Keine Werbung, kein Tracking, keine Google-Dienste

## Zwei Varianten
| Variante | Spendenbereich | Gedacht für |
|---|---|---|
| `github` | ja | direkte APK (GitHub, eigene Webseite) |
| `play` | nein | Google Play (Zahlungsrichtlinie) |

Der GitHub-Workflow baut beide: Artefakt **ValutaCheck-APK-mit-Spende** und **ValutaCheck-PlayStore-Version** (APK + AAB).
Datenschutzerklärung: siehe `PRIVACY.md` (vor Veröffentlichung Name/Anschrift/E-Mail eintragen).

## APK bauen

### Variante A – ohne PC, über GitHub (kostenlos)
1. Neues Repository auf github.com anlegen und den Inhalt dieses Ordners hochladen
   (inkl. des versteckten Ordners `.github`).
2. Reiter **Actions** → Workflow „APK bauen“ läuft automatisch (ca. 5 Min.).
3. Im fertigen Lauf unter **Artifacts** „ValutaCheck-APK-mit-Spende“ herunterladen, entpacken,
   `ValutaCheck-<Version>-github-release.apk` auf dem Handy installieren („Unbekannte Apps installieren“ erlauben).

### Signieren (Pflicht für Google Play und für Updates)
Ohne eigenen Schlüssel signiert der Workflow mit einem Debug-Schlüssel, der bei jedem Lauf neu entsteht –
dann lässt sich keine neue Version über eine alte installieren. Einmalig einrichten:

1. Schlüssel erzeugen (am PC mit Java, z. B. in Android Studio unter *Build → Generate Signed Bundle/APK → Create new*, oder):
   `keytool -genkeypair -v -keystore valutacheck-release.jks -alias valutacheck -keyalg RSA -keysize 4096 -validity 10000`
2. Datei und beide Passwörter **sicher aufbewahren** (Passwort-Manager + Backup). Verlust = keine Updates mehr außerhalb von Play.
3. Datei als Text umwandeln: `base64 -w0 valutacheck-release.jks > keystore.txt` (Windows PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("valutacheck-release.jks")) > keystore.txt`)
4. Im GitHub-Repository unter *Settings → Secrets and variables → Actions* vier Secrets anlegen:
   `VC_KEYSTORE_BASE64` (Inhalt von keystore.txt), `VC_KEYSTORE_PASSWORD`, `VC_KEY_ALIAS` (z. B. `valutacheck`), `VC_KEY_PASSWORD`.
5. Workflow neu starten – im Log steht „Release-Schlüssel gefunden.“

Die `.jks`-Datei nie ins Repository hochladen (steht in `.gitignore`).

### Neue Version veröffentlichen (Update-Hinweis in der App)
Die GitHub-Version der App prüft höchstens einmal am Tag das neueste Release dieses Repositorys
(`api.github.com/repos/<besitzer>/<repo>/releases/latest`). Ist es neuer als die installierte Version,
erscheint in den Einstellungen die Karte „Update auf vX.YY verfügbar“. Ab v2.21 lädt Tippen die APK direkt in der App
(Fortschritt auf der Karte) und öffnet dann das Installationsfenster von Android (einmalig Erlaubnis „Unbekannte Apps installieren“,
Berechtigung `REQUEST_INSTALL_PACKAGES` nur im Flavor `github`). Nach dem Update die App neu öffnen, ein automatischer Neustart ist nicht möglich.
Das Repository muss **öffentlich** sein, sonst findet die App kein Release. Die Play-Version zeigt nie einen Hinweis.

1. Neuen Code hochladen und warten, bis „APK bauen“ grün ist.
2. Rechts auf der Repo-Startseite **Releases → Draft a new release** (bzw. *Create a new release*).
3. **Choose a tag** → genau `v<versionName>` eintippen, z. B. `v2.09` → *Create new tag on publish*.
4. Titel und Text nach Wunsch, dann **Publish release**.
5. Der Workflow startet erneut und hängt nach ca. 5 Min. `ValutaCheck-<Version>.apk` an das Release an.
   Abbruch mit Meldung, wenn kein eigener Signier-Schlüssel eingerichtet ist oder der Tag nicht zur Version passt.

### Tests
`gradle testPlayReleaseUnitTest` – prüft Rechner, Zahlenformat und Datumsangaben; läuft im Workflow automatisch mit.

### Variante B – Android Studio
1. Ordner in Android Studio öffnen (File → Open), Gradle-Sync abwarten.
2. Build → Build App Bundle(s)/APK(s) → Build APK(s), oder direkt per ▶ aufs Handy.

Kommandozeile: `./gradlew assembleGithubRelease` → `app/build/outputs/apk/github/release/ValutaCheck-<Version>-github-release.apk`

## Logo
Punktmatrix-Logo „VC“ (wie eine Börsen-Laufschrift) mit versetzten Wechselpfeilen in Schwarz-Weiß, eigene Gestaltung (keine Schrift-Lizenz nötig). Play-Store-Symbol: `store/ValutaCheck-icon-512.png`.
