/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.yolo

import android.content.Context
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import mozilla.components.browser.state.selector.selectedTab
import mozilla.components.browser.state.store.BrowserStore
import mozilla.components.compose.base.text.Text
import mozilla.components.compose.menu.data.MenuItem
import mozilla.components.compose.menu.data.MenuItemTitle
import mozilla.components.compose.menu.data.StandardMenuItem
import mozilla.components.compose.menu.store.MenuEvent
import mozilla.components.compose.menu.ui.MenuItemIconRes
import mozilla.components.support.ktx.kotlin.tryGetHostFromUrl
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.NavGraphDirections
import org.mozilla.fenix.R
import org.mozilla.fenix.components.menu.MenuHost
import org.mozilla.fenix.components.menu.MenuItemProvider
import org.mozilla.fenix.components.menu.MenuTarget

/** The YoloFox entries of the browser menu. */
enum class YoloMenuEntry(internal val title: Int, internal val icon: Int) : MenuEvent {
    BURN(R.string.yolo_menu_burn, R.drawable.yolo_ic_fire_24),
    ERASE(R.string.yolo_menu_erase, R.drawable.yolo_ic_eraser_24),
    DARK(R.string.yolo_menu_dark, iconsR.drawable.mozac_ic_night_mode_24),
    SPEED(R.string.yolo_menu_speed, iconsR.drawable.mozac_ic_playback_speed_1_5x_24),
    LOOK(R.string.yolo_menu_look, iconsR.drawable.mozac_ic_themes_24),
}

/** Shows one [entry] and runs it. */
class YoloMenuItemProvider(
    private val entry: YoloMenuEntry,
    private val target: MenuTarget,
    private val browserStore: BrowserStore,
    private val context: Context,
    private val applicationScope: CoroutineScope,
) : MenuItemProvider {
    override val itemsFlow: StateFlow<List<MenuItem>> =
        MutableStateFlow(
            listOf(
                StandardMenuItem(
                    title = MenuItemTitle(Text.Resource(entry.title)),
                    icon = MenuItemIconRes(entry.icon),
                    onClickEvent = entry.takeIf { target != MenuTarget.CustomizeMenu },
                )
            )
        )

    override fun handles(event: MenuEvent) = target != MenuTarget.Preview && event == entry

    override fun onEvent(event: MenuEvent, menu: MenuHost) {
        when (entry) {
            YoloMenuEntry.BURN -> confirmBurn(menu)
            YoloMenuEntry.ERASE -> {
                menu.dismiss()
                YoloFox.eraseElement()
            }
            YoloMenuEntry.DARK -> {
                menu.dismiss()
                YoloFox.toggleDarkSite()
            }
            YoloMenuEntry.SPEED -> {
                menu.dismiss()
                YoloFox.showSpeed()
            }
            YoloMenuEntry.LOOK -> menu.navigate(NavGraphDirections.actionGlobalYoloFoxFragment())
        }
    }

    private fun confirmBurn(menu: MenuHost) {
        val host = browserStore.state.selectedTab?.content?.url?.tryGetHostFromUrl().orEmpty()
        menu.dismiss()
        if (host.isEmpty()) return
        val app = context.applicationContext
        MaterialAlertDialogBuilder(context)
            .setTitle(context.getString(R.string.yolo_burn_title, host))
            .setMessage(R.string.yolo_burn_message)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.yolo_burn_confirm) { _, _ ->
                YoloFox.burnSite(app, applicationScope, host) { domain, cleared ->
                    val text = if (cleared) R.string.yolo_burn_done else R.string.yolo_burn_failed
                    Toast.makeText(app, app.getString(text, domain), Toast.LENGTH_LONG).show()
                }
            }
            .show()
    }
}
