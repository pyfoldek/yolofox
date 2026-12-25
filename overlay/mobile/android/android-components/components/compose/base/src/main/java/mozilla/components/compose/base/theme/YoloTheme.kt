/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

@file:Suppress("MagicNumber", "TooManyFunctions")

package mozilla.components.compose.base.theme

import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.toArgb
import java.util.concurrent.ConcurrentHashMap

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
    private var materialState by mutableStateOf(false)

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

    /** The look before neobrutalism: no outlines, soft colours, ordinary titles. */
    var material: Boolean
        get() = materialState
        set(value) {
            materialState = value
            cache.clear()
            prefs?.edit()?.putBoolean("material", value)?.apply()
        }

    /** Reads the saved look. Must run before the first screen is created. */
    fun load(context: Context) {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        seedState = saved.getInt("seed", DEFAULT_SEED)
        cornerState = saved.getFloat("corner", 1f).coerceIn(MIN_CORNER, MAX_CORNER)
        densityState = saved.getInt("density", 0).coerceIn(0, 2)
        materialState = saved.getBoolean("material", false)
        cache.clear()
        prefs = saved
    }

    /** Every colour role for [mode] by its resource name without the `fx_mobile_` prefix. */
    fun roles(mode: YoloMode): Map<String, Int> {
        val current = seedState to materialState
        return cache[mode] ?: buildRoles(current.first, mode).also { if (current == seedState to materialState) cache[mode] = it }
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

    /** The colours of [mode]; tools/colors.py reads the table below. */
    private fun buildRoles(seedColor: Int, mode: YoloMode): Map<String, Int> {
        val plain = yoloScheme(Color(seedColor), dark = mode != YoloMode.LIGHT, amoled = mode == YoloMode.OLED)
        val s = if (mode == YoloMode.PRIVATE) plain.tinted(seedColor) else plain
        return buildMap {
            put("primary", s.primary.toArgb())
            put("on_primary", s.onPrimary.toArgb())
            put("primary_container", s.primaryContainer.toArgb())
            put("on_primary_container", s.onPrimaryContainer.toArgb())
            put("primary_inverse", s.inversePrimary.toArgb())
            put("secondary", s.onSurfaceVariant.toArgb())
            put("on_secondary", s.surfaceContainer.toArgb())
            put("secondary_container", s.secondaryContainer.toArgb())
            put("on_secondary_container", s.onSecondaryContainer.toArgb())
            put("tertiary", s.primary.toArgb())
            put("on_tertiary", s.onPrimary.toArgb())
            put("tertiary_container", s.tertiaryContainer.toArgb())
            put("on_tertiary_container", s.onTertiaryContainer.toArgb())
            put("background", s.background.toArgb())
            put("on_background", s.onBackground.toArgb())
            put("surface", s.surface.toArgb())
            put("on_surface", s.onSurface.toArgb())
            put("surface_variant", s.surfaceContainerHighest.toArgb())
            put("on_surface_variant", s.onSurfaceVariant.toArgb())
            put("surface_inverse", s.inverseSurface.toArgb())
            put("on_surface_inverse", s.inverseOnSurface.toArgb())
            put("error", s.error.toArgb())
            put("on_error", s.onError.toArgb())
            put("error_container", s.errorContainer.toArgb())
            put("on_error_container", s.onErrorContainer.toArgb())
            put("outline", s.outline.toArgb())
            put("outline_variant", s.outlineVariant.toArgb())
            put("sheet_outline", s.onSurface.toArgb())
            put("surface_bright", s.surfaceContainer.toArgb())
            put("surface_dim", s.surfaceContainerLow.toArgb())
            put("surface_container_lowest", s.surfaceContainerLowest.toArgb())
            put("surface_container_low", s.surfaceContainerLow.toArgb())
            put("surface_container", s.surfaceContainer.toArgb())
            put("surface_container_high", s.surfaceContainerHigh.toArgb())
            put("surface_container_highest", s.surfaceContainerHighest.toArgb())
            put("surface_container_selected", s.secondaryContainer.toArgb())
            put("surface_dim_variant", s.surfaceContainerLow.toArgb())
            put("autofill_text", s.inversePrimary.toArgb())
            put("selected_text", s.inversePrimary.toArgb())
            put("icon_private", s.primary.toArgb())
            put("layer_color_2", s.surfaceContainer.toArgb())
            put("layer_color_3", s.surfaceContainerHigh.toArgb())
            if (materialState) this["sheet_outline"] = s.surfaceContainer.toArgb()
        }
    }

    /** Private tabs keep the same accent, but their background is visibly tinted with it. */
    private fun ColorScheme.tinted(seedColor: Int): ColorScheme {
        val tone = Tones(oklch(Color(seedColor)).first, PRIVATE_CHROMA)
        return copy(
            background = tone(10),
            surface = tone(10),
            surfaceContainerLowest = tone(7),
            surfaceContainerLow = tone(14),
            surfaceContainer = tone(18),
            surfaceContainerHigh = tone(24),
            surfaceContainerHighest = tone(29),
        )
    }

    private const val PRIVATE_CHROMA = 0.06
}
