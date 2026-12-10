/*
 * Copyright (C) 2026 NOVA contributors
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

package org.spotube.spotube.core.branding

/**
 * The fork's product identity in one place. Brand names are not translated, so they are constants rather than
 * string resources. NOVA is an independent fork of Spotube and is not affiliated with Spotify or the Spotube team.
 */
object AppIdentity {
    const val NAME = "NOVA"

    /** Folder name for the desktop data/cache directories and the Android downloads folder. */
    const val DIRECTORY_NAME = "NOVA"

    const val REPOSITORY_URL = "https://github.com/notlovedbygod/NOVA"

    /** Download page for new users (`site/`, published by `site.yml`). */
    const val DOWNLOAD_PAGE_URL = "https://notlovedbygod.github.io/NOVA/"
    const val UPSTREAM_NAME = "Spotube"
    const val UPSTREAM_REPOSITORY_URL = "https://github.com/team-spotube/spotube"
}
