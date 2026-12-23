/*
 * Elaastic - formative assessment system
 * Copyright (C) 2019. University Toulouse 1 Capitole, University Toulouse 3 Paul Sabatier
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

package org.elaastic.activity.results

import org.elaastic.activity.response.ConfidenceDegree

typealias NumberOfOccurrence = Int

data class ConfidenceDistribution(
    val confidencePerChoice: List<ConfidenceDistributionOnResponse>
) {
    fun toJSON(): Map<ItemIndex, Map<ConfidenceDegree, NumberOfOccurrence>> {
        val data = mutableMapOf<ItemIndex, Map<ConfidenceDegree, NumberOfOccurrence>>()

        for ((i, element) in confidencePerChoice.withIndex()) {
            val currentChoice = element
            val dataResponse = mutableMapOf<ConfidenceDegree, NumberOfOccurrence>()
            for (currentConfidence in ConfidenceDegree.entries) {
                dataResponse[currentConfidence] = currentChoice.nbResponseByConfidence[currentConfidence.ordinal]
            }
            data[i] = dataResponse
        }

        return data
    }
}
