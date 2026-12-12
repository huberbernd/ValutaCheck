# Datenschutzerklärung – ValutaCheck

*Stand: Dezember 2026 (App-Version 2.66)*

**Verantwortlich:** [Vor- und Nachname], [Anschrift], [E-Mail-Adresse]
*(Bitte vor der Veröffentlichung ausfüllen – dieselben Angaben auch in `app/src/main/java/de/valutacheck/ui/Contact.kt` eintragen.)*

## Kurzfassung
Die App erhebt, speichert und übermittelt **keine personenbezogenen Daten** an den Entwickler. Sie enthält keine Werbung, kein Tracking, keine Analyse-Dienste und keine Konten.

## Daten auf dem Gerät
Einstellungen (ausgewählte Währungen, Farben einschließlich Widget-Farben, Sprache, Schnellwahl-Werte), Kursalarme, zuletzt geladene Wechselkurse, gespeicherte Kursverläufe und ein optional selbst ausgewähltes Hintergrundfoto werden ausschließlich lokal im App-Speicher des Geräts abgelegt. Sie werden **nicht** in die Android-Cloud-Sicherung (Google Drive) aufgenommen und nicht auf ein neues Gerät übertragen. Beim Deinstallieren der App werden sie gelöscht.

Das Foto wird über die Android-Fotoauswahl gewählt; die App erhält keinen Zugriff auf andere Bilder. Es wird verkleinert in den App-Speicher kopiert.

## Bild-Export
Im Chart und im Kursvergleich kann ein Bild erstellt werden. Es wird nur dann
- über das Android-Teilen-Menü an eine App deiner Wahl übergeben (vorher kurz im App-Cache abgelegt) oder
- in die Galerie (Ordner „Pictures/ValutaCheck“) gespeichert,

wenn du das ausdrücklich auswählst. Was die gewählte App mit dem Bild macht, liegt außerhalb von ValutaCheck.

## Abruf von Wechselkursen
Um aktuelle und historische Kurse anzuzeigen, ruft die App öffentlich zugängliche Dateien bzw. Schnittstellen folgender Anbieter ab:

- jsDelivr CDN und Cloudflare Pages (fawazahmed0 exchange-api)
- ExchangeRate-API (open.er-api.com) – nur als Ausweichquelle
- Frankfurter (api.frankfurter.dev / api.frankfurter.app) – Referenzkurse der Europäischen Zentralbank; nur wenn als Kursquelle gewählt auch die über Frankfurter bereitgestellten Kurse von CFETS (China), FBIL (Indien) und Bank of Thailand
- Nationalbank der Republik Belarus (api.nbrb.by) – für ältere Kursverläufe
- CoinGecko (api.coingecko.com) – aktuelle Kryptokurse, höchstens alle 10 Minuten
- Binance (data-api.binance.vision, api.binance.com) und Kraken (api.kraken.com) – Kursverlauf von Kryptowährungen; Binance außerdem als Ausweichquelle für aktuelle Kryptokurse
- nur wenn in den Einstellungen als Kursquelle gewählt: die Server der jeweiligen Notenbank (EZB, Bank of Russia, NBP, NBU, ČNB, BNR, TCMB, NBK, NBG, CBU, CBAR, BNM, NBKR, Bank of Canada, Bank of Israel, Bank Negara Malaysia, Reserve Bank of Australia, Bank Indonesia)

Dabei werden technisch bedingt die **IP-Adresse** und übliche Verbindungsdaten (z. B. Zeitpunkt, Kennung „ValutaCheck-Android“ im User-Agent) an den jeweiligen Server übertragen. Es werden keine Kennungen, keine Standortdaten und keine Inhalte der App mitgesendet. Alle Verbindungen sind verschlüsselt (HTTPS). Für die Verarbeitung durch diese Anbieter gelten deren eigene Datenschutzbestimmungen. Rechtsgrundlage ist Art. 6 Abs. 1 lit. f DSGVO (Bereitstellung der Kernfunktion).

