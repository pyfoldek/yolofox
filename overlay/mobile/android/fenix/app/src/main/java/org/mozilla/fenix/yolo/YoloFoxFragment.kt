/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.yolo

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.fragment.app.Fragment
import androidx.fragment.compose.content
import androidx.navigation.fragment.findNavController
import mozilla.components.compose.base.theme.YoloTheme
import mozilla.components.support.webextensions.WebExtensionSupport
import org.mozilla.fenix.R
import org.mozilla.fenix.e2e.SystemInsetsPaddedFragment
import org.mozilla.fenix.ext.hideToolbar
import org.mozilla.fenix.ext.requireComponents
import org.mozilla.fenix.theme.FirefoxTheme

/** The YoloFox screen: look, privacy and page tools in one place. */
class YoloFoxFragment : Fragment(), SystemInsetsPaddedFragment {

    private val lookOnOpen by lazy { look() }

    override fun onResume() {
        super.onResume()
        hideToolbar()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        lookOnOpen
        return content {
            val components = requireComponents
            var ghost by remember { mutableStateOf(YoloFox.ghost) }
            var darkPages by remember { mutableStateOf(YoloFox.darkPages) }
            var black by remember { mutableStateOf(components.settings.shouldUseOledTheme) }
            var blocker by remember {
                mutableStateOf(if (UBLOCK_ID in WebExtensionSupport.installedExtensions) Blocker.DONE else Blocker.OFFER)
            }
            BackHandler { leave() }
            FirefoxTheme {
                YoloFoxScreen(
                    ghost = ghost,
                    darkPages = darkPages,
                    black = black,
                    blocker = blocker,
                    onBack = ::leave,
                    onOpen = { findNavController().navigate(it) },
                    onGhost = {
                        ghost = it
                        YoloFox.setGhost(requireContext(), it)
                    },
                    onDarkPages = {
                        darkPages = it
                        YoloFox.setDarkPages(it)
                    },
                    onBlack = {
                        black = it
                        components.settings.shouldUseOledTheme = it
                        requireActivity().recreate()
                    },
                    onInstallBlocker = {
                        blocker = Blocker.WAIT
                        components.addonManager.installAddon(
                            url = UBLOCK_URL,
                            onSuccess = { blocker = Blocker.DONE },
                            onError = { blocker = Blocker.FAILED },
                        )
                    },
                )
            }
        }
    }

    private fun look() = Triple(YoloTheme.seed, YoloTheme.cornerScale, YoloTheme.density)

    /** Compose repaints by itself, but XML screens take the new colours only when the activity is created again. */
    private fun leave() {
        val activity = requireActivity()
        findNavController().popBackStack()
        if (look() != lookOnOpen) activity.window.decorView.post { activity.recreate() }
    }

    private companion object {
        const val UBLOCK_ID = "uBlock0@raymondhill.net"
        const val UBLOCK_URL = "https://addons.mozilla.org/firefox/downloads/latest/ublock-origin/latest.xpi"
    }
}

/** What the uBlock Origin row shows. */
internal enum class Blocker(val summary: Int) {
    OFFER(R.string.yolo_ublock_install),
    WAIT(R.string.yolo_ublock_wait),
    DONE(R.string.yolo_ublock_done),
    FAILED(R.string.yolo_ublock_failed),
}
