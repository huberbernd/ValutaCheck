package de.valutacheck.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

data class BgStyle(
    val name: String,
    val bg: Color,
    val rowDark: Color,
    val rowActive: Color,
    val key: Color,
    val divider: Color,
)

/** Voreinstellung bei Neuinstallation: Blau #0083BD auf Schwarz, Kopfbild „Blau“ mit 75 % Deckkraft */
const val DEFAULT_ACCENT = 1
const val DEFAULT_BG = 1
const val DEFAULT_HEADER = "preset:2"
const val DEFAULT_HEADER_ALPHA = 0.75f
const val DEFAULT_QUICK_ALPHA = 0.75f
/** Voreinstellung Bank-/Wechselgebühr in % */
const val DEFAULT_FEE = 1.5f

/**
 * v2.32: Gebühr bei Neuinstallation aus. Wer die App schon vorher hatte (Einstellungen vorhanden,
 * aber noch kein gespeichertes „feeOn“), behält das alte Verhalten „an“.
 */
fun feeOnFromPrefs(prefs: android.content.SharedPreferences): Boolean =
    if (prefs.contains("feeOn")) prefs.getBoolean("feeOn", false) else prefs.all.isNotEmpty()
/** Voreinstellung Schriftgröße der Währungszeilen (0.85 = 85 %) */
const val DEFAULT_TEXT_SCALE = 0.85f
/** Voreinstellung Kartenfarbe der Einstellungsseite */
const val DEFAULT_CARD_HEX = "#161616"

/**
 * v2.77: Schalter „Eigene Farben (Hex)“. Aus = eingegebene Hex-Farben bleiben gespeichert, werden aber
 * nicht angewendet (Vorlage/Akzentfarbe gelten). Die Hex-Werte einer Vorlage (z. B. „Hell“) gelten immer.
 */
object HexSwitch {
    const val KEY = "hexOn"

    /** Hintergrund/Zeilen/Tastenfeld stammen von einer Vorlage (auch alle leer = Standard) */
    fun isTemplateTriple(bg: String, row: String, key: String): Boolean =
        ThemeTemplates.all.any { it.hexBg == bg && it.hexRow == row && it.hexKey == key }

    /** Gibt es eigene Hex-Farben (nicht nur die einer Vorlage)? */
    fun hasOwn(accent: String, bg: String, row: String, key: String, text: String, settingsBg: String, card: String): Boolean =
        accent.isNotEmpty() || text.isNotEmpty() || settingsBg.isNotEmpty() ||
            (card.isNotEmpty() && !card.equals(DEFAULT_CARD_HEX, ignoreCase = true)) ||
            !isTemplateTriple(bg, row, key)

    private fun p(prefs: android.content.SharedPreferences, k: String) = prefs.getString(k, "") ?: ""

    /** Ohne gespeicherten Schalter (Update von älteren Versionen): an, wenn schon eigene Hex-Farben eingetragen sind */
    fun isOn(prefs: android.content.SharedPreferences): Boolean =
        if (prefs.contains(KEY)) prefs.getBoolean(KEY, false)
        else hasOwn(
            p(prefs, "hexAccent"), p(prefs, "hexBg"), p(prefs, "hexRow"), p(prefs, "hexKey"),
            p(prefs, "hexText"), p(prefs, "hexSettingsBg"), p(prefs, "hexCard").ifEmpty { DEFAULT_CARD_HEX }
        )

    /** Farben anwenden: bei „an“ alle Hex-Werte, bei „aus“ nur die Werte einer Vorlage */
    fun apply(on: Boolean, accent: String, bg: String, row: String, key: String, text: String, settingsBg: String, card: String) {
        if (on) AppColors.applyCustom(accent, bg, row, key, text, settingsBg, card)
        else {
            val tpl = isTemplateTriple(bg, row, key)
            AppColors.applyCustom("", if (tpl) bg else "", if (tpl) row else "", if (tpl) key else "", "", "", DEFAULT_CARD_HEX)
        }
    }

