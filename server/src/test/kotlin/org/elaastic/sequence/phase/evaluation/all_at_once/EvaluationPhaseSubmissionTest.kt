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

package org.elaastic.sequence.phase.evaluation.all_at_once

import org.elaastic.activity.evaluation.peergrading.LikertEvaluation
import org.elaastic.sequence.phase.evaluation.all_at_once.AllAtOnceEvaluationPhaseExecutionController.Companion.MIN_JUSTIFICATION_LENGTH
import org.elaastic.sequence.phase.evaluation.all_at_once.AllAtOnceEvaluationPhaseExecutionController.EvaluationPhaseSubmission
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

internal class EvaluationPhaseSubmissionTest {

    private val validJustification = "j".repeat(MIN_JUSTIFICATION_LENGTH)

    private fun submission(
        grades: Map<Long, Int>,
        justifications: Map<Long, String> = emptyMap()
    ) = EvaluationPhaseSubmission(
        id = 1,
        choiceList = null,
        confidenceDegree = null,
        explanation = null
    ).also {
        it.grades.putAll(grades)
        it.justifications.putAll(justifications)
    }

    @Nested
    inner class WithoutJustifications {

        @Test
        fun `no grades gives no evaluation`() {
            assertEquals(emptyList<LikertEvaluation>(), submission(emptyMap()).parseEvaluations(false))
        }

        @Test
        fun `all grades are considered, including -1 (no grade)`() {
            assertEquals(
                listOf(LikertEvaluation(10, 4), LikertEvaluation(11, -1)),
                submission(mapOf(10L to 4, 11L to -1)).parseEvaluations(false)
            )
        }

        @Test
        fun `submitted justifications are ignored`() {
            assertEquals(
                listOf(LikertEvaluation(10, 4)),
                submission(mapOf(10L to 4), mapOf(10L to validJustification)).parseEvaluations(false)
            )
        }
    }

    @Nested
    inner class WithJustifications {

        @Test
        fun `a grade with a valid justification is considered`() {
            assertEquals(
                listOf(LikertEvaluation(10, 4, validJustification)),
                submission(mapOf(10L to 4), mapOf(10L to validJustification)).parseEvaluations(true)
            )
        }

        @Test
        fun `-1 (no grade) with a valid justification is considered`() {
            assertEquals(
                listOf(LikertEvaluation(10, -1, validJustification)),
                submission(mapOf(10L to -1), mapOf(10L to validJustification)).parseEvaluations(true)
            )
        }

        @Test
        fun `the justification is trimmed`() {
            assertEquals(
                listOf(LikertEvaluation(10, 4, validJustification)),
                submission(mapOf(10L to 4), mapOf(10L to "  \n$validJustification \t")).parseEvaluations(true)
            )
        }

        @Test
        fun `a grade without justification is ignored`() {
            assertEquals(
                emptyList<LikertEvaluation>(),
                submission(mapOf(10L to 4)).parseEvaluations(true)
            )
        }

        @Test
        fun `a grade with an empty justification is ignored`() {
            assertEquals(
                emptyList<LikertEvaluation>(),
                submission(mapOf(10L to 4), mapOf(10L to "")).parseEvaluations(true)
            )
        }

        @Test
        fun `a grade with a too short justification is ignored`() {
            assertEquals(
                emptyList<LikertEvaluation>(),
                submission(mapOf(10L to 4), mapOf(10L to "j".repeat(MIN_JUSTIFICATION_LENGTH - 1)))
                    .parseEvaluations(true)
            )
        }

        @Test
        fun `a justification too short once trimmed is ignored`() {
            assertEquals(
                emptyList<LikertEvaluation>(),
                submission(mapOf(10L to 4), mapOf(10L to " ".repeat(MIN_JUSTIFICATION_LENGTH + 2) + "j"))
                    .parseEvaluations(true)
            )
        }

        @Test
        fun `a justification without grade is ignored`() {
            assertEquals(
                emptyList<LikertEvaluation>(),
                submission(emptyMap(), mapOf(10L to validJustification)).parseEvaluations(true)
            )
        }

        @Test
        fun `only the complete evaluations are kept from a mixed submission`() {
            assertEquals(
                listOf(LikertEvaluation(10, 4, validJustification)),
                submission(
                    grades = mapOf(10L to 4, 11L to 2, 12L to 5),
                    justifications = mapOf(10L to validJustification, 11L to "j", 13L to validJustification)
                ).parseEvaluations(true)
            )
        }
    }
}
