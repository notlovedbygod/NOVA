/*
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

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WifiOnlyUpdateTest {
    @Test
    fun downloadsOnUnmeteredNetwork() =
        assertTrue(shouldDownloadInBackground(autoDownload = true, installsInApp = true, wifiOnly = true, metered = false))

    @Test
    fun waitsOnMeteredNetworkWhenWifiOnly() =
        assertFalse(shouldDownloadInBackground(autoDownload = true, installsInApp = true, wifiOnly = true, metered = true))

    @Test
    fun downloadsOnMeteredNetworkWhenWifiOnlyIsOff() =
        assertTrue(shouldDownloadInBackground(autoDownload = true, installsInApp = true, wifiOnly = false, metered = true))

    @Test
    fun neverDownloadsWithoutAutoDownloadOrInAppInstall() {
        assertFalse(shouldDownloadInBackground(autoDownload = false, installsInApp = true, wifiOnly = false, metered = false))
        assertFalse(shouldDownloadInBackground(autoDownload = true, installsInApp = false, wifiOnly = false, metered = false))
    }
}
