package de.valutacheck.data

import java.util.Currency
import java.util.Locale

/**
 * v2.33: Start-Währungen bei Neuinstallation passend zur Region des Handys.
 * Reihenfolge: BTC, Landeswährung (aktiv), EUR, USD (falls nicht schon dabei), 2–3 Nachbarwährungen.
 * Bestehende Listen werden nicht verändert – das gilt nur, solange noch keine Liste gespeichert ist.
 */
object StartCurrencies {
    /** Wenn die Region unbekannt ist oder ihre Währung nicht unterstützt wird */
    private val FALLBACK_NEIGHBORS = listOf("CHF", "GBP", "PLN")

    /** Nachbarwährungen je Land (ISO-Ländercode) */
    private val byCountry: Map<String, List<String>> = mapOf(
        // Euro-Länder
        "DE" to listOf("CHF", "GBP", "PLN"),
        "AT" to listOf("CHF", "CZK", "HUF"),
        "FR" to listOf("CHF", "GBP"),
        "BE" to listOf("GBP", "CHF"),
        "NL" to listOf("GBP", "CHF"),
        "LU" to listOf("CHF", "GBP"),
        "IT" to listOf("CHF", "GBP"),
        "ES" to listOf("GBP", "CHF"),
        "PT" to listOf("GBP", "BRL"),
        "IE" to listOf("GBP", "CHF"),
        "FI" to listOf("SEK", "NOK"),
        "EE" to listOf("SEK", "RUB"),
        "LV" to listOf("SEK", "RUB"),
        "LT" to listOf("PLN", "SEK"),
        "SK" to listOf("CZK", "HUF", "PLN"),
        "SI" to listOf("CHF", "HUF"),
        "HR" to listOf("HUF", "RSD"),
        "GR" to listOf("TRY", "GBP"),
        "CY" to listOf("GBP", "TRY"),
        "MT" to listOf("GBP", "CHF"),
        "BG" to listOf("RON", "TRY"),
        // übriges Europa
        "CH" to listOf("GBP", "JPY"),
        "LI" to listOf("GBP", "JPY"),
        "GB" to listOf("CHF", "CAD", "AUD"),
        "PL" to listOf("CZK", "UAH", "GBP"),
        "CZ" to listOf("PLN", "HUF", "CHF"),
        "HU" to listOf("CZK", "PLN", "RON"),
        "RO" to listOf("HUF", "MDL", "PLN"),
        "MD" to listOf("RON", "UAH"),
        "SE" to listOf("NOK", "DKK"),
        "NO" to listOf("SEK", "DKK"),
        "DK" to listOf("SEK", "NOK"),
        "IS" to listOf("NOK", "DKK"),
        "RS" to listOf("HUF", "RON"),
        "TR" to listOf("GBP", "RUB"),
        "UA" to listOf("PLN", "GBP", "CZK"),
        "BY" to listOf("RUB", "PLN", "UAH"),
        "RU" to listOf("BYN", "KZT", "CNY"),
        // Kaukasus, Zentralasien
        "GE" to listOf("TRY", "AMD", "RUB"),
        "AM" to listOf("GEL", "RUB"),
        "AZ" to listOf("TRY", "GEL", "RUB"),
        "KZ" to listOf("RUB", "CNY", "UZS"),
        "UZ" to listOf("KZT", "RUB"),
        "KG" to listOf("KZT", "RUB"),
        // Amerika
        "US" to listOf("CAD", "MXN", "GBP"),
        "CA" to listOf("MXN", "GBP"),
        "MX" to listOf("CAD", "BRL"),
        "BR" to listOf("ARS", "MXN"),
        "AR" to listOf("BRL", "MXN"),
        // Asien, Ozeanien, Nahost, Afrika
        "JP" to listOf("CNY", "KRW", "HKD"),
        "CN" to listOf("HKD", "JPY", "KRW"),
        "HK" to listOf("CNY", "JPY"),
        "TW" to listOf("CNY", "JPY", "HKD"),
        "KR" to listOf("JPY", "CNY"),
        "IN" to listOf("AED", "GBP"),
        "TH" to listOf("MYR", "SGD"),
        "VN" to listOf("THB", "CNY"),
        "ID" to listOf("SGD", "MYR"),
        "MY" to listOf("SGD", "IDR"),
        "SG" to listOf("MYR", "IDR"),
        "PH" to listOf("JPY", "SGD"),
        "AU" to listOf("NZD", "JPY"),
        "NZ" to listOf("AUD", "JPY"),
        "IL" to listOf("GBP", "EGP"),
        "AE" to listOf("SAR", "INR"),
        "SA" to listOf("AED", "EGP"),
        "EG" to listOf("SAR", "AED"),
        "ZA" to listOf("GBP", "AUD"),
    )

    /** Startliste für die Region [country] (ISO-Code, z. B. "DE"); nur unterstützte Codes */
    fun forCountry(country: String?): List<String> {
        val cc = country?.trim()?.uppercase(Locale.ROOT).orEmpty()
        val local = runCatching { Currency.getInstance(Locale("", cc)).currencyCode }.getOrNull()
            ?.takeIf { it in Currencies.codes }
        val neighbors = if (local == null) FALLBACK_NEIGHBORS
            else byCountry[cc] ?: FALLBACK_NEIGHBORS
        return (listOf("BTC", local ?: "EUR", "EUR", "USD") + neighbors)
            .filter { it in Currencies.codes }
            .distinct()
    }

    /** Startliste für die Region des Handys (Android-Spracheinstellung, Region) */
    fun forDevice(): List<String> = forCountry(Locale.getDefault().country)
}
