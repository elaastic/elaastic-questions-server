/*
 * Elaastic - formative assessment system
 * Copyright (C) 2019-2026. University Toulouse 1 Capitole, University Toulouse 3 Paul Sabatier
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.elaastic.analytics.lrs

/**
 * An action that can be performed by a user.
 *
 * @property propertyString String value used to look up this action via [Action.from].
 */
enum class Action(val propertyString: String) {
    OPEN("open"),
    CLOSE("close"),
    START("start"),
    STOP("stop"),
    SKIP("skip"),
    PUBLISH("publish"),
    UNPUBLISH("unpublish"),
    UPDATE("update"),
    LOAD("load"),
    CLICK("click"),
    RESTART("restart"),
    CONSULT("consult");

    companion object {
        fun from(findValue: String): Action = Action.entries.first { it.propertyString == findValue }
    }
}