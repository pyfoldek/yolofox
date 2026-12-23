/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.yolo

import mozilla.components.concept.engine.history.HistoryTrackingDelegate
import mozilla.components.concept.storage.PageVisit

/** Passes page visits on to [delegate] unless ghost mode is on. */
class YoloHistoryDelegate(private val delegate: HistoryTrackingDelegate) : HistoryTrackingDelegate by delegate {
    override suspend fun onVisited(uri: String, visit: PageVisit) {
        if (!YoloFox.ghost) delegate.onVisited(uri, visit)
    }

    override suspend fun onTitleChanged(uri: String, title: String) {
        if (!YoloFox.ghost) delegate.onTitleChanged(uri, title)
    }

    override suspend fun onPreviewImageChange(uri: String, previewImageUrl: String) {
        if (!YoloFox.ghost) delegate.onPreviewImageChange(uri, previewImageUrl)
    }

    override fun shouldStoreUri(uri: String) = !YoloFox.ghost && delegate.shouldStoreUri(uri)
}
