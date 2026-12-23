/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

@file:Suppress("MagicNumber", "TooManyFunctions")

package mozilla.components.compose.base.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** The four looks the app can have. */
enum class YoloMode {
    LIGHT,
    DARK,
    OLED,
    PRIVATE,
}

/**
 * The look of YoloFox: one accent colour, corner size and density, shared by every screen.
 *
 * All colours are derived from [seed] with the same tones Yologram uses, so both apps look alike.
 */
object YoloTheme {
    const val DEFAULT_SEED = 0xFF6750A4.toInt()
    const val MIN_CORNER = 0.3f
    const val MAX_CORNER = 1.6f

    /** Accent colours offered in the settings. */
    val PRESETS: List<Int> =
        listOf(
            0xFF6750A4,
            0xFF3B5BDB,
            0xFF1C7ED6,
            0xFF0B7285,
            0xFF2B8A3E,
            0xFF66A80F,
            0xFFF08C00,
            0xFFE8590C,
            0xFFC2255C,
            0xFFD6336C,
            0xFF9C36B5,
            0xFF495057,
        ).map { it.toInt() }

    private const val PREFS = "yolofox_look"
    private var prefs: SharedPreferences? = null

    private var seedState by mutableIntStateOf(DEFAULT_SEED)
    private var cornerState by mutableFloatStateOf(1f)
    private var densityState by mutableIntStateOf(0)

    private val cache = ConcurrentHashMap<YoloMode, Map<String, Int>>()

    /** The accent colour everything is derived from. */
    var seed: Int
        get() = seedState
        set(value) {
            seedState = value or 0xFF000000.toInt()
            cache.clear()
            prefs?.edit()?.putInt("seed", seedState)?.apply()
        }

    /** Multiplier for every corner radius. */
    var cornerScale: Float
        get() = cornerState
        set(value) {
            cornerState = value.coerceIn(MIN_CORNER, MAX_CORNER)
            prefs?.edit()?.putFloat("corner", cornerState)?.apply()
        }

    /** 0 is dense, 2 is roomy. */
    var density: Int
        get() = densityState
        set(value) {
            densityState = value.coerceIn(0, 2)
            prefs?.edit()?.putInt("density", densityState)?.apply()
        }

    /** Reads the saved look. Must run before the first screen is created. */
    fun load(context: Context) {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        seedState = saved.getInt("seed", DEFAULT_SEED)
        cornerState = saved.getFloat("corner", 1f).coerceIn(MIN_CORNER, MAX_CORNER)
        densityState = saved.getInt("density", 0).coerceIn(0, 2)
        cache.clear()
        prefs = saved
    }

    /** Every colour role for [mode] by its resource name without the `fx_mobile_` prefix. */
    fun roles(mode: YoloMode): Map<String, Int> {
        val current = seedState
        return cache[mode] ?: buildRoles(current, mode).also { if (current == seedState) cache[mode] = it }
    }

    /** One colour role, see [roles]. */
    fun role(mode: YoloMode, name: String): Color = Color(roles(mode).getValue(name))

    internal fun colorScheme(mode: YoloMode): ColorScheme {
        fun c(name: String) = role(mode, name)
        val base = if (mode == YoloMode.LIGHT) lightColorScheme() else darkColorScheme()
        return base.copy(
            primary = c("primary"),
            onPrimary = c("on_primary"),
            primaryContainer = c("primary_container"),
            onPrimaryContainer = c("on_primary_container"),
            inversePrimary = c("primary_inverse"),
            secondary = c("secondary"),
            onSecondary = c("on_secondary"),
            secondaryContainer = c("secondary_container"),
            onSecondaryContainer = c("on_secondary_container"),
            tertiary = c("tertiary"),
            onTertiary = c("on_tertiary"),
            tertiaryContainer = c("tertiary_container"),
            onTertiaryContainer = c("on_tertiary_container"),
            background = c("background"),
            onBackground = c("on_background"),
            surface = c("surface"),
            onSurface = c("on_surface"),
            surfaceVariant = c("surface_variant"),
            onSurfaceVariant = c("on_surface_variant"),
            surfaceTint = c("primary"),
            inverseSurface = c("surface_inverse"),
            inverseOnSurface = c("on_surface_inverse"),
            error = c("error"),
            onError = c("on_error"),
            errorContainer = c("error_container"),
            onErrorContainer = c("on_error_container"),
            outline = c("outline"),
            outlineVariant = c("outline_variant"),
            surfaceBright = c("surface_bright"),
            surfaceDim = c("surface_dim"),
            surfaceContainer = c("surface_container"),
            surfaceContainerHigh = c("surface_container_high"),
            surfaceContainerHighest = c("surface_container_highest"),
            surfaceContainerLow = c("surface_container_low"),
            surfaceContainerLowest = c("surface_container_lowest"),
        )
    }

