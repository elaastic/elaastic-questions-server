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

package org.elaastic.moderation

import org.elaastic.activity.evaluation.peergrading.LikertPeerGrading
import org.elaastic.activity.evaluation.peergrading.PeerGradingRepository
import org.elaastic.activity.evaluation.peergrading.draxo.DraxoEvaluation
import org.elaastic.activity.evaluation.peergrading.draxo.DraxoPeerGrading
import org.elaastic.activity.evaluation.peergrading.draxo.criteria.Criteria
import org.elaastic.activity.evaluation.peergrading.draxo.option.OptionId
import org.elaastic.activity.response.ConfidenceDegree
import org.elaastic.activity.response.ResponseService
import org.elaastic.material.instructional.question.QuestionType
import org.elaastic.sequence.ExecutionContext
import org.elaastic.sequence.SequenceService
import org.elaastic.sequence.phase.evaluation.EvaluationPhaseConfig
import org.elaastic.test.FunctionalTestingService
import org.elaastic.test.IntegrationTestingService
import org.elaastic.test.interpreter.command.Phase
import org.jsoup.Jsoup
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.math.BigDecimal
import javax.transaction.Transactional

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Transactional
class ReportManagerIntegrationTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val integrationTestingService: IntegrationTestingService,
    @Autowired private val functionalTestingService: FunctionalTestingService,
    @Autowired private val peerGradingRepository: PeerGradingRepository,
    @Autowired private val responseService: ResponseService,
    @Autowired private val sequenceService: SequenceService,
) {

    @Test
    fun `teacher can remove and restore reported Likert feedback in a mixed moderation queue`() {
        val teacher = integrationTestingService.getTestTeacher()
        val (learner, draxoLearner, grader) = integrationTestingService.getNLearners(3)
        val subject = functionalTestingService.createSubject(teacher)
        functionalTestingService.addQuestion(subject, QuestionType.OpenEnded)
        val sequence = functionalTestingService.createAssignment(subject).sequences.first()
        sequence.evaluationPhaseConfig = EvaluationPhaseConfig.LIKERT_WITH_JUSTIFICATION
        val sequenceId = sequence.id!!
        functionalTestingService.startSequence(sequence, ExecutionContext.FaceToFace)
        val response = functionalTestingService.submitResponse(
            Phase.PHASE_1, learner, sequence, true, ConfidenceDegree.CONFIDENT, "First response",
        )
        val draxoResponse = functionalTestingService.submitResponse(
            Phase.PHASE_1, draxoLearner, sequence, true, ConfidenceDegree.CONFIDENT, "Second response",
        )
        sequence.resultsArePublished = true

        val justification = "Justification LIKERT <strong>en texte</strong>"
        val likert = peerGradingRepository.save(
            LikertPeerGrading(grader, response, BigDecimal(4), justification = justification)
        )
        val draxo = peerGradingRepository.save(
            DraxoPeerGrading(
                grader,
                draxoResponse,
                DraxoEvaluation().addEvaluation(Criteria.D, OptionId.NO, "Commentaire DRAXO"),
                lastSequencePeerGrading = false,
            )
        )
        responseService.updateMeanGradeAndEvaluationCount(response)

        mockMvc.perform(post("/peer-grading/report").with(user(learner)).with(csrf())
            .param("evaluationId", likert.id.toString()).param("reason", ReportReason.INCOHERENCE.name))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.success").value(true))
        mockMvc.perform(post("/peer-grading/report").with(user(draxoLearner)).with(csrf())
            .param("evaluationId", draxo.id.toString()).param("reason", ReportReason.INCOHERENCE.name))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.success").value(true))

        val detailUrl = "/report-manager/detail/PEER_GRADING/${likert.id}"
        mockMvc.perform(get(detailUrl).with(user(learner)))
            .andExpect(status().isForbidden)
        mockMvc.perform(get(detailUrl).with(user(teacher)))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.contentReported").value(justification))
            .andExpect(jsonPath("$.numberOfReport").value(2))

        fun assertModerationBanner() {
            val result = mockMvc.perform(get(
                "/player/assignment/{assignmentId}/play/sequence/{sequenceId}",
                sequence.assignment!!.id, sequenceId,
            ).with(user(teacher)))
                .andExpect(status().isOk)
                .andReturn()
            val page = Jsoup.parse(result.response.contentAsString)
            val bannerLink = page.select(".ui.bottom.attached.message a[href='/report-manager/$sequenceId']")
            assertEquals(1, bannerLink.size)
            assertTrue(bannerLink.single().parent()!!.hasClass("red"))
        }

        fun assertQueue(active: List<String>, removed: List<String>) {
            val result = mockMvc.perform(get("/report-manager/{id}", sequenceId).with(user(teacher)))
                .andExpect(status().isOk)
                .andReturn()
            val page = Jsoup.parse(result.response.contentAsString)
            assertEquals(1, page.head().select("script[src='/js/elaastic/peer-feedback.js']").size)
            assertEquals(active, page.select("#reported-item-container .reported-content").eachText())
            assertEquals(removed, page.select("#reported-item-removed-container .reported-content").eachText())
            assertEquals(active.size, sequenceService.getReportedEvaluation(sequence, teacher = true, isRemoved = false))
            assertEquals(removed.size, sequenceService.getReportedEvaluation(sequence, teacher = true, isRemoved = true))
        }

        assertQueue(listOf(justification, "Commentaire DRAXO"), emptyList())
        assertModerationBanner()
        assertEquals(BigDecimal("4.00"), response.meanGrade)

        mockMvc.perform(get("/report-manager/remove-reported-evaluation/PEER_GRADING/${likert.id}").with(user(teacher)))
            .andExpect(status().isOk)
        assertTrue(likert.removedByTeacher)
        assertNull(response.meanGrade)
        assertQueue(listOf("Commentaire DRAXO"), listOf(justification))
        mockMvc.perform(get(detailUrl).with(user(teacher)))
            .andExpect(jsonPath("$.numberOfReport").value(1))

        mockMvc.perform(get("/report-manager/restore-reported-evaluation/PEER_GRADING/${likert.id}").with(user(teacher)))
            .andExpect(status().isOk)
        assertFalse(likert.removedByTeacher)
        assertEquals(BigDecimal("4.00"), response.meanGrade)
        assertQueue(listOf(justification, "Commentaire DRAXO"), emptyList())

        functionalTestingService.stopSequence(sequence)
        assertModerationBanner()
    }
}
