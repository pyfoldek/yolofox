/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.compose.base.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import mozilla.components.compose.base.R

@OptIn(ExperimentalTextApi::class)
private fun weight(value: Int) =
    Font(
        resId = R.font.yolo_sans,
        weight = FontWeight(value),
        variationSettings = FontVariation.Settings(FontVariation.weight(value)),
    )

/** The rounded interface font, one variable file for every weight. */
val YoloFontFamily = FontFamily(weight(400), weight(500), weight(600), weight(700))

private fun TextStyle.yolo() = copy(fontFamily = YoloFontFamily)

internal val yoloTypography =
    Typography().run {
        copy(
            displayLarge = displayLarge.yolo(),
            displayMedium = displayMedium.yolo(),
            displaySmall = displaySmall.yolo(),
            headlineLarge = headlineLarge.yolo(),
            headlineMedium = headlineMedium.yolo(),
            headlineSmall = headlineSmall.yolo(),
            titleLarge = titleLarge.yolo(),
            titleMedium = titleMedium.yolo(),
            titleSmall = titleSmall.yolo(),
            bodyLarge = bodyLarge.yolo(),
            bodyMedium = bodyMedium.yolo(),
            bodySmall = bodySmall.yolo(),
            labelLarge = labelLarge.yolo(),
            labelMedium = labelMedium.yolo(),
            labelSmall = labelSmall.yolo(),
        )
    }
