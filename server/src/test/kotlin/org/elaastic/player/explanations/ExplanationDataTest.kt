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

import org.elaastic.activity.evaluation.peergrading.PeerGradingRepository
import org.elaastic.activity.evaluation.peergrading.PeerGradingService
import org.elaastic.activity.evaluation.peergrading.PeerGradingType
import org.elaastic.activity.evaluation.peergrading.draxo.DraxoEvaluation
import org.elaastic.activity.evaluation.peergrading.draxo.DraxoPeerGrading
import org.elaastic.activity.evaluation.peergrading.draxo.criteria.Criteria
import org.elaastic.activity.evaluation.peergrading.draxo.option.OptionId
import org.elaastic.activity.response.Response
import org.elaastic.activity.response.ResponseService
import org.elaastic.material.instructional.subject.SubjectService
import org.elaastic.activity.evaluation.peergrading.draxo.DraxoPeerGradingService
import org.elaastic.test.IntegrationTestingService
import org.elaastic.test.directive.tGiven
import org.elaastic.test.directive.tThen
import org.elaastic.test.directive.tWhen
import org.elaastic.user.User
import org.elaastic.user.UserService
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import javax.persistence.EntityManager
import javax.transaction.Transactional

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
class ExplanationDataTest(
    @Autowired val integrationTestingService: IntegrationTestingService,
    @Autowired val userService: UserService,
    @Autowired val peerGradingRepository: PeerGradingRepository,
    @Autowired val entityManager: EntityManager,
    @Autowired val subjectService: SubjectService,
    @Autowired val peerGradingService: PeerGradingService,
    @Autowired var responseService: ResponseService,
    @Autowired val draxoPeerGradingService: DraxoPeerGradingService,
) {


    @Test
    fun `test de la fonction getNbEvaluation`() {
        val grader: User = integrationTestingService.getNLearners(1).first()
        var response: Response = integrationTestingService.getAnyResponse()
        val teacher: User = response.statement.owner

        response = responseService.updateMeanGradeAndEvaluationCount(response)

        assertEquals(
            1,
            response.evaluationCount
        ) //The response come from the integrationTestingService with 1 likert evaluation
        assertEquals(0, response.draxoEvaluationCount)
        assertEquals(0, response.evaluationHiddenCount)

        tGiven("A peerGrading of the response given by another student") {
            DraxoPeerGrading(
                grader = grader,
                response = response,
                draxoEvaluation = DraxoEvaluation().addEvaluation(Criteria.D, OptionId.NO),
                lastSequencePeerGrading = false
            ).tWhen("the peer grading is saved and varaibles are updated") { peerGrading ->
                peerGradingRepository.save(peerGrading)
                response = responseService.updateMeanGradeAndEvaluationCount(response)
                entityManager.clear()
                peerGrading
            }.tThen("variables are set as expected") { peerGrading ->
                assertEquals(1, draxoPeerGradingService.findAllDraxo(response).size)
                assertEquals(2, response.evaluationCount)
                assertEquals(1, response.draxoEvaluationCount)
                assertEquals(0, response.evaluationHiddenCount)
                peerGrading
            }.tThen("The number of evaluations should be 2 for the student and the teacher") { peerGrading ->
                response = responseService.responseRepository.findById(response.id!!).get()
                response = responseService.updateMeanGradeAndEvaluationCount(response)
                val explanationData = ExplanationData(response, false)
                assertEquals(2, explanationData.getNbEvaluation(false))
                assertEquals(2, explanationData.getNbEvaluation(true))
                peerGrading
            }.tWhen("The peerGrading is hidden by the teacher") { peerGrading ->
                peerGradingService.markAsHidden(teacher, peerGrading)
            }.tThen("The number of evaluations should be 1 for the student and 2 for the teacher") {
                response = responseService.responseRepository.findById(response.id!!).get()
                val explanationData = ExplanationData(response, false)
                assertEquals(1, explanationData.getNbEvaluation(false))
                assertEquals(2, explanationData.getNbEvaluation(true))
            }
        }

    }

    @Test
    fun countsVisibleEvaluationsAcrossModalities() {
        val grader: User = integrationTestingService.getNLearners(1).first()
        var response: Response = integrationTestingService.getAnyResponse()
        val teacher: User = response.statement.owner

        response = responseService.updateMeanGradeAndEvaluationCount(response)

        assertEquals(
            1,
            response.evaluationCount
        ) //The response comes from the integrationTestingService with 1 likert evaluation
        assertEquals(0, response.draxoEvaluationCount)
        assertEquals(0, response.evaluationHiddenCount)

        tGiven("A peerGrading of the response given by another student") {
            DraxoPeerGrading(
                grader = grader,
                response = response,
                draxoEvaluation = DraxoEvaluation().addEvaluation(Criteria.D, OptionId.NO),
                lastSequencePeerGrading = false
            ).tWhen("the peer grading is saved and varaibles are updated") { draxoPeerGrading ->
                peerGradingRepository.save(draxoPeerGrading)
                response = responseService.updateMeanGradeAndEvaluationCount(response)
                entityManager.clear()
                draxoPeerGrading
            }
        }.tThen("variables are set as expected") { draxoPeerGrading ->
            assertEquals(1, draxoPeerGradingService.findAllDraxo(response).size, "There should be 1 draxo evaluation")
            assertEquals(2, response.evaluationCount, "There should be 2 evaluations (1 likert and 1 draxo)")
            assertEquals(1, response.draxoEvaluationCount, "There should be 1 draxo evaluation")
            assertEquals(0, response.evaluationHiddenCount, "There should be 0 hidden evaluations")
            draxoPeerGrading
        }.tThen("The number of evaluations should be 2 for the student and the teacher") { draxoPeerGrading ->
            response = responseService.responseRepository.findById(response.id!!).get()
            response = responseService.updateMeanGradeAndEvaluationCount(response)
            val explanationData = ExplanationData(response, false)

            assertEquals(2, explanationData.getVisibleEvaluationCount())
            draxoPeerGrading
        }.tWhen("The DRAXO evaluation is hidden by the teacher") { draxoPeerGrading ->
            peerGradingService.markAsHidden(teacher, draxoPeerGrading)
        }.tThen("One evaluation remains visible") {
            response = responseService.responseRepository.findById(response.id!!).get()
            assertEquals(1, ExplanationData(response, false).getVisibleEvaluationCount())
        }.tWhen("The likert evaluation is hidden by the teacher") {
            response = responseService.responseRepository.findById(response.id!!).get()
            peerGradingRepository.findAllByResponseAndType(response, PeerGradingType.LIKERT).forEach {
                peerGradingService.markAsHidden(teacher, it)
                peerGradingService.markAsHidden(teacher, it)
            }
        }.tThen("Only the total hidden count changes, even when hiding twice") {
            response = responseService.responseRepository.findById(response.id!!).get()
            val explanationData = ExplanationData(response, false)
            assertEquals(2, response.evaluationHiddenCount)
            assertEquals(0, explanationData.getNbEvaluation(false))
            assertEquals(2, explanationData.getNbEvaluation(true))
        }.tWhen("The Likert evaluation is shown again") {
            val evaluation = peerGradingRepository.findAllByResponseAndType(response, PeerGradingType.LIKERT).single()
            peerGradingService.markAsShow(teacher, evaluation)
            peerGradingService.markAsShow(teacher, evaluation)
        }.tThen("Only the DRAXO evaluation remains hidden") {
            response = responseService.responseRepository.findById(response.id!!).get()
            val explanationData = ExplanationData(response, false)
            assertEquals(1, response.evaluationHiddenCount)
            assertEquals(1, explanationData.getNbEvaluation(false))
            assertEquals(listOf(PeerGradingType.LIKERT), peerGradingService.findVisibleEvaluations(response).map { it.type })
        }.tWhen("The visible evaluation is removed") {
            val evaluation = peerGradingRepository.findAllByResponseAndType(response, PeerGradingType.LIKERT).single()
            peerGradingService.markAsRemoved(teacher, evaluation)
        }.tThen("Removed evaluations no longer contribute to the count or list") {
            response = responseService.responseRepository.findById(response.id!!).get()
            assertEquals(0, ExplanationData(response, false).getVisibleEvaluationCount())
            assertEquals(0, peerGradingService.findVisibleEvaluations(response).size)
        }
    }
}
