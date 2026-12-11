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

package org.elaastic.player

import com.nhaarman.mockitokotlin2.atLeastOnce
import com.nhaarman.mockitokotlin2.doAnswer
import com.nhaarman.mockitokotlin2.eq
import com.nhaarman.mockitokotlin2.verify
import com.nhaarman.mockitokotlin2.whenever
import io.mockk.every
import io.mockk.mockkClass
import io.mockk.mockkObject
import io.mockk.unmockkAll
import org.elaastic.activity.evaluation.peergrading.LikertPeerGrading
import org.elaastic.activity.evaluation.peergrading.PeerGradingService
import org.elaastic.activity.evaluation.peergrading.PeerGradingController
import org.elaastic.activity.evaluation.peergrading.PeerGradingRepository
import org.elaastic.activity.evaluation.peergrading.draxo.DraxoEvaluation
import org.elaastic.activity.evaluation.peergrading.draxo.DraxoPeerGrading
import org.elaastic.activity.evaluation.peergrading.draxo.criteria.Criteria
import org.elaastic.activity.evaluation.peergrading.draxo.option.OptionId
import org.elaastic.activity.response.Response
import org.elaastic.activity.response.ResponseService
import org.elaastic.ai.evaluation.chatgpt.ChatGptEvaluationService
import org.elaastic.ai.evaluation.chatgpt.api.ChatGptCompletionService
import org.elaastic.analytics.lrs.EventLogService
import org.elaastic.assignment.Assignment
import org.elaastic.assignment.AssignmentService
import org.elaastic.assignment.LearnerAssignmentService
import org.elaastic.common.web.MessageBuilder
import org.elaastic.material.instructional.question.QuestionType
import org.elaastic.material.instructional.statement.Statement
import org.elaastic.material.instructional.subject.Subject
import org.elaastic.moderation.UtilityGrade
import org.elaastic.player.explanations.ExplanationData
import org.elaastic.player.results.TeacherResultDashboardService
import org.elaastic.player.results.learner.LearnerOpenResults
import org.elaastic.security.TestSecurityConfig
import org.elaastic.test.FunctionalTestingService
import org.elaastic.test.IntegrationTestingService
import org.elaastic.sequence.LearnerSequence
import org.elaastic.sequence.LearnerSequenceService
import org.elaastic.sequence.Sequence
import org.elaastic.sequence.SequenceService
import org.elaastic.sequence.State
import org.elaastic.sequence.interaction.Interaction
import org.elaastic.sequence.interaction.InteractionService
import org.elaastic.sequence.interaction.InteractionType
import org.elaastic.sequence.phase.LearnerPhaseService
import org.elaastic.sequence.phase.evaluation.EvaluationPhaseConfig
import org.elaastic.user.AnonymousUserService
import org.elaastic.user.User
import org.elaastic.user.UserService
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.not
import org.jsoup.Jsoup
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.SliceImpl
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.context.annotation.Bean
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.test.context.support.WithUserDetails
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.context.junit.jupiter.SpringExtension
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders
import org.springframework.test.web.servlet.result.MockMvcResultMatchers
import org.thymeleaf.spring5.view.ThymeleafViewResolver
import org.togglz.core.manager.FeatureManager
import java.math.BigDecimal
import java.util.Locale
import java.util.Optional

