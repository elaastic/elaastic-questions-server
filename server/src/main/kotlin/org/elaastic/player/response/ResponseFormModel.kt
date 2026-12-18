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

package org.elaastic.player.response

import org.elaastic.activity.response.ConfidenceDegree
import org.elaastic.sequence.config.ResponseSubmissionSpecification
import org.elaastic.activity.results.AttemptNum

data class ResponseFormModel(
    val interactionId: Long,
    val attempt: AttemptNum,
    val hasChoices: Boolean,
    val multipleChoice: Boolean,
    val nbItem: Int? = null,
    val firstAttemptChoices: Array<Int> = arrayOf(),
    val firstAttemptExplanation: String? = null,
    val firstAttemptConfidenceDegree: ConfidenceDegree? = null,
    val responseSubmissionSpecification: ResponseSubmissionSpecification,
    val confidenceDegreeValues: Array<ConfidenceDegree> = ConfidenceDegree.entries.toTypedArray()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as ResponseFormModel

        if (interactionId != other.interactionId) return false
        if (attempt != other.attempt) return false
        if (hasChoices != other.hasChoices) return false
        if (multipleChoice != other.multipleChoice) return false
        if (nbItem != other.nbItem) return false
        if (!firstAttemptChoices.contentEquals(other.firstAttemptChoices)) return false
        if (firstAttemptExplanation != other.firstAttemptExplanation) return false
        if (firstAttemptConfidenceDegree != other.firstAttemptConfidenceDegree) return false
        if (responseSubmissionSpecification != other.responseSubmissionSpecification) return false
        if (!confidenceDegreeValues.contentEquals(other.confidenceDegreeValues)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = interactionId.hashCode()
        result = 31 * result + attempt
        result = 31 * result + hasChoices.hashCode()
        result = 31 * result + multipleChoice.hashCode()
        result = 31 * result + nbItem.hashCode()
        result = 31 * result + firstAttemptChoices.contentHashCode()
        result = 31 * result + firstAttemptExplanation.hashCode()
        result = 31 * result + firstAttemptConfidenceDegree.hashCode()
        result = 31 * result + responseSubmissionSpecification.hashCode()
        result = 31 * result + confidenceDegreeValues.contentHashCode()
        return result
    }
}