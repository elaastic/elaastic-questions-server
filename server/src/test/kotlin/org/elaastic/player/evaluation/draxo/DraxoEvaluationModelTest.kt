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

package org.elaastic.player.evaluation.draxo

import org.elaastic.activity.evaluation.peergrading.draxo.DraxoEvaluation
import org.elaastic.activity.evaluation.peergrading.draxo.DraxoPeerGrading
import org.elaastic.activity.evaluation.peergrading.draxo.criteria.Criteria
import org.elaastic.activity.evaluation.peergrading.draxo.option.OptionId
import org.elaastic.material.instructional.subject.SubjectService
import org.elaastic.test.IntegrationTestingService
import org.elaastic.test.directive.tGiven
import org.elaastic.test.directive.tThen
import org.elaastic.test.directive.tWhen
import org.elaastic.moderation.UtilityGrade
import org.elaastic.player.evaluation.draxo.DraxoEvaluationModel
import org.elaastic.user.UserService
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import java.math.BigDecimal
import javax.persistence.EntityManager

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DraxoEvaluationModelTest(
    @Autowired val integrationTestingService: IntegrationTestingService,
    @Autowired val userService: UserService,
    @Autowired val entityManager: EntityManager,
    @Autowired val subjectService: SubjectService,
) {

    @Test
    fun `isUtilityGradeSelected should return true if the given utility grade is selected`() {
        val utilityGrade = UtilityGrade.AGREE

        tGiven("a DraxoEvaluationModel with a utility grade") {
            DraxoEvaluationModel(
                graderName = "graderName",
                graderNum = 1,
                score = null,
                draxoEvaluation = DraxoEvaluation(),
                userCanDisplayStudentsIdentity = false,
                draxoPeerGradingId = null,
                utilityGrade = utilityGrade,
                hiddenByTeacher = false,
                responseId = null,
                draxoPeerGrading = null
            )
        }.tThen("the utility grade should be selected") { draxoEvaluationModel ->
            assertTrue(draxoEvaluationModel.feedback.isUtilityGradeSelected(utilityGrade))
            assertFalse(draxoEvaluationModel.feedback.isUtilityGradeSelected(UtilityGrade.DISAGREE))
            assertFalse(draxoEvaluationModel.feedback.isUtilityGradeSelected(UtilityGrade.STRONGLY_AGREE))
            assertFalse(draxoEvaluationModel.feedback.isUtilityGradeSelected(UtilityGrade.STRONGLY_DISAGREE))

        }
    }

    @Test
    fun `isReported should return true if the student has reported this peer grading`() {
        val grader = integrationTestingService.getTestStudent()
        val response = integrationTestingService.getAnyResponse()
        tGiven("a DraxoEvaluationModel with a reported peer grading") {
            DraxoPeerGrading(
                grader = grader,
                response = response,
                draxoEvaluation = DraxoEvaluation().addEvaluation(Criteria.D, OptionId.NO),
                lastSequencePeerGrading = false
            )
        }.tWhen("the peer grading is reported") {
            it.reportReasons = "reportReasons"
            it
        }.tThen("the peer grading should be reported") { draxoPeerGrading ->
            val draxoEvaluationModel = DraxoEvaluationModel(
                graderName = "graderName",
                graderNum = 1,
                score = null,
                draxoEvaluation = DraxoEvaluation(),
                userCanDisplayStudentsIdentity = false,
                draxoPeerGradingId = null,
                utilityGrade = null,
                hiddenByTeacher = false,
                responseId = null,
                draxoPeerGrading = draxoPeerGrading
            )
            assertTrue(draxoEvaluationModel.isReported())
        }
    }

    @Test
    fun `canBeReacted should return true if the student can react to this peer grading`() {
        val grader = integrationTestingService.getTestStudent()
        val response = integrationTestingService.getAnyResponse()
        tGiven("a DraxoEvaluationModel with a peer grading that can be reacted") {
            DraxoPeerGrading(
                grader = grader,
                response = response,
                draxoEvaluation = DraxoEvaluation().addEvaluation(Criteria.D, OptionId.NO, "explanation"),
                lastSequencePeerGrading = false
            )
        }.tThen("the peer grading should be able to be reacted") { draxoPeerGrading ->
            val draxoEvaluationModel = DraxoEvaluationModel(
                graderName = "graderName",
                graderNum = 1,
                score = null,
                draxoEvaluation = DraxoEvaluation(),
                userCanDisplayStudentsIdentity = false,
                draxoPeerGradingId = null,
                utilityGrade = null,
                hiddenByTeacher = false,
                responseId = null,
                draxoPeerGrading = draxoPeerGrading
            )
            draxoEvaluationModel.canBeReacted()
            assertFalse(draxoEvaluationModel.isReported())
            assertFalse(draxoEvaluationModel.hiddenByTeacher)
            assertTrue(draxoEvaluationModel.canBeReacted())
        }
    }

    @Test
    fun `canBeReacted should return false to a peer grading with DONT_KNOW OptionId`() {
        val grader = integrationTestingService.getTestStudent()
        val response = integrationTestingService.getAnyResponse()
        tGiven("a DraxoEvaluationModel with a peer grading that cannot be reacted") {
            DraxoPeerGrading(
                grader = grader,
                response = response,
                draxoEvaluation = DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.YES)
                    .addEvaluation(
                        Criteria.R,
                        OptionId.DONT_KNOW
                    ), // You can't react to a peer grading with a DONT_KNOW OptionId selected
                lastSequencePeerGrading = false
            )
        }.tThen("the peer grading should not be able to be reacted") { draxoPeerGrading ->
            val draxoEvaluationModel = DraxoEvaluationModel(
                graderName = "graderName",
                graderNum = 1,
                score = null,
                draxoEvaluation = draxoPeerGrading.getDraxoEvaluation(),
                userCanDisplayStudentsIdentity = false,
                draxoPeerGradingId = null,
                utilityGrade = null,
                hiddenByTeacher = false,
                responseId = null,
                draxoPeerGrading = draxoPeerGrading
            )
            assertFalse(draxoEvaluationModel.canBeReacted())
        }
    }

    @Test
    fun `canBeReacted should return false to a peer grading with NO_OPINION OptionId`() {
        val grader = integrationTestingService.getTestStudent()
        val response = integrationTestingService.getAnyResponse()
        tGiven("a DraxoEvaluationModel with a peer grading that cannot be reacted") {
            DraxoPeerGrading(
                grader = grader,
                response = response,
                draxoEvaluation = DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.YES)
                    .addEvaluation(Criteria.R, OptionId.YES)
                    .addEvaluation(
                        Criteria.A,
                        OptionId.NO_OPINION
                    ), // You can't react to a peer grading with a NO_OPINION OptionId selected
                lastSequencePeerGrading = false
            )
        }.tThen("the peer grading should not be able to be reacted") { draxoPeerGrading ->
            val draxoEvaluationModel = DraxoEvaluationModel(
                graderName = "graderName",
                graderNum = 1,
                score = null,
                draxoEvaluation = draxoPeerGrading.getDraxoEvaluation(),
                userCanDisplayStudentsIdentity = false,
                draxoPeerGradingId = null,
                utilityGrade = null,
                hiddenByTeacher = false,
                responseId = null,
                draxoPeerGrading = draxoPeerGrading
            )
            assertFalse(draxoEvaluationModel.canBeReacted())
        }
    }

    @Test
    fun `canBeReacted should return false to a peer grading with hiddenByTeacher`() {
        val grader = integrationTestingService.getTestStudent()
        val response = integrationTestingService.getAnyResponse()
        tGiven("a DraxoEvaluationModel with a peer grading that cannot be reacted") {
            val draxoPeerGrading = DraxoPeerGrading(
                grader = grader,
                response = response,
                draxoEvaluation = DraxoEvaluation().addEvaluation(Criteria.D, OptionId.NO, "explanation"),
                lastSequencePeerGrading = false,
            )
            DraxoEvaluationModel(
                graderName = "graderName",
                graderNum = 1,
                score = null,
                draxoEvaluation = DraxoEvaluation(),
                userCanDisplayStudentsIdentity = false,
                draxoPeerGradingId = null,
                utilityGrade = null,
                hiddenByTeacher = true, // The teacher has hidden this peer grading, so a student can't react to it
                responseId = null,
                draxoPeerGrading = draxoPeerGrading
            )
        }.tThen("the peer grading should not be able to be reacted") {
            assertFalse(it.canBeReacted())
        }
    }

    @Test
    fun `canBeReacted should return false to a peer grading that have been reported`() {
        val grader = integrationTestingService.getTestStudent()
        val response = integrationTestingService.getAnyResponse()
        tGiven("a DraxoEvaluationModel with a peer grading that cannot be reacted") {
            val draxoPeerGrading = DraxoPeerGrading(
                grader = grader,
                response = response,
                draxoEvaluation = DraxoEvaluation().addEvaluation(Criteria.D, OptionId.NO, "explanation"),
                lastSequencePeerGrading = false,
            )
            draxoPeerGrading.reportReasons =
                "reportReasons" // The student has reported this peer grading, so a student can't react to it
            DraxoEvaluationModel(
                graderName = "graderName",
                graderNum = 1,
                score = null,
                draxoEvaluation = DraxoEvaluation(),
                userCanDisplayStudentsIdentity = false,
                draxoPeerGradingId = null,
                utilityGrade = null,
                hiddenByTeacher = false,
                responseId = null,
                draxoPeerGrading = draxoPeerGrading
            )
        }.tThen("the peer grading should not be able to be reacted") {
            assertTrue(it.isReported())
            assertFalse(it.canBeReacted())
        }
    }

    @Test
    fun `a DRAXO grid without written feedback can still be rated and hidden`() {
        val grader = integrationTestingService.getTestStudent()
        val response = integrationTestingService.getAnyResponse()
        tGiven("a DraxoEvaluationModel with a peer grading without written feedback") {
            DraxoPeerGrading(
                grader = grader,
                response = response,
                draxoEvaluation = DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.YES)
                    .addEvaluation(Criteria.R, OptionId.YES)
                    .addEvaluation(Criteria.A, OptionId.YES)
                    .addEvaluation(Criteria.X, OptionId.YES)
                    .addEvaluation(Criteria.O, OptionId.NO),
                lastSequencePeerGrading = false
            )
        }.tThen("the peer grading should not offer reactions") { draxoPeerGrading ->
            val draxoEvaluationModel = DraxoEvaluationModel(
                1,
                draxoPeerGrading,
                canReactOnPeerGrading = true,
                canHidePeerGrading = true,
            )
            assertFalse(draxoEvaluationModel.isReported())
            assertFalse(draxoEvaluationModel.hiddenByTeacher)
            assertTrue(draxoEvaluationModel.feedback.canReact)
            assertTrue(draxoEvaluationModel.feedback.canChangeVisibility)
            assertNull(draxoEvaluationModel.feedback.text)
        }
    }

    @Test
    fun `canBeReacted should return true if the first criteria is NO`() {
        val grader = integrationTestingService.getTestStudent()
        val response = integrationTestingService.getAnyResponse()
        tGiven("a DraxoEvaluationModel with a peer grading that can be reacted") {
            DraxoPeerGrading(
                grader = grader,
                response = response,
                draxoEvaluation = DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.NO, "explanation"),
                lastSequencePeerGrading = false
            )
        }.tThen("the peer grading should be able to be reacted") { draxoPeerGrading ->
            val draxoEvaluationModel = DraxoEvaluationModel(
                1,
                draxoPeerGrading,
                false
            )
            assertFalse(draxoEvaluationModel.isReported())
            assertFalse(draxoEvaluationModel.hiddenByTeacher)
            assertEquals(OptionId.NO, draxoEvaluationModel.draxoEvaluation[Criteria.D])
            assertTrue(draxoEvaluationModel.canBeReacted())
        }
    }

    @Test
    fun `canBeReacted should return false if the first criteria is DONT_KNOW`() {
        val grader = integrationTestingService.getTestStudent()
        val response = integrationTestingService.getAnyResponse()
        tGiven("a DraxoEvaluationModel with a peer grading that can be reacted") {
            DraxoPeerGrading(
                grader = grader,
                response = response,
                draxoEvaluation = DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.NO, "explanation"),
                lastSequencePeerGrading = false
            )
        }.tThen("the peer grading should be able to be reacted") { draxoPeerGrading ->
            val draxoEvaluationModel = DraxoEvaluationModel(
                1,
                draxoPeerGrading,
                false
            )
            assertFalse(draxoEvaluationModel.isReported())
            assertFalse(draxoEvaluationModel.hiddenByTeacher)
            assertEquals(OptionId.NO, draxoEvaluationModel.draxoEvaluation[Criteria.D])
            assertTrue(draxoEvaluationModel.canBeReacted())
        }
    }

    @Test
    fun `prettyScore with a score of 0 should return -`() {
        val grader = integrationTestingService.getTestStudent()
        val response = integrationTestingService.getAnyResponse()
        tGiven("a DraxoEvaluationModel with a score of 0") {
            DraxoPeerGrading(
                grader = grader,
                response = response,
                draxoEvaluation = DraxoEvaluation().addEvaluation(
                    Criteria.D,
                    OptionId.NO,
                    "explanation"
                ), // The score is null
                lastSequencePeerGrading = false
            )
        }.tThen("the score should be 0") { draxoPeerGrading ->
            val draxoEvaluationModel = DraxoEvaluationModel(
                1,
                draxoPeerGrading,
                false
            )
            assertNull(draxoEvaluationModel.score)
            assertEquals("-", draxoEvaluationModel.prettyScore())
        }
    }

    @Test
    fun `prettyScore with a score of 1 should return 1`() {
        val grader = integrationTestingService.getTestStudent()
        val response = integrationTestingService.getAnyResponse()
        tGiven("a DraxoEvaluationModel with a score of 1") {
            DraxoPeerGrading(
                grader = grader,
                response = response,
                draxoEvaluation = DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.YES)
                    .addEvaluation(Criteria.R, OptionId.NO, "explanation"), // The score is 1
                lastSequencePeerGrading = false
            )
        }.tThen("the score should be 1") { draxoPeerGrading ->
            val draxoEvaluationModel = DraxoEvaluationModel(
                1,
                draxoPeerGrading,
                false
            )
            assertEquals(BigDecimal(1), draxoEvaluationModel.score)
            assertEquals("1", draxoEvaluationModel.prettyScore())
        }
    }

    @Test
    fun `prettyScore with a score of 5,0 should return 5`() {
        val grader = integrationTestingService.getTestStudent()
        val response = integrationTestingService.getAnyResponse()
        tGiven("a DraxoEvaluationModel with a score of 1") {
            DraxoPeerGrading(
                grader = grader,
                response = response,
                draxoEvaluation = DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.YES)
                    .addEvaluation(Criteria.R, OptionId.YES)
                    .addEvaluation(Criteria.A, OptionId.YES)
                    .addEvaluation(Criteria.X, OptionId.YES)
                    .addEvaluation(Criteria.O, OptionId.NO),
                lastSequencePeerGrading = false
            )
        }.tThen("the score should be 1") { draxoPeerGrading ->
            val draxoEvaluationModel = DraxoEvaluationModel(
                1,
                draxoPeerGrading,
                false
            )
            assertEquals("5", draxoEvaluationModel.prettyScore())
        }
    }
}