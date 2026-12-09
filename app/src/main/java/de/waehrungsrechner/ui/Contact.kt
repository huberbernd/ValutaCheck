package de.waehrungsrechner.ui

/**
 * Angaben zum Anbieter für Impressum und Datenschutz (in der App unter „Über die App“ → Rechtliches).
 *
 * VOR DER VERÖFFENTLICHUNG AUSFÜLLEN. Leere Felder werden in der App nicht angezeigt.
 * Dieselben Angaben gehören in PRIVACY.md (Verantwortlicher) und in den Store-Eintrag.
 */
object Contact {
    /** Vor- und Nachname */
    const val NAME = ""

    /** Ladungsfähige Anschrift, z. B. "Musterstraße 1, 12345 Musterstadt, Deutschland" */
    const val ADDRESS = ""

    /** E-Mail-Adresse für Anfragen */
    const val EMAIL = ""

    /** Öffentliche Adresse der vollständigen Datenschutzerklärung, z. B. "https://<name>.github.io/ValutaCheck/privacy" */
    const val PRIVACY_URL = ""

    val isFilled: Boolean get() = NAME.isNotBlank() || ADDRESS.isNotBlank() || EMAIL.isNotBlank()
}
