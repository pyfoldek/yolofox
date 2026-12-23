/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.yolo

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mozilla.components.compose.base.theme.YoloTheme
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.BuildConfig
import org.mozilla.fenix.R

private const val SWATCHES_IN_ROW = 6

@Suppress("LongMethod", "LongParameterList")
@Composable
internal fun YoloFoxScreen(
    ghost: Boolean,
    darkPages: Boolean,
    black: Boolean,
    blocker: Blocker,
    onBack: () -> Unit,
    onOpen: (Int) -> Unit,
    onGhost: (Boolean) -> Unit,
    onDarkPages: (Boolean) -> Unit,
    onBlack: (Boolean) -> Unit,
    onInstallBlocker: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Hero(onBack)

            Title(R.string.yolo_group_look)
            Block(top) {
                Label(R.string.yolo_accent, R.string.yolo_accent_summary)
                Swatches()
            }
            Block(middle) {
                Label(R.string.yolo_corners)
                Slider(
                    value = YoloTheme.cornerScale,
                    onValueChange = { YoloTheme.cornerScale = it },
                    valueRange = YoloTheme.MIN_CORNER..YoloTheme.MAX_CORNER,
                )
            }
            Block(middle) {
                Label(R.string.yolo_density)
                Densities()
            }
            Toggle(iconsR.drawable.mozac_ic_night_mode_24, R.string.yolo_amoled, R.string.yolo_amoled_summary, middle, black, onBlack)
            Link(iconsR.drawable.mozac_ic_themes_24, R.string.yolo_more_look, null, bottom) {
                onOpen(R.id.customizationFragment)
            }

            Title(R.string.yolo_group_privacy)
            Toggle(iconsR.drawable.mozac_ic_private_mode_24, R.string.yolo_ghost, R.string.yolo_ghost_summary, top, ghost, onGhost)
            Link(iconsR.drawable.mozac_ic_shield_24, R.string.yolo_tracking, R.string.yolo_tracking_summary, middle) {
                onOpen(R.id.trackingProtectionFragment)
            }
            Link(iconsR.drawable.mozac_ic_globe_24, R.string.yolo_dns, R.string.yolo_dns_summary, middle) {
                onOpen(R.id.dohSettingsFragment)
            }
            Link(iconsR.drawable.mozac_ic_delete_24, R.string.yolo_quit, R.string.yolo_quit_summary, bottom) {
                onOpen(R.id.deleteBrowsingDataOnQuitFragment)
            }

            Title(R.string.yolo_group_pages)
            Toggle(iconsR.drawable.mozac_ic_sun_24, R.string.yolo_dark_pages, R.string.yolo_dark_pages_summary, top, darkPages, onDarkPages)
            HelperToggle(iconsR.drawable.mozac_ic_cookies_slash_24, R.string.yolo_cookies, R.string.yolo_cookies_summary, PageHelper.COOKIES)
            HelperToggle(iconsR.drawable.mozac_ic_play_fill_24, R.string.yolo_background, R.string.yolo_background_summary, PageHelper.BACKGROUND)
            HelperToggle(iconsR.drawable.mozac_ic_bookmark_24, R.string.yolo_place, R.string.yolo_place_summary, PageHelper.PLACE)
            Link(iconsR.drawable.mozac_ic_extension_24, R.string.yolo_ublock, blocker.summary, bottom) {
                if (blocker == Blocker.OFFER || blocker == Blocker.FAILED) onInstallBlocker()
            }

            Text(
                text = stringResource(R.string.yolo_menu_hint),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val big
    get() = 26.dp * YoloTheme.cornerScale

private val small
    get() = 6.dp * YoloTheme.cornerScale

private val top: Shape
    get() = RoundedCornerShape(big, big, small, small)

private val middle: Shape
    get() = RoundedCornerShape(small)

private val bottom: Shape
    get() = RoundedCornerShape(small, small, big, big)

@Composable
private fun Hero(onBack: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Box(
            modifier =
                Modifier.size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconsR.drawable.mozac_ic_back_24),
                contentDescription = stringResource(R.string.yolo_back),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier =
                    Modifier.size(104.dp)
                        .clip(RoundedCornerShape(30.dp * YoloTheme.cornerScale))
                        .background(Color(YoloTheme.seed)),
            )
            Text(
                text = stringResource(R.string.yolo_name),
                modifier = Modifier.padding(top = 14.dp).semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.yolo_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = BuildConfig.VERSION_NAME,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Title(@StringRes text: Int) {
    Text(
        text = stringResource(text),
        modifier = Modifier.padding(start = 16.dp, top = 22.dp, bottom = 8.dp).semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun Block(shape: Shape, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        content = content,
    )
}

@Composable
private fun Label(@StringRes title: Int, @StringRes summary: Int? = null, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (summary != null) {
            Text(
                text = stringResource(summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Swatches() {
    YoloTheme.PRESETS.chunked(SWATCHES_IN_ROW).forEach { row ->
        Row(modifier = Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { colour ->
                val selected = YoloTheme.seed == colour
                val shape = if (selected) RoundedCornerShape(14.dp * YoloTheme.cornerScale) else CircleShape
                val name = "#%06X".format(colour and 0xFFFFFF)
                Box(
                    modifier =
                        Modifier.weight(1f)
                            .aspectRatio(1f)
                            .clip(shape)
                            .background(Color(colour))
                            .border(if (selected) 3.dp else 0.dp, if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent, shape)
                            .selectable(selected = selected, role = Role.RadioButton) { YoloTheme.seed = colour }
                            .semantics { contentDescription = name },
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(painterResource(iconsR.drawable.mozac_ic_checkmark_24), contentDescription = null, tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun Densities() {
    val names = listOf(R.string.yolo_density_0, R.string.yolo_density_1, R.string.yolo_density_2)
    Row(modifier = Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        names.forEachIndexed { index, name ->
            val selected = YoloTheme.density == index
            val start = if (index == 0 || selected) 24.dp else 8.dp
            val end = if (index == names.lastIndex || selected) 24.dp else 8.dp
            Box(
                modifier =
                    Modifier.weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                        .selectable(selected = selected, role = Role.RadioButton) { YoloTheme.density = index },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(name),
                    maxLines = 1,
                    style = MaterialTheme.typography.labelLarge,
                    color =
                        if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Toggle(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    @StringRes summary: Int,
    shape: Shape,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Line(icon, title, summary, shape, Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange)) {
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun HelperToggle(@DrawableRes icon: Int, @StringRes title: Int, @StringRes summary: Int, helper: PageHelper) {
    var on by remember { mutableStateOf(YoloFox.isOn(helper)) }
    Toggle(icon, title, summary, middle, on) {
        on = it
        YoloFox.setHelper(helper, it)
    }
}

@Composable
private fun Link(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    @StringRes summary: Int?,
    shape: Shape,
    onClick: () -> Unit,
) {
    Line(icon, title, summary, shape, Modifier.clickable(role = Role.Button, onClick = onClick))
}

@Suppress("LongParameterList")
@Composable
private fun Line(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    @StringRes summary: Int?,
    shape: Shape,
    action: Modifier,
    end: @Composable () -> Unit = {},
) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .then(action)
                .heightIn(min = 64.dp + 6.dp * YoloTheme.density)
                .padding(horizontal = 14.dp, vertical = 10.dp + 3.dp * YoloTheme.density),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier.size(42.dp)
                    .clip(RoundedCornerShape(14.dp * YoloTheme.cornerScale))
                    .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Label(title, summary, Modifier.weight(1f).padding(horizontal = 14.dp))
        end()
    }
}