    @Suppress("LongMethod", "CyclomaticComplexMethod")
    private fun buildRoles(seedColor: Int, mode: YoloMode): Map<String, Int> {
        val (seedChroma, hue) = chromaAndHue(seedColor)
        // Private tabs keep the same accent, but their background is visibly tinted with it.
        val private = mode == YoloMode.PRIVATE
        val primary = max(0.12, min(0.20, seedChroma))
        val secondary = 0.05
        val neutral = if (private) 0.05 else 0.022
        val variant = if (private) 0.06 else 0.035
        val light = mode == YoloMode.LIGHT
        val oled = mode == YoloMode.OLED

        fun t(chroma: Double, lightTone: Int, darkTone: Int) = tone(if (light) lightTone else darkTone, chroma, hue)
        fun e(lightTone: Int, darkTone: Int) = tone(if (light) lightTone else darkTone, 0.17, 29.0)
        fun surface(lightTone: Int, darkTone: Int, oledTone: Int) = t(neutral, lightTone, if (oled) oledTone else darkTone)

        return buildMap {
            put("primary", t(primary, 40, 80))
            put("on_primary", t(primary, 100, 20))
            put("primary_container", t(primary, 90, 30))
            put("on_primary_container", t(primary, 10, 90))
            put("primary_inverse", t(primary, 80, 40))
            put("secondary", t(secondary, 40, 80))
            put("on_secondary", t(secondary, 100, 20))
            put("secondary_container", t(secondary, 90, 30))
            put("on_secondary_container", t(secondary, 10, 90))
            put("tertiary", t(primary, 40, 80))
            put("on_tertiary", t(primary, 100, 20))
            put("tertiary_container", t(primary, 90, 30))
            put("on_tertiary_container", t(primary, 10, 90))
            put("background", surface(98, 6, 0))
            put("on_background", t(neutral, 10, 90))
            put("surface", surface(98, 6, 0))
            put("on_surface", t(neutral, 10, 90))
            put("surface_variant", surface(90, 22, 17))
            put("on_surface_variant", t(variant, 30, 80))
            put("surface_inverse", t(neutral, 20, 90))
            put("on_surface_inverse", t(neutral, 95, 20))
            put("error", e(40, 80))
            put("on_error", e(100, 20))
            put("error_container", e(90, 30))
            put("on_error_container", e(10, 90))
            put("outline", t(variant, 50, 60))
            put("outline_variant", t(variant, 80, 30))
            put("sheet_outline", surface(98, 12, 12))
            put("surface_bright", surface(94, 17, 12))
            put("surface_dim", surface(87, 4, 0))
            put("surface_container_lowest", surface(100, 4, 0))
            put("surface_container_low", surface(96, 10, 4))
            put("surface_container", surface(94, 12, 8))
            put("surface_container_high", surface(92, 17, 12))
            put("surface_container_highest", surface(90, 22, 17))
            put("surface_container_selected", t(secondary, 90, 30))
            put("surface_dim_variant", surface(96, 10, 4))
            put("autofill_text", t(primary, 80, 40))
            put("selected_text", t(primary, 80, 40))
            put("icon_private", t(primary, 40, 80))
            put("layer_color_2", surface(94, 12, 8))
            put("layer_color_3", surface(92, 17, 12))
        }
    }

    private fun toneToL(tone: Int): Double {
        if (tone <= 0) return 0.0
        if (tone >= 100) return 1.0
        val y = if (tone > 8) ((tone + 16) / 116.0).pow(3) else tone / 903.3
        return cbrt(y)
    }

    /** A colour of the given lightness; chroma is lowered until the screen can show it. */
    private fun tone(tone: Int, chroma: Double, hue: Double): Int {
        val l = toneToL(tone)
        var c = chroma
        var rgb = oklchToLinear(l, c, hue)
        repeat(32) {
            if (rgb.all { it in -0.0015..1.0015 }) return pack(rgb)
            c *= 0.92
            rgb = oklchToLinear(l, c, hue)
        }
        return pack(rgb)
    }

    private fun oklchToLinear(l: Double, c: Double, hue: Double): DoubleArray {
        val rad = Math.toRadians(hue)
        val a = c * cos(rad)
        val b = c * sin(rad)
        val x = (l + 0.3963377774 * a + 0.2158037573 * b).pow(3)
        val y = (l - 0.1055613458 * a - 0.0638541728 * b).pow(3)
        val z = (l - 0.0894841775 * a - 1.2914855480 * b).pow(3)
        return doubleArrayOf(
            4.0767416621 * x - 3.3077115913 * y + 0.2309699292 * z,
            -1.2684380046 * x + 2.6097574011 * y - 0.3413193965 * z,
            -0.0041960863 * x - 0.7034186147 * y + 1.7076147010 * z,
        )
    }

    private fun pack(linear: DoubleArray): Int {
        fun channel(v: Double): Int {
            val x = v.coerceIn(0.0, 1.0)
            val s = if (x <= 0.0031308) 12.92 * x else 1.055 * x.pow(1 / 2.4) - 0.055
            return (s * 255).roundToInt().coerceIn(0, 255)
        }
        return (0xFF shl 24) or (channel(linear[0]) shl 16) or (channel(linear[1]) shl 8) or channel(linear[2])
    }

    private fun chromaAndHue(color: Int): Pair<Double, Double> {
        fun lin(shift: Int): Double {
            val s = ((color shr shift) and 0xFF) / 255.0
            return if (s <= 0.04045) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = lin(16)
        val g = lin(8)
        val b = lin(0)
        val x = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
        val y = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
        val z = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
        val oa = 1.9779984951 * x - 2.4285922050 * y + 0.4505937099 * z
        val ob = 0.0259040371 * x + 0.7827717662 * y - 0.8086757660 * z
        val hue = Math.toDegrees(atan2(ob, oa))
        return sqrt(oa * oa + ob * ob) to (if (hue < 0) hue + 360 else hue)
    }
}
