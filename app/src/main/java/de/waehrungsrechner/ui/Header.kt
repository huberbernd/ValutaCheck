package de.waehrungsrechner.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.sin
import kotlin.random.Random

data class LandscapePreset(
    val name: String,
    val sky: List<Color>,
    val ridges: List<Color>,
    val sun: Color? = null,
    val stars: Boolean = false,
)

object HeaderPresets {
    const val PHOTO = "photo"
    const val PLAIN = "plain"
    const val PHOTO_FILE = "header.jpg"

    val presets = listOf(
        LandscapePreset(
            "Nebeltal",
            listOf(Color(0xFFC6D2B2), Color(0xFFA3B78C), Color(0xFF6E8A55)),
            listOf(Color(0xFFB2C29C), Color(0xFF93AA78), Color(0xFF6F8C56), Color(0xFF4F6B3C)),
        ),
        LandscapePreset(
            "Abendrot",
            listOf(Color(0xFFFFB36B), Color(0xFFF26B5B), Color(0xFF7A3B69)),
            listOf(Color(0xFFC4566A), Color(0xFF8E3F63), Color(0xFF5E2B55), Color(0xFF3A1D3F)),
            sun = Color(0xFFFFE29A),
        ),
        LandscapePreset(
            "Bergsee",
            listOf(Color(0xFFA8D8F0), Color(0xFF6FB3D9), Color(0xFF3D7EAA)),
            listOf(Color(0xFF8FB8D1), Color(0xFF5F93B8), Color(0xFF3F6F96), Color(0xFF274E70)),
        ),
        LandscapePreset(
            "Nacht",
            listOf(Color(0xFF0B1530), Color(0xFF1B2A55), Color(0xFF2E3F75)),
            listOf(Color(0xFF26355E), Color(0xFF1C2849), Color(0xFF141D36), Color(0xFF0C1224)),
            sun = Color(0xFFE8EAF2), stars = true,
        ),
        LandscapePreset(
            "Wüste",
            listOf(Color(0xFFF7D9A0), Color(0xFFEDB977), Color(0xFFD08C4E)),
            listOf(Color(0xFFE0A869), Color(0xFFC98A4F), Color(0xFFA86B3A), Color(0xFF7E4E29)),
            sun = Color(0xFFFFF2C9),
        ),
        LandscapePreset(
            "Winter",
            listOf(Color(0xFFD5E2EE), Color(0xFFB4C8DB), Color(0xFF8DA5BD)),
            listOf(Color(0xFFEEF3F8), Color(0xFFCAD7E3), Color(0xFFA2B5C7), Color(0xFF7A90A6)),
        ),
        LandscapePreset(
            "Lavendel",
            listOf(Color(0xFFE3D3F0), Color(0xFFC2A6DE), Color(0xFF8E6BB8)),
            listOf(Color(0xFFB395D3), Color(0xFF9277BF), Color(0xFF6F58A0), Color(0xFF4E3D7A)),
        ),
    )
}

/** Kopfbereich gemäß Einstellung: "preset:N", "photo" oder "plain". */
@Composable
fun HeaderBackground(header: String, version: Long, alpha: Float, modifier: Modifier = Modifier) {
    Box(modifier) {
        Box(Modifier.fillMaxSize().alpha(alpha)) {
        when {
            header == HeaderPresets.PHOTO -> {
                val bmp = rememberHeaderBitmap(version)
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    PlainHeader(Modifier.fillMaxSize())
                }
            }
            header == HeaderPresets.PLAIN -> PlainHeader(Modifier.fillMaxSize())
            else -> {
                val idx = header.removePrefix("preset:").toIntOrNull() ?: 0
                LandscapeBackground(
                    HeaderPresets.presets.getOrElse(idx) { HeaderPresets.presets[0] },
                    Modifier.fillMaxSize()
                )
            }
        }
        }
        // Oben leicht abdunkeln (Lesbarkeit der Symbole), unten in den Hintergrund überblenden
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x55000000),
                        0.3f to Color(0x11000000),
                        0.65f to Color.Transparent,
                        1f to AppColors.Bg
                    )
                )
        )
    }
}

@Composable
private fun PlainHeader(modifier: Modifier) {
    val a = AppColors.GreenLight
    Box(
        modifier.background(
            Brush.verticalGradient(listOf(lerp(a, Color.Black, 0.15f), lerp(a, Color.Black, 0.6f)))
        )
    )
}

@Composable
fun rememberHeaderBitmap(version: Long): ImageBitmap? {
    val context = LocalContext.current
    val bmp by produceState<ImageBitmap?>(initialValue = null, version) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val f = File(context.filesDir, HeaderPresets.PHOTO_FILE)
                if (f.exists()) BitmapFactory.decodeFile(f.path)?.asImageBitmap() else null
            }.getOrNull()
        }
    }
    return bmp
}

@Composable
fun LandscapeBackground(preset: LandscapePreset, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(preset.sky))

        if (preset.stars) {
            val rnd = Random(42)
            repeat(45) {
                drawCircle(
                    Color.White.copy(alpha = 0.4f + rnd.nextFloat() * 0.6f),
                    radius = 0.8f + rnd.nextFloat() * 1.8f,
                    center = Offset(rnd.nextFloat() * w, rnd.nextFloat() * h * 0.5f)
                )
            }
        }
        preset.sun?.let { sun ->
            val c = Offset(w * 0.72f, h * 0.30f)
            val r = h * 0.11f
            drawCircle(sun.copy(alpha = 0.25f), radius = r * 2.2f, center = c)
            drawCircle(sun, radius = r, center = c)
        }

        fun ridge(baseY: Float, amp: Float, freq: Float, phase: Float, color: Color) {
            val p = Path()
            p.moveTo(0f, h)
            var x = 0f
            while (x <= w + 8f) {
                val t = x / w
                val y = baseY +
                        amp * sin(t * freq + phase) +
                        amp * 0.45f * sin(t * freq * 2.7f + phase * 1.7f) +
                        amp * 0.2f * sin(t * freq * 6.1f + phase * 0.3f)
                p.lineTo(x, y)
                x += 6f
            }
            p.lineTo(w, h)
            p.close()
            drawPath(p, color)
        }

        val r = preset.ridges
        ridge(h * 0.36f, h * 0.07f, 4.2f, 0.4f, r[0])
        ridge(h * 0.49f, h * 0.08f, 5.3f, 2.1f, r[1])
        ridge(h * 0.64f, h * 0.07f, 3.7f, 4.0f, r[2])
        ridge(h * 0.82f, h * 0.05f, 6.5f, 1.2f, r[3])
    }
}
