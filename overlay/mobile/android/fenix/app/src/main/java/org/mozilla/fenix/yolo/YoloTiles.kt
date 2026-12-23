/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.yolo

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mozilla.components.compose.base.theme.YoloTheme
import mozilla.components.compose.base.theme.yoloPress
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R

private val HEIGHT = 64.dp
private val GAP = 8.dp

/** The most used switches as large tiles, like in Yologram: a pill while off, a filled rounded square while on. */
@Composable
internal fun YoloTiles(onPrivate: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var ghost by remember { mutableStateOf(YoloFox.ghost) }
    var dark by remember { mutableStateOf(YoloFox.darkPages) }
    var cookies by remember { mutableStateOf(YoloFox.isOn(PageHelper.COOKIES)) }

    Column(modifier = modifier.widthIn(max = 600.dp), verticalArrangement = Arrangement.spacedBy(GAP)) {
        Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
            Tile(
                icon = iconsR.drawable.mozac_ic_private_mode_24,
                title = R.string.yolo_tile_private,
                state = R.string.yolo_tile_private_state,
                on = false,
                action = Modifier.clickable(role = Role.Button, onClick = onPrivate),
                modifier = Modifier.weight(1f),
            )
            Switch(iconsR.drawable.mozac_ic_history_24, R.string.yolo_tile_ghost, ghost, Modifier.weight(1f)) {
                ghost = it
                YoloFox.setGhost(context, it)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
            Switch(iconsR.drawable.mozac_ic_night_mode_24, R.string.yolo_tile_dark, dark, Modifier.weight(1f)) {
                dark = it
                YoloFox.setDarkPages(it)
            }
            Switch(iconsR.drawable.mozac_ic_cookies_slash_24, R.string.yolo_tile_cookies, cookies, Modifier.weight(1f)) {
                cookies = it
                YoloFox.setHelper(PageHelper.COOKIES, it)
            }
        }
    }
}

@Composable
private fun Switch(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    on: Boolean,
    modifier: Modifier,
    onChange: (Boolean) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Tile(
        icon = icon,
        title = title,
        state = if (on) R.string.yolo_on else R.string.yolo_off,
        on = on,
        action =
            Modifier.toggleable(value = on, role = Role.Switch) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onChange(it)
            },
        modifier = modifier,
    )
}

@Suppress("LongParameterList")
@Composable
private fun Tile(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    @StringRes state: Int,
    on: Boolean,
    action: Modifier,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val corner by
        animateDpAsState(
            targetValue = if (on) (18.dp * YoloTheme.cornerScale).coerceAtMost(HEIGHT / 2) else HEIGHT / 2,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
            label = "corner",
        )
    val fill by animateColorAsState(if (on) colors.primary else colors.surfaceContainerHigh, label = "fill")
    val ink = if (on) colors.onPrimary else colors.onSurface

    Row(
        modifier =
            modifier
                .yoloPress()
                .clip(RoundedCornerShape(corner.coerceAtLeast(0.dp)))
                .background(fill)
                .then(action)
                .fillMaxWidth()
                .heightIn(min = HEIGHT)
                .padding(start = 18.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp), tint = ink)
        Column {
            Text(
                text = stringResource(title),
                color = ink,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(state),
                color = ink.copy(alpha = 0.75f),
                fontSize = 13.sp,
                lineHeight = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
