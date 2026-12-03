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

package org.elaastic.player.recommendation

import org.elaastic.player.explanations.ExplanationData

class IncorrectAndConfidenceDegreeComparator : Comparator<ExplanationData> {
    override fun compare(expl1: ExplanationData?, expl2: ExplanationData?): Int {
        if (expl1 == null) return if (expl2 == null) 0 else -1
        if (expl2 == null) return 1

        val score1 = expl1.score
        val score2 = expl2.score

        return when {
            score1 == score2 -> compareValues(expl1.confidenceDegree, expl2.confidenceDegree)
            score1 == null -> -1
            score2 == null -> 1
            else -> score2.compareTo(score1)
        }
    }
}