**Server außerhalb der EU:** Einige dieser Anbieter betreiben ihre Server außerhalb der Europäischen Union, unter anderem in den USA (z. B. Cloudflare, jsDelivr, CoinGecko, Kraken) sowie in den Ländern der genannten Notenbanken (u. a. Russland, Belarus, Kasachstan, Usbekistan, Aserbaidschan, Kirgisistan, Georgien, Türkei, Ukraine, Moldau, Kanada, Israel, Malaysia, Australien, Indonesien). Für einige dieser Länder gibt es keinen Angemessenheitsbeschluss der EU-Kommission. Die App baut die Verbindung direkt von deinem Gerät auf; übertragen werden dabei nur die IP-Adresse und die Verbindungsdaten. Notenbank-Server werden nur kontaktiert, wenn du die jeweilige Notenbank als Kursquelle auswählst.

## Update-Prüfung (nur Version außerhalb von Google Play)
Die direkt installierte Version fragt höchstens einmal am Tag bei GitHub (api.github.com, GitHub Inc., USA) nach, ob eine neuere Version veröffentlicht wurde. Übertragen werden dabei nur die IP-Adresse und die Verbindungsdaten, keine Kennungen oder App-Inhalte. Rechtsgrundlage: Art. 6 Abs. 1 lit. f DSGVO (berechtigtes Interesse, auf Sicherheits- und Fehlerbehebungen hinzuweisen). Die Google-Play-Version führt diese Prüfung nicht durch.

Tippst du auf die Update-Karte, lädt die App die neue Version (APK-Datei) direkt von GitHub (github.com und der Dateiserver von GitHub, GitHub Inc., USA) in ihren eigenen Zwischenspeicher und öffnet dann das Installationsfenster von Android. Übertragen werden dabei ebenfalls nur IP-Adresse und Verbindungsdaten. Die Datei wird nach dem Update automatisch gelöscht.

## Startbildschirm-Widgets
Wenn du ein Widget auf dem Startbildschirm platzierst, lädt die App die Kurse etwa alle 30 Minuten neu, solange das Gerät aktiv ist. Dabei gelten dieselben Angaben wie oben.

## Kursalarme
Kursalarme (Währungspaar, Bedingung, Zielwert und die zuletzt geprüften Kurse des Paares, auch mehrere pro Paar) werden nur auf dem Gerät gespeichert. Solange mindestens ein Alarm aktiv ist, lädt die App etwa alle 30 Minuten im Hintergrund die Kurse (Android kann das im Stromsparmodus verschieben) und prüft die Alarme auf dem Gerät. Dabei werden dieselben Server wie oben abgerufen; es werden keine Alarme, Zielwerte oder Kennungen an einen Server gesendet. Die Benachrichtigung erzeugt Android lokal auf dem Gerät, es wird kein Push-Dienst verwendet.

## Berechtigungen
- **Internet** und **Netzwerkstatus** – zum Laden der Kurse und um große Downloads nur im WLAN zu starten
- **Benachrichtigungen** – nur für Kursalarme; ab Android 13 fragt die App beim ersten gespeicherten Alarm nach der Erlaubnis
- **Nach dem Neustart ausführen** – damit die Prüfung der Kursalarme nach einem Neustart des Handys weiterläuft
- **Apps installieren** (nur Version außerhalb von Google Play) – um ein Update, das du antippst, selbst zu installieren. Android fragt dafür einmalig nach der Erlaubnis „Unbekannte Apps installieren“
- **Speicher schreiben** – nur unter Android 8 und 9 und nur, wenn du ein Chart- oder Vergleichsbild in die Galerie speicherst (ab Android 10 ohne Berechtigung)

## Freiwillige Spende (nur Version außerhalb von Google Play)
Die App zeigt eine Bitcoin-Adresse an. Eine Spende erfolgt ausschließlich außerhalb der App über eine Wallet deiner Wahl; die App selbst verarbeitet keine Zahlungsdaten.

