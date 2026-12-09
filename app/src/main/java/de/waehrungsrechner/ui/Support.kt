package de.waehrungsrechner.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.waehrungsrechner.BuildConfig

const val BTC_ADDRESS = "bc1qgv9f88hrty22h8zej0247umvjsshh0z34s0sqn"

/** QR-Code der Bitcoin-Adresse (29×29 Module, Fehlerkorrektur M, vorab erzeugt und geprüft). */
private val QR_ROWS = arrayOf(
        "11111110011100100001001111111",
        "10000010010000111110001000001",
        "10111010101110000010001011101",
        "10111010110001111110101011101",
        "10111010111100100001001011101",
        "10000010100011010000001000001",
        "11111110101010101010101111111",
        "00000000111110100011000000000",
        "10111110011011001111001111100",
        "01110101101010101001101110001",
        "01111111101110010100100001000",
        "11011001100000010000110011000",
        "00011110000101111100000100110",
        "10101001011010100001101111001",
        "01011110010101010000011011110",
        "00101001100000110001000001001",
        "10011111100111100101110001110",
        "11110000011000101111101111011",
        "10000111011010010000010010100",
        "10111000010110110000011000011",
        "11010110011101100101111111110",
        "00000000110101001001100010111",
        "11111110011001111101101011000",
        "10000010100100000010100011011",
        "10111010100000011100111110111",
        "10111010111000001110010101011",
        "10111010110011011110101010110",
        "10000010010101000010110010010",
        "11111110111101011101011001100"
)

@Composable
fun QrCode(rows: Array<String>, modifier: Modifier = Modifier) {
    Canvas(modifier.background(Color.White)) {
        val quiet = 4                      // Ruhezone in Modulen
        val n = rows.size + 2 * quiet
        val cell = size.minDimension / n
        rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, c ->
                if (c == '1') {
                    drawRect(
                        Color.Black,
                        topLeft = Offset((x + quiet) * cell, (y + quiet) * cell),
                        size = Size(cell + 0.5f, cell + 0.5f)
                    )
                }
            }
        }
    }
}

/** Freiwillige Bitcoin-Spende (nur in der GitHub-Version, siehe BuildConfig.DONATIONS). */
@Composable
fun DonationSection(embedded: Boolean = false) {
    if (!BuildConfig.DONATIONS) return
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    Column(
        // embedded = Inhalt einer aufklappbaren Karte: ohne eigenen Kasten und ohne Titel
        if (embedded) Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
        else Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AppColors.RowActive)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!embedded) {
            Text("₿  " + tr(S.SUPPORT), color = AppColors.OnRow, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
        }
        Text(tr(S.SUPPORT_TEXT), color = AppColors.TextGray, fontSize = 13.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .size(200.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            QrCode(QR_ROWS, Modifier.size(200.dp))
        }
        Spacer(Modifier.height(12.dp))
        SelectionContainer {
            // Adresse sauber in zwei gleich lange Zeilen teilen (kein Umbruch mitten im Block)
            Text(
                BTC_ADDRESS.chunked((BTC_ADDRESS.length + 1) / 2).joinToString("\n"),
                color = AppColors.OnRow,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    clipboard.setText(AnnotatedString(BTC_ADDRESS))
                    Toast.makeText(context, tr(S.COPIED), Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.GreenLight)
            ) {
                Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr(S.COPY), fontSize = 14.sp, maxLines = 1)
            }
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("bitcoin:$BTC_ADDRESS")))
                    } catch (e: ActivityNotFoundException) {
                        Toast.makeText(context, tr(S.NO_WALLET), Toast.LENGTH_SHORT).show()
                    }
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.GreenLight)
            ) {
                Icon(Icons.Filled.OpenInNew, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr(S.OPEN_WALLET), fontSize = 14.sp, maxLines = 1)
            }
        }
    }
}

private data class SourceInfo(val name: String, val detail: String, val url: String)