    fun apply(prefs: android.content.SharedPreferences) = apply(
        isOn(prefs), p(prefs, "hexAccent"), p(prefs, "hexBg"), p(prefs, "hexRow"), p(prefs, "hexKey"),
        p(prefs, "hexText"), p(prefs, "hexSettingsBg"), p(prefs, "hexCard").ifEmpty { DEFAULT_CARD_HEX }
    )
}

object ThemeOptions {
    val accents: List<Pair<String, Color>> = listOf(
        "Grün" to Color(0xFF79BF45),
        "Blau" to Color(0xFF0083BD),
        "Türkis" to Color(0xFF26B5A8),
        "Orange" to Color(0xFFF29B38),
        "Rot" to Color(0xFFE5534B),
        "Lila" to Color(0xFF9B6BDF),
        "Pink" to Color(0xFFE86AA6),
        "Gold" to Color(0xFFD4B03A),
    )

    val backgrounds: List<BgStyle> = listOf(
        BgStyle("Dunkelgrau", Color(0xFF1C1C1E), Color(0xFF1E1F21), Color(0xFF2A2B2E), Color(0xFF26272A), Color(0xFF3A3B3E)),
        BgStyle("Schwarz", Color(0xFF000000), Color(0xFF0B0B0B), Color(0xFF1C1C1C), Color(0xFF121212), Color(0xFF2A2A2A)),
        BgStyle("Nachtblau", Color(0xFF0F1724), Color(0xFF141E2E), Color(0xFF1F2B40), Color(0xFF18233A), Color(0xFF2C3A52)),
        BgStyle("Waldgrün", Color(0xFF121A14), Color(0xFF172019), Color(0xFF223024), Color(0xFF1B261D), Color(0xFF2F3F32)),
        BgStyle("Aubergine", Color(0xFF1A1420), Color(0xFF201927), Color(0xFF2E2438), Color(0xFF261E2F), Color(0xFF3B3046)),
        BgStyle("Mokka", Color(0xFF1E1916), Color(0xFF241E1A), Color(0xFF332A24), Color(0xFF2A231E), Color(0xFF443830)),
    )
}

/**
 * v2.32: fertige Theme-Vorlagen. Setzen Akzentfarbe, Hintergrund-Stil, Kopfbild und ggf. eigene
 * Hex-Farben für Hintergrund/Zeilen/Tastenfeld. Schriftgröße, Deckkraft und Währungen bleiben.
 */
data class ThemeTemplate(
    val name: S,
    val accent: Int,
    val bg: Int,
    val header: String,
    val hexBg: String = "",
    val hexRow: String = "",
    val hexKey: String = "",
)

object ThemeTemplates {
    val all: List<ThemeTemplate> = listOf(
        ThemeTemplate(S.TPL_STANDARD, DEFAULT_ACCENT, DEFAULT_BG, DEFAULT_HEADER),
        ThemeTemplate(S.TPL_NIGHT, 5, 2, "preset:3"),
        ThemeTemplate(S.TPL_SUNSET, 3, 4, "preset:1"),
        ThemeTemplate(S.TPL_FOREST, 0, 3, "preset:0"),
        ThemeTemplate(S.TPL_DESERT, 7, 5, "preset:4"),
        ThemeTemplate(S.TPL_LIGHT, 1, 1, "preset:5", hexBg = "#F2F2F5", hexRow = "#FFFFFF", hexKey = "#E6E7EB"),
    )
}

/**
 * Aktuelle App-Farben. Die Werte hängen von Compose-State ab,
 * dadurch wird bei einer Änderung in den Einstellungen sofort alles neu gezeichnet.
 * (GreenLight/GreenDark = Akzentfarbe hell/dunkel)
 */
object AppColors {
    var accentIndex by mutableIntStateOf(DEFAULT_ACCENT)
    var bgIndex by mutableIntStateOf(DEFAULT_BG)

