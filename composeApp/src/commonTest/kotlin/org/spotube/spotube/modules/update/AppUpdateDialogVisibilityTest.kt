/*
 * Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.spotube.spotube.modules.update

import okio.Path.Companion.toPath
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppUpdateDialogVisibilityTest {
    private val update = AvailableAppUpdate(
        tag = "v1.0.9", version = "1.0.9", currentVersion = "1.0.8",
        highlights = emptyList(), pageUrl = "https://example.invalid", installsInApp = true)
    private val downloading = AppUpdateInstallState.Downloading(0.4f)

    @Test
    fun noUpdateMeansNoDialog() {
        assertFalse(isAppUpdateDialogShown(null, AppUpdateInstallState.Idle, sentToBackground = false))
        assertFalse(isAppUpdateDialogShown(null, downloading, sentToBackground = false))
    }

    @Test
    fun downloadInForegroundShowsDialog() {
        assertTrue(isAppUpdateDialogShown(update, downloading, sentToBackground = false))
    }

    @Test
    fun backgroundDownloadHidesDialog() {
        assertFalse(isAppUpdateDialogShown(update, downloading, sentToBackground = true))
        assertFalse(isAppUpdateDialogShown(update, AppUpdateInstallState.Downloading(null), sentToBackground = true))
    }

    @Test
    fun dialogComesBackWhenBackgroundDownloadEnds() {
        assertTrue(isAppUpdateDialogShown(update, AppUpdateInstallState.Installing, sentToBackground = true))
        assertTrue(isAppUpdateDialogShown(update, AppUpdateInstallState.Failed("x"), sentToBackground = true))
        assertTrue(isAppUpdateDialogShown(update, AppUpdateInstallState.Idle, sentToBackground = true))
    }

    @Test
    fun readyUpdateShowsUntilPostponed() {
        val ready = AppUpdateInstallState.Ready("/tmp/nova.apk".toPath())
        assertTrue(isAppUpdateDialogShown(update, ready, sentToBackground = false))
        assertFalse(isAppUpdateDialogShown(update, ready, sentToBackground = true))
    }
}
