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

package org.spotube.spotube.core.paths

import net.harawata.appdirs.AppDirsFactory
import org.spotube.spotube.core.branding.AppIdentity

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
actual class Paths {
    actual fun getApplicationCacheDirPath(): String {
        return AppDirsFactory.getInstance().getUserCacheDir(AppIdentity.DIRECTORY_NAME, null, AppIdentity.DIRECTORY_NAME)
    }

    actual fun getApplicationDataDirPath(): String {
        return AppDirsFactory.getInstance().getUserDataDir(AppIdentity.DIRECTORY_NAME, null, AppIdentity.DIRECTORY_NAME)
    }

    actual fun getUserDownloadsDirPath(): String {
        return AppDirsFactory.getInstance().getUserDownloadsDir(AppIdentity.DIRECTORY_NAME, null, null)
    }

    actual fun getMusicCacheDirPath(): String {
        return AppDirsFactory.getInstance().getUserCacheDir(AppIdentity.DIRECTORY_NAME, null, AppIdentity.DIRECTORY_NAME) + "/music_cache"
    }
}