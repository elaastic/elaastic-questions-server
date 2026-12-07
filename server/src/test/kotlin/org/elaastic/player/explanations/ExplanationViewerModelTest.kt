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

package org.elaastic.player.explanations

import org.elaastic.player.recommendation.IncorrectAndMeanGradeComparator
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ExplanationViewerModelTest {

    private val correctResponse = ResponseData(choices = listOf(1), score = 100, correct = true)
    private val incorrectResponse = ResponseData(choices = listOf(2), score = 0, correct = false)

    @Test
    fun `popup provides access to two incorrect responses omitted from the excerpt`() {
        val model = ChoiceExplanationViewerModel(
            explanationsByResponse = mapOf(
                correctResponse to emptyList(),
                incorrectResponse to listOf(
                    ExplanationData(responseId = 1, content = "First explanation"),
                    ExplanationData(responseId = 2, content = "Second explanation"),
                ),
            ),
        )

        assertTrue(model.explanationsExcerpt.isEmpty())
        assertTrue(model.hasMoreThanExcerpt)
    }

    @Test
    fun `incorrect responses outside the popup do not count as additional explanations`() {
        val model = ChoiceExplanationViewerModel(
            explanationsByResponse = mapOf(
                correctResponse to listOf(ExplanationData(responseId = 1, content = "Correct explanation")),
                incorrectResponse to listOf(ExplanationData(responseId = 2, content = "Incorrect explanation")),
            ),
            showOnlyCorrectResponse = true,
        )

        assertFalse(model.hasMoreThanExcerpt)
    }

    @Test
    fun `recommended incorrect responses count when the popup displays them`() {
        val model = ChoiceExplanationViewerModel(
            explanationsByResponse = mapOf(
                correctResponse to emptyList(),
                incorrectResponse to (1L..4L).map { ExplanationData(responseId = it, content = "Incorrect explanation") },
            ),
            showOnlyCorrectResponse = true,
            recommendedExplanationsComparator = IncorrectAndMeanGradeComparator(),
        )

        assertTrue(model.hasMoreThanExcerpt)
    }

    @Test
    fun `the teacher explanation already displayed alongside the excerpt does not require a popup`() {
        val model = OpenExplanationViewerModel(
            explanations = listOf(
                TeacherExplanationData(responseId = 1, content = "Teacher explanation"),
                ExplanationData(responseId = 2, content = "First student explanation"),
                ExplanationData(responseId = 3, content = "Second student explanation"),
                ExplanationData(responseId = 4, content = "Third student explanation"),
            ),
        )

        assertFalse(model.hasMoreThanExcerpt)
    }
}
