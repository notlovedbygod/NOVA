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

package org.spotube.spotube.modules.home

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** The personalised Home heading, by local time of day. */
enum class HomeGreeting {
    Morning, Afternoon, Evening, Night;

    companion object {
        /** 05–11 morning, 12–16 afternoon, 17–21 evening, otherwise night. */
        fun forHour(hour: Int): HomeGreeting = when (hour) {
            in 5..11 -> Morning
            in 12..16 -> Afternoon
            in 17..21 -> Evening
            else -> Night
        }

        fun now(clock: Clock = Clock.System, zone: TimeZone = TimeZone.currentSystemDefault()): HomeGreeting =
            forHour(clock.now().toLocalDateTime(zone).hour)
    }
}