## Deine Rechte
Da der Entwickler keine personenbezogenen Daten erhält, können zu deiner Person keine Daten beauskunftet, berichtigt oder gelöscht werden. Bei Fragen wende dich an die oben genannte Kontaktadresse. Du hast das Recht, dich bei einer Datenschutz-Aufsichtsbehörde zu beschweren, zum Beispiel bei der Behörde deines Wohnorts.

---

# Privacy Policy – ValutaCheck

*Last updated: December 2026 (app version 2.66)*

**Controller:** [Full name], [Address], [E-mail address]

The app does **not collect, store or transmit any personal data** to the developer. It contains no ads, no tracking, no analytics and no accounts.

**On-device data:** settings (including widget colours), rate alerts, the last loaded exchange rates, stored rate history and an optionally selected background photo are stored only locally on the device. They are excluded from Android cloud backup and device-to-device transfer and are deleted when the app is uninstalled.

**Image export:** a chart or comparison image is only shared via the Android share menu or saved to the gallery (Pictures/ValutaCheck) when you choose to.

**Exchange-rate requests:** to show current and historical rates, the app requests public data from jsDelivr / Cloudflare Pages (fawazahmed0 exchange-api), ExchangeRate-API (open.er-api.com, fallback only), Frankfurter (ECB reference rates), the National Bank of the Republic of Belarus (api.nbrb.by), CoinGecko (crypto prices, at most every 10 minutes), Binance and Kraken (crypto price history; Binance also as fallback for crypto prices) and, only if selected as rate source, the servers of the chosen central bank (ECB, Bank of Russia, NBP, NBU, ČNB, BNR, TCMB, NBK, NBG, CBU, CBAR, BNM, NBKR, Bank of Canada, Bank of Israel, Bank Negara Malaysia, Reserve Bank of Australia, Bank Indonesia) or, for CFETS (China), FBIL (India) and the Bank of Thailand, Frankfurter (api.frankfurter.dev). For technical reasons, these servers receive your IP address and standard connection data. No identifiers, location data or app content are sent. All connections use HTTPS. The providers' own privacy policies apply. Legal basis: Art. 6(1)(f) GDPR.

**Update check (version outside Google Play only):** the directly installed version asks GitHub (api.github.com, GitHub Inc., USA) at most once a day whether a newer version has been published. Only your IP address and standard connection data are transmitted, no identifiers or app content. Legal basis: Art. 6(1)(f) GDPR. The Google Play version does not perform this check. If you tap the update card, the app downloads the new version (APK file) directly from GitHub (github.com and GitHub's file server, GitHub Inc., USA) into its own cache and then opens the Android installer; again only your IP address and connection data are transmitted. The file is deleted automatically after the update.

**Servers outside the EU:** some providers operate servers outside the European Union, including the USA and the countries of the central banks listed (e.g. Russia, Belarus). Some of these countries have no EU adequacy decision. The connection is made directly from your device; only your IP address and connection data are transmitted.

**Widgets:** home-screen widgets reload rates about every 30 minutes while the device is active.

**Rate alerts:** rate alerts (currency pair, condition, target value and the pair's last checked rates; several per pair possible) are stored only on the device. While at least one alert is active, the app reloads rates in the background about every 30 minutes (Android may delay this in battery saver mode) and checks the alerts on the device. The same servers as above are contacted; no alerts, target values or identifiers are sent to any server. Notifications are created locally by Android; no push service is used.

**Permissions:** Internet and network state; notifications (rate alerts only; on Android 13+ the app asks when you save your first alert); run at startup (so rate alerts keep being checked after a restart); install apps (non-Google-Play version only, to install an update you tap; Android asks once for "Install unknown apps"); write storage only on Android 8/9 when saving a chart or comparison image.

**Voluntary donation (non-Google-Play version only):** the app displays a Bitcoin address. Any donation happens outside the app in a wallet of your choice; the app processes no payment data.

**Your rights:** you may lodge a complaint with a data protection supervisory authority.

**Contact:** see controller above.
