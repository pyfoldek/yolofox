/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.yolo

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.StyleRes
import androidx.core.content.edit
import com.google.android.material.color.ColorResourcesOverride
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import mozilla.components.compose.base.theme.YoloTheme
import mozilla.components.concept.engine.Engine
import mozilla.components.support.ktx.kotlin.tryGetHostFromUrl
import mozilla.components.support.webextensions.BuiltInWebExtensionController
import org.json.JSONObject
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.components
import org.mozilla.fenix.ext.getPreferenceKey
import org.mozilla.fenix.utils.Settings

/** Everything YoloFox adds to the browser and that is not a screen. */
object YoloFox {
    private const val PREFS = "yolofox"
    private const val DEFAULTS_VERSION = 1

    private lateinit var prefs: SharedPreferences

    private val pageTools =
        BuiltInWebExtensionController(
            extensionId = "pagetools@yolofox.app",
            extensionUrl = "resource://android/assets/extensions/yolofox/",
            defaultPort = "yolofox",
        )

    /** Ghost mode: nothing is written to history and every site permission request is refused. */
    @Volatile
    var ghost: Boolean = false
        private set

    /** Whether light pages are shown dark on every site. */
    val darkPages: Boolean
        get() = prefs.getBoolean("dark_pages", false)

    /** Runs first in the main process, before settings, the engine or any screen exist. */
    fun start(context: Context) {
        YoloTheme.load(context)
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        ghost = prefs.getBoolean("ghost", false)
        if (prefs.getInt("defaults", 0) < DEFAULTS_VERSION) {
            writePrivateDefaults(context)
            prefs.edit { putInt("defaults", DEFAULTS_VERSION) }
        }
    }

    /** Installs the bundled extension that erases page elements and darkens pages. */
    fun installPageTools(engine: Engine) = pageTools.install(engine)

    fun setGhost(context: Context, enabled: Boolean) {
        ghost = enabled
        prefs.edit { putBoolean("ghost", enabled) }
        applyGhost(context.components.core.engine, context.components.settings)
    }

    /** Ghost mode also turns on stronger protection against fingerprinting in normal tabs. */
    fun applyGhost(engine: Engine, settings: Settings) {
        val usual = settings.blockSuspectedFingerprinters && settings.useCustomTrackingProtection
        engine.settings.fingerprintingProtection = ghost || usual || settings.useStrictTrackingProtection
    }

    fun setDarkPages(enabled: Boolean) {
        prefs.edit { putBoolean("dark_pages", enabled) }
        send("darkAll") { put("on", enabled) }
    }

    /** Starts picking elements to hide on the page the user is looking at. */
    fun eraseElement() = send("erase")

    /** Switches the dark look of the current site only. */
    fun toggleDarkSite() = send("darkSite")

    /**
     * Forgets a site completely: its tabs, cookies, storage, cache, permissions and history.
     *
     * @param host Any host of the site; the whole registrable domain is cleared.
     * @param onDone Invoked on the main thread with the domain and whether everything was cleared.
     */
    fun burnSite(context: Context, scope: CoroutineScope, host: String, onDone: (String, Boolean) -> Unit) {
        val components = context.applicationContext.components
        scope.launch(Dispatchers.Main) {
            val domain = components.publicSuffixList.getPublicSuffixPlusOne(host).await() ?: host

            fun String.ofSite() = tryGetHostFromUrl().let { it == domain || it.endsWith(".$domain") }

            val tabs = components.core.store.state.tabs.filter { it.content.url.ofSite() }.map { it.id }
            components.useCases.tabsUseCases.removeTabs(tabs)
            send("forget") { put("host", domain) }

            val history = components.core.historyStorage
            val historyCleared =
                runCatching {
                        history
                            .getDetailedVisits(0, System.currentTimeMillis())
                            .map { it.url }
                            .distinct()
                            .filter { it.ofSite() }
                            .forEach { history.deleteVisitsFor(it) }
                    }
                    .isSuccess
            components.core.engine.clearData(
                host = domain,
                onSuccess = { onDone(domain, historyCleared) },
                onError = { onDone(domain, false) },
            )
        }
    }

    private fun send(command: String, fill: JSONObject.() -> Unit = {}) =
        pageTools.sendBackgroundMessage(JSONObject().put("cmd", command).apply(fill))

    /** Repaints XML screens with the current accent. Needs Android 11; older versions keep the default accent. */
    fun paint(activity: Activity, @StyleRes theme: Int) {
        val colors =
            yoloColorIds.flatMap { (mode, ids) ->
                val roles = YoloTheme.roles(mode)
                ids.map { (role, id) -> id to roles.getValue(role) }
            }
        if (ColorResourcesOverride.getInstance()?.applyIfPossible(activity, colors.toMap()) == true) {
            // The call above also applies Material's own palette on top of the theme: put ours back.
            activity.theme.applyStyle(theme, true)
        }
    }

    private fun writePrivateDefaults(context: Context) {
        val off =
            listOf(
                R.string.pref_key_telemetry,
                R.string.pref_key_marketing_telemetry,
                R.string.pref_key_daily_usage_ping,
                R.string.pref_key_experimentation_v2,
                R.string.pref_key_show_search_suggestions,
                R.string.pref_key_show_trending_search_suggestions,
                R.string.pref_key_show_sponsored_suggestions,
                R.string.pref_key_show_nonsponsored_suggestions,
                R.string.pref_key_enable_fxsuggest,
                R.string.pref_key_enable_contile,
                R.string.pref_key_pocket_homescreen_recommendations,
                R.string.pref_key_pocket_sponsored_stories,
                R.string.pref_key_enable_longfox,
                R.string.pref_key_terms_prompt_enabled,
                R.string.pref_key_tracking_protection_standard_option,
                R.string.pref_key_tracking_protection_custom_option,
            )
        val on =
            listOf(
                R.string.pref_key_tracking_protection,
                R.string.pref_key_tracking_protection_strict_default,
                R.string.pref_key_privacy_enable_global_privacy_control,
                R.string.pref_key_https_only,
                R.string.pref_key_https_only_in_all_tabs,
                R.string.pref_key_enable_oled_theme,
                R.string.pref_key_toolbar_bottom,
            )
        context.getSharedPreferences(Settings.FENIX_PREFERENCES, Context.MODE_PRIVATE).edit {
            off.forEach { putBoolean(context.getPreferenceKey(it), false) }
            on.forEach { putBoolean(context.getPreferenceKey(it), true) }
            putBoolean(context.getPreferenceKey(R.string.pref_key_toolbar_top), false)
        }
    }
}
