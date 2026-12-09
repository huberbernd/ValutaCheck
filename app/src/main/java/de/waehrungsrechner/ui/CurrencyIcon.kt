package de.waehrungsrechner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.waehrungsrechner.data.Currencies

internal val CRYPTO_SYMBOLS = mapOf(
    "BTC" to "₿", "ETH" to "Ξ", "LTC" to "Ł", "DOGE" to "Ð", "USDT" to "₮", "XMR" to "ɱ"
)

/** Landesflagge (Emoji) für Währungen, farbiges Symbol für Kryptowährungen. */
@Composable
fun CurrencyIcon(code: String, fontSize: TextUnit) {
    val crypto = Currencies.crypto[code]
    if (crypto == null) {
        Text(Currencies.flagFor(code), fontSize = fontSize)
        return
    }
    val symbol = CRYPTO_SYMBOLS[code]
    val diameter = (fontSize.value * 1.25f).dp
    Box(
        Modifier
            .size(diameter)
            .clip(CircleShape)
            .background(Color(crypto.third)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            symbol ?: code.take(3),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = if (symbol != null) (fontSize.value * 0.62f).sp else (fontSize.value * 0.32f).sp,
            maxLines = 1
        )
    }
}