private val SOURCES = listOf(
    SourceInfo("Rates By Exchange Rate API", "open.er-api.com", "https://www.exchangerate-api.com"),
    SourceInfo(de.waehrungsrechner.data.RatesRepository.COINGECKO_LABEL, "Crypto prices", "https://www.coingecko.com"),
    SourceInfo("Binance", "Crypto prices and price history (public market data)", "https://www.binance.com"),
    SourceInfo("Kraken", "Crypto price history (public market data)", "https://www.kraken.com"),
    SourceInfo("fawazahmed0 exchange-api", "CC0 1.0", "https://github.com/fawazahmed0/exchange-api"),
    SourceInfo("Frankfurter", "ECB reference rates", "https://frankfurter.dev"),
    SourceInfo("European Central Bank", "Euro foreign exchange reference rates", "https://www.ecb.europa.eu"),
    SourceInfo("National Bank of the Republic of Belarus", "nbrb.by", "https://www.nbrb.by"),
) + de.waehrungsrechner.data.RateSources.banks
    .filter { it.id != "ecb" && it.id != "nbrb" }
    .map { SourceInfo(it.name, "Official exchange rates (" + it.home + ")", it.url) }

private val LIBRARIES = listOf(
    "AndroidX Core, Activity, Lifecycle" to "Apache License 2.0",
    "Jetpack Compose (UI, Foundation, Material 3, Material Icons)" to "Apache License 2.0",
    "Kotlin Standard Library, kotlinx.coroutines" to "Apache License 2.0",
)

/** Datenquellen (mit Pflicht-Namensnennung), Haftungsausschluss, Datenschutz, Lizenzen. */
@Composable
fun LegalSection() {
    val uri = LocalUriHandler.current

    LegalTitle(tr(S.DATA_SOURCES))
    SOURCES.forEach { s ->
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { runCatching { uri.openUri(s.url) } }
                .padding(vertical = 5.dp)
        ) {
            Text(
                s.name, color = AppColors.GreenLight, fontSize = 14.sp,
                textDecoration = TextDecoration.Underline
            )
            Text(s.detail, color = AppColors.TextGray, fontSize = 12.sp)
        }
    }

    LegalTitle(tr(S.LEGAL))
    Text(tr(S.DISCLAIMER), color = AppColors.TextGray, fontSize = 13.sp, lineHeight = 19.sp)

    LegalTitle(tr(S.PRIVACY_TITLE))
    Text(tr(S.PRIVACY_TEXT), color = AppColors.TextGray, fontSize = 13.sp, lineHeight = 19.sp)
    if (Contact.PRIVACY_URL.isNotBlank()) {
        Text(
            tr(S.PRIVACY_FULL),
            color = AppColors.GreenLight, fontSize = 13.sp, textDecoration = TextDecoration.Underline,
            modifier = Modifier
                .padding(top = 4.dp)
                .clickable { runCatching { uri.openUri(Contact.PRIVACY_URL) } }
        )
    }

    // Impressum / Kontakt (Angaben in Contact.kt)
    if (Contact.isFilled) {
        LegalTitle(tr(S.IMPRINT))
        listOf(Contact.NAME, Contact.ADDRESS).filter { it.isNotBlank() }.forEach {
            Text(it, color = AppColors.TextGray, fontSize = 13.sp, lineHeight = 19.sp)
        }
        if (Contact.EMAIL.isNotBlank()) {
            Text(
                Contact.EMAIL,
                color = AppColors.GreenLight, fontSize = 13.sp, textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable { runCatching { uri.openUri("mailto:" + Contact.EMAIL) } }
            )
        }
    }

    LegalTitle(tr(S.LICENSES))
    LIBRARIES.forEach { (lib, lic) ->
        Text("• $lib – $lic", color = AppColors.TextGray, fontSize = 13.sp, lineHeight = 19.sp)
    }
    Text(
        "apache.org/licenses/LICENSE-2.0",
        color = AppColors.GreenLight, fontSize = 13.sp, textDecoration = TextDecoration.Underline,
        modifier = Modifier
            .padding(top = 4.dp)
            .clickable { runCatching { uri.openUri("https://www.apache.org/licenses/LICENSE-2.0") } }
    )

}

@Composable
private fun LegalTitle(t: String) {
    Spacer(Modifier.height(18.dp))
    Text(t, color = AppColors.GreenLight, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
}