@ExtendWith(SpringExtension::class)
@WebMvcTest(PlayerController::class, PeerGradingController::class)
@ContextConfiguration(classes = [TestSecurityConfig::class, PlayerControllerTest.TemplateProperties::class])
@WithUserDetails("teacher")
internal class PlayerControllerTest(
    @Autowired val mockMvc: MockMvc,
    @Autowired val integrationTestingService: IntegrationTestingService,
    @Autowired val userDetailsService: UserDetailsService,
    @Autowired val viewResolver: ThymeleafViewResolver,
) {
    @TestConfiguration
    class TemplateProperties {
        @Bean
        fun playerWebSocketProperties() = PlayerWebSocketProperties()

        @Bean
        fun draxoHelpProperties() = DraxoHelpProperties()
    }

    @MockBean
    lateinit var assignmentService: AssignmentService

    @MockBean
    lateinit var learnerAssignmentService: LearnerAssignmentService

    @MockBean
    lateinit var sequenceService: SequenceService

    @MockBean
    lateinit var learnerSequenceService: LearnerSequenceService

    @MockBean
    lateinit var interactionService: InteractionService

    @MockBean
    lateinit var responseService: ResponseService

    @MockBean
    lateinit var messageBuilder: MessageBuilder

    @MockBean
    lateinit var anonymousUserService: AnonymousUserService

    @MockBean
    lateinit var learnerPhaseService: LearnerPhaseService

    @MockBean
    lateinit var userService: UserService

    @MockBean
    lateinit var featureManager: FeatureManager

    @MockBean
    lateinit var teacherResultDashboardService: TeacherResultDashboardService

    @MockBean
    lateinit var chatGptEvaluationService: ChatGptEvaluationService

    @MockBean
    lateinit var chatGptCompletionService: ChatGptCompletionService

    @MockBean
    lateinit var eventLogService: EventLogService

    @MockBean
    lateinit var peerGradingService: PeerGradingService

    @MockBean
    lateinit var peerGradingRepository: PeerGradingRepository

    @MockBean
    lateinit var beanIntegrationTestingService: IntegrationTestingService

    @MockBean
    lateinit var functionalTestingService: FunctionalTestingService

    @Test
    fun `consultPlayer is called whenever a student accesses to the player`() {

        val teacher = User("firstName", "lastName", "teacher", "any")
        val user = userDetailsService.loadUserByUsername("teacher") as User

        val fakeAssignmentId = 383L
        val assignment = Assignment(
            title = "Test",
            owner = teacher,
            subject = Subject("Subject", teacher),
            scholarYear = "Any",
            audience = "Any",
            acceptAnonymousUsers = true
        )
        val sequence = Sequence(
            owner = teacher,
            assignment = assignment,
            statement = Statement(teacher, "Title", "content", questionType = QuestionType.OpenEnded),
            state = State.afterStop,
        )
        sequence.id = 1L
        assignment.sequences.add(sequence)
        val interaction = Interaction(
            interactionType = InteractionType.Read,
            sequence = sequence,
            owner = user,
            rank = 1,
            state = State.afterStop
        )

        val learnerSequence = LearnerSequence(user, sequence, interaction)
        sequence.activeInteraction = interaction

        whenever(assignmentService.get(fakeAssignmentId, true)).thenReturn(assignment)
        whenever(sequenceService.get(sequence.id!!, fetchInteractions = true)).thenReturn(sequence)
        whenever(learnerSequenceService.getLearnerSequence(user, sequence)).thenReturn(learnerSequence)

        mockkObject(PlayerModelFactory)                                             // Dernier any() ajouté
        every { PlayerModelFactory.buildForLearner(any(), any(), any(), any(), any(), any(), any()) } returns
                mockkClass(LearnerPlayerModel::class, relaxed = true)

        mockMvc.perform(
            MockMvcRequestBuilders.get("/player/assignment/{fakeAssignmentId}/play", fakeAssignmentId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
        )
            .andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect { result ->
                val head = Jsoup.parse(result.response.contentAsString).head()
                assertThat(head.select("link[href='/css/evaluation.css?v=13']").size, equalTo(1))
                assertThat(head.select("link[href='/css/draxo/draxo-grid.css?v=5']").size, equalTo(1))
                assertThat(head.select("script[src='/js/elaastic/evaluations-viewer.js?v=4']").size, equalTo(1))
                assertThat(head.select("script[src='/js/elaastic/peer-feedback.js']").size, equalTo(1))
            }

        verify(eventLogService, atLeastOnce()).consultPlayer(eq(sequence), eq(user), eq(learnerSequence), eq(null))

    }

    @Test
    fun `renders mixed peer evaluations in order including a Likert without justification`() {
        val learner = userDetailsService.loadUserByUsername("teacher") as User
        val response = assessedResponse(learner)
        val assignment = response.interaction.sequence.assignment!!
        whenever(responseService.findById(42L)).thenReturn(response)
        whenever(learnerAssignmentService.isRegistered(learner, assignment)).thenReturn(true)
        whenever(responseService.canReactOnFeedbackOfResponse(learner, response)).thenReturn(true)
        val draxoEvaluation = DraxoEvaluation().addEvaluation(Criteria.D, OptionId.NO, "Draxo comment")
        val draxoPeerGrading =
            DraxoPeerGrading(assignment.owner, response, draxoEvaluation, lastSequencePeerGrading = false)
                .apply { id = 2L }
        whenever(peerGradingService.findReceivedEvaluations(response, false, true, 0)).thenReturn(
            SliceImpl(
                listOf(
                    LikertPeerGrading(assignment.owner, response, BigDecimal("4.00"), "Justification"),
                    draxoPeerGrading,
                    LikertPeerGrading(assignment.owner, response, BigDecimal(-1))
                )
            )
        )

        mockMvc.perform(MockMvcRequestBuilders.get("/player/response/42/received-evaluations").locale(Locale.FRENCH))
            .andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(MockMvcResultMatchers.header().string("Cache-Control", "no-store"))
            .andExpect(MockMvcResultMatchers.content().string(not(containsString(assignment.owner.getDisplayName()))))
            .andExpect(MockMvcResultMatchers.content().string(containsString("D&#39;accord")))
            .andExpect(MockMvcResultMatchers.content().string(containsString("Justification")))
            .andExpect(MockMvcResultMatchers.content().string(containsString("Je ne me prononce pas")))
            .andExpect { result ->
                val fragment = Jsoup.parse(result.response.contentAsString)
                assertThat(fragment.select("link, script, style").size, equalTo(0))

                val reviews = fragment.select(".review")
                assertThat(reviews.size, equalTo(3))
                assertThat(reviews.select(".reviewerName").eachText(), equalTo(listOf("1", "2", "3")))
                assertThat(reviews[0].text(), containsString("Justification"))
                assertThat(
                    reviews[0].select("form[data-peer-utility-form]").attr("action"),
                    equalTo("/peer-grading/submit-utility-grade")
                )
                assertThat(
                    reviews[0].select("form[data-peer-report-form]").attr("action"),
                    equalTo("/peer-grading/report")
                )
                assertThat(reviews[2].select("form").size, equalTo(0))
                assertThat(reviews[1].select(".score").size, equalTo(1))
                assertThat(
                    reviews[1].select("form[data-peer-utility-form]").attr("action"),
                    equalTo("/peer-grading/submit-utility-grade")
                )
                val utilityColumn = reviews[1].select("form[data-peer-utility-form]").single().parent()!!
                assertThat(utilityColumn.className(), containsString("twelve wide"))
                val utilityOptions = reviews[1].select(".peer-utility-scale .item[aria-label]")
                assertThat(utilityOptions.size, equalTo(4))
                assertThat(utilityOptions.select(".peer-utility-icon > .icon").size, equalTo(4))
                assertThat(reviews[1].select("form[data-peer-utility-form] button[type=submit]").size, equalTo(1))
                assertThat(
                    reviews[1].select("form[data-peer-utility-form] button[type=button]").attr("onclick"),
                    equalTo("elaastic.peerFeedback.cancelUtilityGrade(this)")
                )
                assertThat(reviews[1].select("[data-peer-utility-selection]").text(), equalTo(""))
                assertThat(
                    reviews[1].select("form[data-peer-report-form]").attr("action"),
                    equalTo("/peer-grading/report")
                )
                assertThat(
                    reviews[1].select("form[data-peer-utility-form]").attr("onsubmit"),
                    equalTo("elaastic.peerFeedback.submitUtilityGrade(event, this)")
                )
                assertThat(
                    reviews[1].select("form[data-peer-report-form]").attr("onsubmit"),
                    equalTo("elaastic.peerFeedback.submitReport(event, this)")
                )
                assertThat(reviews[1].select(".capital-letter").eachText(), equalTo(listOf("D", "R", "A", "X", "O")))
                assertThat(reviews[1].select(".criterion-label").size, equalTo(5))
                assertThat(reviews[2].text(), containsString("Je ne me prononce pas"))
                assertThat(reviews[2].childrenSize(), equalTo(1))
            }

        draxoPeerGrading.utilityGrade = UtilityGrade.STRONGLY_AGREE
        mockMvc.perform(MockMvcRequestBuilders.get("/player/response/42/received-evaluations").locale(Locale.FRENCH))
            .andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect { result ->
                val form = Jsoup.parse(result.response.contentAsString)
                    .select("form[data-peer-utility-form]:has(input[name=evaluationId][value=2])").single()
                assertThat(form.attr("data-saved-utility-grade"), equalTo("STRONGLY_AGREE"))
                assertThat(form.select("[data-peer-utility-selection]").text(), equalTo("Tout à fait d'accord"))
                assertThat(form.select("[data-peer-utility-submit][hidden]").size, equalTo(1))
            }
    }

    @Test
    fun `cannot load peer evaluations of another learner`() {
        val otherLearner = User("Other", "Learner", "other", "any")
        whenever(responseService.findById(42L)).thenReturn(assessedResponse(otherLearner))

        mockMvc.perform(MockMvcRequestBuilders.get("/player/response/42/received-evaluations"))
            .andExpect(MockMvcResultMatchers.status().isNotFound)
        mockMvc.perform(MockMvcRequestBuilders.head("/player/response/42/received-evaluations"))
            .andExpect(MockMvcResultMatchers.status().isNotFound)
    }

    @Test
    fun `received evaluations link to the next page and keep reviewer numbering`() {
        val learner = userDetailsService.loadUserByUsername("teacher") as User
        val response = assessedResponse(learner)
        val assignment = response.interaction.sequence.assignment!!
        whenever(responseService.findById(42L)).thenReturn(response)
        whenever(learnerAssignmentService.isRegistered(learner, assignment)).thenReturn(true)
        val pageSize = PeerGradingService.RECEIVED_EVALUATIONS_PAGE_SIZE
        val evaluations = List(pageSize + 1) {
            LikertPeerGrading(assignment.owner, response, BigDecimal(4))
        }
        whenever(peerGradingService.findReceivedEvaluations(response, false, true, 0)).thenReturn(
            SliceImpl(evaluations.take(pageSize), PageRequest.of(0, pageSize), true)
        )
        whenever(peerGradingService.findReceivedEvaluations(response, false, true, 1)).thenReturn(
            SliceImpl(evaluations.drop(pageSize), PageRequest.of(1, pageSize), false)
        )

        mockMvc.perform(MockMvcRequestBuilders.get("/player/response/42/received-evaluations"))
            .andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect { result ->
                val page = Jsoup.parse(result.response.contentAsString)
                assertThat(page.select(".review").size, equalTo(pageSize))
                assertThat(page.select("[data-evaluations-next]").single().attr("href"), containsString("page=1"))
            }

        mockMvc.perform(MockMvcRequestBuilders.get("/player/response/42/received-evaluations").param("page", "1"))
            .andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect { result ->
                val page = Jsoup.parse(result.response.contentAsString)
                assertThat(page.select(".reviewerName").eachText(), equalTo(listOf((pageSize + 1).toString())))
                assertThat(page.select("[data-evaluations-next]").size, equalTo(0))
            }
    }

    @Test
    fun `Likert evaluations are available without configured justifications`() {
        val learner = userDetailsService.loadUserByUsername("teacher") as User
        val response = assessedResponse(learner)
        val sequence = response.interaction.sequence
        sequence.evaluationPhaseConfig = EvaluationPhaseConfig.LIKERT_WITHOUT_JUSTIFICATION
        whenever(responseService.findById(42L)).thenReturn(response)
        whenever(learnerAssignmentService.isRegistered(learner, sequence.assignment!!)).thenReturn(true)

        whenever(peerGradingService.findReceivedEvaluations(response, false, true, 0)).thenReturn(
            SliceImpl(listOf(LikertPeerGrading(sequence.assignment!!.owner, response, BigDecimal("4.00"))))
        )

        mockMvc.perform(MockMvcRequestBuilders.get("/player/response/42/received-evaluations"))
            .andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(MockMvcResultMatchers.content().string(containsString("reviewerName")))
    }

    @Test
    fun `registered participants can read another learner's visible DRAXO but not their Likert`() {
        val viewer = userDetailsService.loadUserByUsername("teacher") as User
        val response = assessedResponse(User("Other", "Learner", "other", "any"))
        val assignment = response.interaction.sequence.assignment!!
        whenever(responseService.findById(42L)).thenReturn(response)
        whenever(learnerAssignmentService.isRegistered(viewer, assignment)).thenReturn(true)
        whenever(peerGradingService.findReceivedEvaluations(response, false, false, 0)).thenReturn(
            SliceImpl(
                listOf(
                DraxoPeerGrading(assignment.owner, response, DraxoEvaluation(), lastSequencePeerGrading = false)
                    .apply { id = 2L }
            ))
        )

        mockMvc.perform(MockMvcRequestBuilders.get("/player/response/42/received-evaluations"))
            .andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect { result ->
                val reviews = Jsoup.parse(result.response.contentAsString).select(".review")
                assertThat(reviews.size, equalTo(1))
                assertThat(reviews.select(".score").size, equalTo(1))
                assertThat(reviews.select(".hide-peer-grading").size, equalTo(0))
            }
        mockMvc.perform(MockMvcRequestBuilders.head("/player/response/42/received-evaluations"))
            .andExpect(MockMvcResultMatchers.status().isOk)
    }

    @Test
    fun `assignment owner sees reviewer names for both evaluation types`() {
        val teacher = userDetailsService.loadUserByUsername("teacher") as User
        val response = assessedResponse(User("Other", "Learner", "other", "any"))
        val likertGrader = User("Likert", "Reviewer", "likert-reviewer", "any")
        val draxoGrader = User("Draxo", "Reviewer", "draxo-reviewer", "any")
        response.interaction.sequence.assignment!!.owner = teacher
        whenever(responseService.findById(42L)).thenReturn(response)
        whenever(peerGradingService.findReceivedEvaluations(response, true, true, 0)).thenReturn(
            SliceImpl(
                listOf(
                    LikertPeerGrading(likertGrader, response, BigDecimal(4)),
                    DraxoPeerGrading(draxoGrader, response, DraxoEvaluation(), lastSequencePeerGrading = false)
                        .apply { id = 2L },
                )
            )
        )

        mockMvc.perform(MockMvcRequestBuilders.get("/player/response/42/received-evaluations"))
            .andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect { result ->
                val reviewers = Jsoup.parse(result.response.contentAsString).select(".reviewer .reviewerName")
                assertThat(
                    reviewers.eachText(),
                    equalTo(listOf(likertGrader.getDisplayName(), draxoGrader.getDisplayName()))
                )
            }

        mockMvc.perform(
            MockMvcRequestBuilders.get("/player/response/42/received-evaluations")
                .param("hideName", "true")
        )
            .andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect { result ->
                val reviewers = Jsoup.parse(result.response.contentAsString).select(".reviewer .reviewerName")
                assertThat(reviewers.eachText(), equalTo(listOf("1", "2")))
            }
    }

    @Test
    fun `teacher can reopen hidden DRAXO from the generic list`() {
        val teacher = userDetailsService.loadUserByUsername("teacher") as User
        val response = assessedResponse(User("Other", "Learner", "other", "any"))
        response.id = 41L
        response.interaction.sequence.assignment!!.owner = teacher
        whenever(responseService.findById(41L)).thenReturn(response)
        whenever(peerGradingService.findReceivedEvaluations(response, true, true, 0)).thenReturn(
            SliceImpl(
                listOf(
                DraxoPeerGrading(teacher, response, DraxoEvaluation(), lastSequencePeerGrading = false)
                    .apply {
                        id = 2L
                        hiddenByTeacher = true
                    }
            ))
        )

        mockMvc.perform(
            MockMvcRequestBuilders.get("/player/response/41/received-evaluations")
                .param("hideName", "true")
        )
            .andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect { result ->
                val review = Jsoup.parse(result.response.contentAsString).select(".review.hidden").single()
                assertThat(review.select(".reviewerName").text(), equalTo("1"))
                assertThat(
                    review.select("form.hide-peer-grading").attr("action"),
                    equalTo("/peer-grading/unhide/2")
                )
                assertThat(
                    review.select("form.hide-peer-grading").attr("onsubmit"),
                    equalTo("elaastic.peerFeedback.setVisibility(event, this)")
                )
                assertThat(review.select("[data-peer-hidden-content][hidden]").size, equalTo(1))
            }

        val results = Jsoup.parse(
            renderPersonalResults(
                seenByOwner = false,
                seenByTeacher = true,
            )
        )
        assertThat(results.select("#received_evaluations_41[hidden]").size, equalTo(1))
        mockMvc.perform(MockMvcRequestBuilders.head("/player/response/41/received-evaluations"))
            .andExpect(MockMvcResultMatchers.status().isOk)
        assertThat(results.select("#received_evaluations_42[hidden]").size, equalTo(1))
    }

    @Test
    fun `teacher can unhide the only Likert evaluation through the shared route`() {
        val teacher = userDetailsService.loadUserByUsername("teacher") as User
        val response = assessedResponse(User("Other", "Learner", "other", "any"))
        response.interaction.sequence.assignment!!.owner = teacher
        val evaluation = LikertPeerGrading(teacher, response, BigDecimal(4), "Feedback to moderate").apply {
            id = 2L
            hiddenByTeacher = true
        }
        whenever(responseService.findById(42L)).thenReturn(response)
        whenever(peerGradingService.findReceivedEvaluations(response, true, true, 0)).thenReturn(
            SliceImpl(
                listOf(evaluation)
            )
        )
        whenever(peerGradingRepository.findById(2L)).thenReturn(Optional.of(evaluation))
        doAnswer {
            evaluation.hiddenByTeacher = false
            null
        }.whenever(peerGradingService).markAsShow(teacher, evaluation)

        mockMvc.perform(MockMvcRequestBuilders.head("/player/response/42/received-evaluations"))
            .andExpect(MockMvcResultMatchers.status().isOk)
        mockMvc.perform(MockMvcRequestBuilders.get("/player/response/42/received-evaluations"))
            .andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect { result ->
                val card = Jsoup.parse(result.response.contentAsString).select(".review.hidden").single()
                assertThat(card.select("form.hide-peer-grading").attr("action"), equalTo("/peer-grading/unhide/2"))
                assertThat(card.select("[data-peer-hidden-content][hidden]").text(), equalTo("Feedback to moderate"))
            }

        mockMvc.perform(
            MockMvcRequestBuilders.post("/peer-grading/unhide/2")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
        )
            .andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(MockMvcResultMatchers.jsonPath("$.success").value(true))
        verify(peerGradingService).markAsShow(teacher, evaluation)

        mockMvc.perform(MockMvcRequestBuilders.get("/player/response/42/received-evaluations"))
            .andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect { result ->
                val card = Jsoup.parse(result.response.contentAsString).select(".review").single()
                assertThat(card.hasClass("hidden"), equalTo(false))
                assertThat(card.select("form.hide-peer-grading").attr("action"), equalTo("/peer-grading/hide/2"))
            }
    }

    @Test
    fun `shared reaction routes accept written Likert and DRAXO feedback`() {
        val learner = userDetailsService.loadUserByUsername("teacher") as User
        val response = assessedResponse(learner)
        val grader = response.interaction.sequence.assignment!!.owner
        val likert = LikertPeerGrading(grader, response, BigDecimal(4), "Likert feedback").apply { id = 2L }
        val draxo = DraxoPeerGrading(
            grader,
            response,
            DraxoEvaluation().addEvaluation(Criteria.D, OptionId.NO, "DRAXO feedback"),
            lastSequencePeerGrading = false,
        ).apply { id = 3L }

        for (evaluation in listOf(likert, draxo)) {
            whenever(peerGradingRepository.findById(evaluation.id!!)).thenReturn(Optional.of(evaluation))
            mockMvc.perform(
                MockMvcRequestBuilders.post("/peer-grading/submit-utility-grade")
                    .param("evaluationId", evaluation.id.toString())
                    .param("utilityGrade", "AGREE")
                    .with(SecurityMockMvcRequestPostProcessors.csrf())
            )
                .andExpect(MockMvcResultMatchers.jsonPath("$.success").value(true))
            mockMvc.perform(
                MockMvcRequestBuilders.post("/peer-grading/report")
                    .param("evaluationId", evaluation.id.toString())
                    .param("reason", "INCOHERENCE")
                    .with(SecurityMockMvcRequestPostProcessors.csrf())
            )
                .andExpect(MockMvcResultMatchers.jsonPath("$.success").value(true))

            verify(peerGradingService).updateUtilityGrade(learner, evaluation, UtilityGrade.AGREE)
            verify(peerGradingService).updateReport(learner, evaluation, listOf("INCOHERENCE"), null)
        }
    }

    @Test
    fun `Likert evaluations are rendered inside their own response`() {
        val results = Jsoup.parse(renderPersonalResults())

        assertThat(results.select("[data-response-id=41] [data-evaluations-url]").size, equalTo(0))
        val viewer = results.select("[data-response-id=42] #received_evaluations_42")
        assertThat(viewer.attr("data-evaluations-url"), equalTo("/player/response/42/received-evaluations"))
        assertThat(results.select(".ui.modal").size, equalTo(0))
    }

    @Test
    fun `evaluations are available for a response without an explanation`() {
        val results = Jsoup.parse(renderPersonalResults(secondExplanation = null))
        assertThat(results.select("[data-response-id=42]").size, equalTo(0))
        assertThat(results.select("#received_evaluations_42").size, equalTo(1))
    }

    @Test
    fun `the button stays hidden when another learner can only access filtered evaluations`() {
        val viewer = userDetailsService.loadUserByUsername("teacher") as User
        val response = assessedResponse(User("Other", "Learner", "other", "any"))
        val assignment = response.interaction.sequence.assignment!!
        whenever(responseService.findById(42L)).thenReturn(response)
        whenever(learnerAssignmentService.isRegistered(viewer, assignment)).thenReturn(true)
        whenever(peerGradingService.findReceivedEvaluations(response, false, false, 0)).thenReturn(
            SliceImpl(emptyList())
        )

        val results = Jsoup.parse(renderPersonalResults(seenByOwner = false))
        assertThat(results.select("#received_evaluations_42[hidden]").size, equalTo(1))
        mockMvc.perform(MockMvcRequestBuilders.head("/player/response/42/received-evaluations"))
            .andExpect(MockMvcResultMatchers.status().isNoContent)
    }

    private fun renderPersonalResults(
        seenByOwner: Boolean = true,
        secondExplanation: String? = "Second attempt",
        seenByTeacher: Boolean = false,
    ): String {
        val view = viewResolver.resolveViewName(
            "player/assignment/sequence/components/my-results/_my-results :: " +
                    "myResults(accordionId='test', studentResultsModel=\${studentResultsModel}, seenByTeacher=${seenByTeacher}, seenByOwner=\${seenByOwner})",
            Locale.ENGLISH
        )!!
        val request = MockHttpServletRequest()
        val response = MockHttpServletResponse()
        view.render(
            mapOf(
                "studentResultsModel" to LearnerOpenResults(
                    ExplanationData(41L, "First attempt", nbEvaluations = 1, nbEvaluationsHidden = 1),
                    ExplanationData(42L, secondExplanation, nbEvaluations = 1, meanGrade = BigDecimal(4))
                ),
                "seenByTeacher" to seenByTeacher,
                "seenByOwner" to seenByOwner
            ),
            request,
            response
        )

        return response.contentAsString
    }

    private fun assessedResponse(learner: User): Response {
        val owner = User("Sequence", "Owner", "owner", "any")
        val assignment = Assignment(
            title = "Test",
            owner = owner,
            subject = Subject("Subject", owner),
            scholarYear = "Any",
            audience = "Any"
        )
        val sequence = Sequence(
            owner = owner,
            assignment = assignment,
            statement = Statement(owner, "Title", "content", questionType = QuestionType.OpenEnded),
            evaluationPhaseConfig = EvaluationPhaseConfig.LIKERT_WITH_JUSTIFICATION,
            resultsArePublished = true
        )
        val interaction = Interaction(
            interactionType = InteractionType.ResponseSubmission,
            rank = 1,
            owner = owner,
            sequence = sequence
        )
        return Response(learner, interaction, attempt = 2, statement = sequence.statement).apply { id = 42L }
    }

    @AfterEach
    fun afterTests() {
        unmockkAll()
    }
}