    // Eigene Hex-Farben (null = Vorgabe aus den Paletten)
    var customAccent by mutableStateOf<Color?>(null)
    var customBg by mutableStateOf<Color?>(null)
    var customRow by mutableStateOf<Color?>(null)
    var customKey by mutableStateOf<Color?>(null)
    /** Eigene Textfarbe für Währungen/Beträge und Tasten-/Schnellwahlzahlen */
    var customText by mutableStateOf<Color?>(null)
    /** Eigene Hintergrundfarbe nur für die Einstellungsseite (null = Standard) */
    var customSettingsBg by mutableStateOf<Color?>(null)
    /** Eigene Farbe der aufklappbaren Karten auf der Einstellungsseite (null = Standard) */
    var customCard by mutableStateOf<Color?>(null)

    private val style: BgStyle
        get() = ThemeOptions.backgrounds.getOrElse(bgIndex) { ThemeOptions.backgrounds[0] }

    val GreenLight: Color
        get() = customAccent ?: ThemeOptions.accents.getOrElse(accentIndex) { ThemeOptions.accents[0] }.second
    val GreenDark: Color get() = lerp(GreenLight, Color.Black, 0.55f)
    val OpBg: Color get() = lerp(KeyBg, GreenLight, 0.15f)

    /**
     * true, solange die Einstellungen offen sind: Dort bleibt immer der Standard-Hintergrund,
     * auch wenn unter „Theme bearbeiten“ eine andere Hintergrundfarbe gewählt wird.
     * Wird in App() vor dem Zeichnen des Bildschirms gesetzt.
     */
    var fixedBg: Boolean = false
    /** v2.55: wird bei „Theme zurücksetzen“ erhöht, damit die Widget-Farben-Einstellung neu liest */
    var widgetResetVersion by mutableIntStateOf(0)
    /** v2.47: Schriftgröße relativ zur Voreinstellung (1 = 85 %), auch für die Währungsauswahl */
    var textFactor: Float = 1f

    /** Vom Nutzer gewählte Hintergrundfarbe (Hauptbildschirm, Vorschau im Farbfeld) */
    val MainBg: Color get() = customBg ?: style.bg
    val Bg: Color get() = if (fixedBg) SettingsBg else MainBg
    /** Hintergrund der Einstellungsseite: eigene Hex-Farbe oder Standard */
    val SettingsBg: Color get() = customSettingsBg ?: ThemeOptions.backgrounds.getOrElse(DEFAULT_BG) { ThemeOptions.backgrounds[0] }.bg
    /** Standard-Stil (Schwarz) – gilt auf der Einstellungsseite für Zeilen/Felder, egal welches Theme gewählt ist */
    private val defaultStyle: BgStyle
        get() = ThemeOptions.backgrounds.getOrElse(DEFAULT_BG) { ThemeOptions.backgrounds[0] }
    /** Vom Nutzer gewählte Zeilenfarbe (Hauptseite, Vorschau im Farbfeld) */
    val MainRowDark: Color get() = customRow ?: style.rowDark
    /** Text-/Zahlenfarbe der Hauptseite (Vorschau im Farbfeld „Textfarbe“) */
    val MainRowText: Color get() = customText ?: onColor(MainRowDark)
    // v2.34: Auf der Einstellungsseite bleiben Zeilen und Felder dunkel (Standard). Sonst wurden bei hellen
    // Zeilenfarben (z. B. Vorlage „Hell“) die Titel dunkel auf dunkler Karte und damit unsichtbar.
    val RowDark: Color get() = if (fixedBg) defaultStyle.rowDark else MainRowDark
    val RowActive: Color get() = if (fixedBg) defaultStyle.rowActive
        else customRow?.let { shift(it, 0.08f) } ?: style.rowActive
    val KeyBg: Color get() = customKey ?: style.key
    /** Abgesetzte Karten in den Einstellungen (zwischen Hintergrund und Zeilenfarbe) */
    val CardBg: Color get() = customCard ?: Color(0xFF161616)
    val KeyDivider: Color get() = customKey?.let { shift(it, 0.14f) } ?: style.divider

