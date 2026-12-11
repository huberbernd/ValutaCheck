package de.valutacheck.data

import org.junit.Assert.assertEquals
import org.junit.Test

class StartCurrenciesTest {
    @Test fun germany() = assertEquals(listOf("BTC", "EUR", "USD", "CHF", "GBP", "PLN"), StartCurrencies.forCountry("DE"))
    @Test fun switzerland() = assertEquals(listOf("BTC", "CHF", "EUR", "USD", "GBP", "JPY"), StartCurrencies.forCountry("CH"))
    @Test fun usa() = assertEquals(listOf("BTC", "USD", "EUR", "CAD", "MXN", "GBP"), StartCurrencies.forCountry("US"))
    @Test fun poland() = assertEquals(listOf("BTC", "PLN", "EUR", "USD", "CZK", "UAH", "GBP"), StartCurrencies.forCountry("PL"))
    @Test fun japan() = assertEquals(listOf("BTC", "JPY", "EUR", "USD", "CNY", "KRW", "HKD"), StartCurrencies.forCountry("JP"))
    @Test fun belarus() = assertEquals(listOf("BTC", "BYN", "EUR", "USD", "RUB", "PLN", "UAH"), StartCurrencies.forCountry("BY"))
    @Test fun unknownRegion() = assertEquals(listOf("BTC", "EUR", "USD", "CHF", "GBP", "PLN"), StartCurrencies.forCountry(""))
    @Test fun btcAlwaysFirst() {
        for (cc in listOf("DE", "US", "XX", "GB", "KZ", "AU", "BR")) assertEquals("BTC", StartCurrencies.forCountry(cc).first())
    }
}