    // Textfarben passen sich automatisch an helle/dunkle Hintergründe an
    val OnBg: Color get() = onColor(Bg)
    val OnRow: Color get() = onColor(RowDark)
    /** Zeichen auf Akzentflächen: weiß, nur bei sehr hellen Akzentfarben (z. B. Gelb, Weiß) dunkel */
    val OnAccent: Color get() = if (GreenLight.luminance() > 0.75f) Color(0xFF1C1C1E) else Color.White
    val KeyText: Color get() = customText ?: if (KeyBg.luminance() > 0.5f) Color(0xFF3A3A3A) else Color(0xFFB8B8B8)
    /** Währungscodes und Beträge in der Liste */
    val RowText: Color get() = customText ?: OnRow
    /** Zahlen auf den Schnellwahl-Buttons */
    val QuickText: Color get() = customText ?: Color.White
    val TextGray: Color get() = if (Bg.luminance() > 0.5f) Color(0xFF5E5E63) else Color(0xFF9A9A9E)
    val Up = Color(0xFF7FD36B)
    val Down = Color(0xFFFF6B6B)

    private fun onColor(c: Color) = if (c.luminance() > 0.5f) Color(0xFF111111) else Color.White

    /** Kontrastverhältnis zweier Farben (1 = gleich, 21 = Schwarz/Weiß) */
    fun contrast(a: Color, b: Color): Float {
        val x = a.luminance(); val y = b.luminance()
        return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
    }

    /**
     * [fg] bleibt, solange es sich ausreichend von [bg] abhebt (Kontrast ≥ 3).
     * Sonst [fallback] bzw. Weiß auf dunklem / fast Schwarz auf hellem Grund –
     * damit z. B. „Theme zurücksetzen“ auch bei verstellten Farben immer lesbar bleibt.
     */
    fun readableOn(fg: Color, bg: Color, fallback: Color = onColor(bg)): Color =
        if (contrast(fg, bg) >= 3f) fg else fallback

    /**
     * v2.35: Titel und Symbole der Einstellungskarten folgen der Akzentfarbe.
     * Bei hellen Vorlagen (z. B. „Hell“) bleiben sie weiß, weil die Einstellungsseite immer dunkel ist.
     */
    val CardTitle: Color get() =
        if (MainBg.luminance() > 0.5f || MainRowDark.luminance() > 0.5f) onColor(CardBg)
        else readableOn(GreenLight, CardBg)

    /** Grauer Hinweistext auf einer Karte, falls [TextGray] dort nicht lesbar ist */
    val CardHint: Color get() = if (CardBg.luminance() > 0.5f) Color(0xFF5E5E63) else Color(0xFF9A9A9E)

    /** Etwas heller (dunkle Farben) bzw. dunkler (helle Farben) */
    private fun shift(c: Color, f: Float) =
        if (c.luminance() > 0.5f) lerp(c, Color.Black, f) else lerp(c, Color.White, f)

    /** "#RRGGBB" oder "#AARRGGBB" → Color, sonst null */
    fun parseHex(text: String): Color? {
        val h = text.trim().removePrefix("#")
        val v = h.toLongOrNull(16) ?: return null
        return when (h.length) {
            6 -> Color(0xFF000000 or v)
            8 -> Color(v)
            else -> null
        }
    }

    fun applyCustom(accent: String, bg: String, row: String, key: String, text: String = "", settingsBg: String = "", card: String = "") {
        customSettingsBg = parseHex(settingsBg)
        customCard = parseHex(card)
        customText = parseHex(text)
        customAccent = parseHex(accent)
        customBg = parseHex(bg)
        customRow = parseHex(row)
        customKey = parseHex(key)
    }
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = AppColors.GreenLight,
            onPrimary = Color.Black,
            secondary = AppColors.GreenDark,
            background = AppColors.Bg,
            surface = AppColors.RowActive,
            surfaceContainer = AppColors.RowActive,
            surfaceContainerHigh = AppColors.RowActive,
            onSurface = AppColors.OnRow,
            onBackground = AppColors.OnBg,
        ),
        content = content
    )
}
