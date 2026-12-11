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

import org.elaastic.user.PrincipalUserResolver

import org.elaastic.activity.evaluation.peergrading.PeerGradingRepository
import org.elaastic.activity.evaluation.peergrading.PeerGradingService
import org.elaastic.ai.evaluation.chatgpt.ChatGptEvaluationRepository
import org.elaastic.ai.evaluation.chatgpt.ChatGptEvaluationService
import org.elaastic.assignment.AssignmentService
import org.elaastic.common.util.requireAccessThrowDenied
import org.elaastic.player.assignmentview.AssignmentOverviewModelFactory
import org.elaastic.sequence.Sequence
import org.elaastic.sequence.SequenceService
import org.springframework.context.MessageSource
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.ui.set
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseBody
import javax.persistence.EntityNotFoundException

@Controller
@RequestMapping("/report-manager")
class ReportManagerController(
    val sequenceService: SequenceService,
    val chatGptEvaluationService: ChatGptEvaluationService,
    val peerGradingService: PeerGradingService,
    val chatGptEvaluationRepository: ChatGptEvaluationRepository,
    val peerGradingRepository: PeerGradingRepository,
    val messageSource: MessageSource,
    val assignmentService: AssignmentService,
) {

    @GetMapping("/{idSequence}")
    fun getAllReport(
        authentication: Authentication,
        model: Model,
        @PathVariable idSequence: Long
    ): String {
        val user = (authentication.principal as PrincipalUserResolver).elaasticUser

        val sequence = sequenceService.get(user, idSequence, true)

        val peerReportedNotRemoved = findReportedPeerEvaluations(sequence, removed = false)
        val chatGPTReportedNotRemoved = chatGptEvaluationService.findAllReportedNotRemoved(sequence)
        val allReportedCandidateModelNotRemoved =
            peerReportedNotRemoved + chatGPTReportedNotRemoved.map(ReportedCandidateModelFactory::build)

        val peerReportedRemoved = findReportedPeerEvaluations(sequence, removed = true)
        val chatGPTReportedRemoved = chatGptEvaluationService.findAllReportedRemoved(sequence)
        val allReportedCandidateModelRemoved =
            peerReportedRemoved + chatGPTReportedRemoved.map(ReportedCandidateModelFactory::build)

        val registeredUsers: Int = assignmentService.countAllRegisteredUsers(sequence.assignment!!)

        val assignmentOverviewModel = AssignmentOverviewModelFactory.buildOnSequence(
            true,
            sequence.assignment!!,
            nbRegisteredUser = registeredUsers,
            userActiveInteraction = sequence.activeInteraction,
            selectedSequence = sequence,
        )


        model["user"] = user
        model["allReportedCandidateModel"] = allReportedCandidateModelNotRemoved
        model["allReportedCandidateModelRemoved"] = allReportedCandidateModelRemoved
        model["assignmentOverviewModel"] = assignmentOverviewModel

        return "moderation/report-manager"
    }

    private fun findReportedPeerEvaluations(sequence: Sequence, removed: Boolean): List<ReportedCandidateModel> {
        if (!sequence.responseSubmissionInteractionIsInitialized()) return emptyList()
        return peerGradingService.findReportedEvaluations(sequence.getResponseSubmissionInteraction(), removed)
            .mapNotNull(ReportedCandidateModelFactory::build)
    }

    @GetMapping("/detail/{type}/{idReportedCandidate}")
    @ResponseBody
    fun getReportedCandidateDetail(
        authentication: Authentication,
        @PathVariable type: ReportedCandidateType,
        @PathVariable idReportedCandidate: Long
    ): ReportCandidateDetail {
        val reportedCandidateDetail: ReportCandidateDetail = when (type) {
            ReportedCandidateType.PEER_GRADING -> {
                val peerGrading = peerGradingRepository.findById(idReportedCandidate).orElseThrow {
                    EntityNotFoundException("Peer evaluation $idReportedCandidate was not found")
                }
                val interaction = peerGrading.response.interaction
                val user = (authentication.principal as PrincipalUserResolver).elaasticUser
                requireAccessThrowDenied(interaction.sequence.owner == user) {
                    "Only the sequence owner can view a peer evaluation report"
                }
                val feedback = peerGrading.feedbackText
                if (feedback == null || peerGrading.reportReasons.isNullOrBlank()) {
                    throw EntityNotFoundException("Peer evaluation $idReportedCandidate has no reportable feedback")
                }
                val nbReport = peerGradingService.findReportedEvaluations(interaction, grader = peerGrading.grader).size

                ReportCandidateDetail(
                    id = peerGrading.id!!,
                    contentReported = feedback,
                    reportReasons = peerGrading.reportReasons,
                    reportComment = peerGrading.reportComment,
                    type = ReportedCandidateType.PEER_GRADING,
                    reporter = peerGrading.response.learner.getDisplayName(),
                    reporterId = peerGrading.response.learner.id!!,
                    graderThatHaveBeenReported = peerGrading.grader.getDisplayName(),
                    messageSource = messageSource,
                    numberOfReport = nbReport,
                )
            }

            ReportedCandidateType.CHAT_GPT_EVALUATION -> {
                val chatGptEvaluation = chatGptEvaluationRepository.findById(idReportedCandidate).orElseThrow()
                val nbReport = chatGptEvaluationService.countAllReportedNotRemoved(
                    chatGptEvaluation.response.interaction,
                )

                ReportCandidateDetail(
                    id = chatGptEvaluation.id!!,
                    contentReported = chatGptEvaluation.annotation!!,
                    reportReasons = chatGptEvaluation.reportReasons,
                    reportComment = chatGptEvaluation.reportComment,
                    type = ReportedCandidateType.CHAT_GPT_EVALUATION,
                    reporter = chatGptEvaluation.response.learner.getDisplayName(),
                    reporterId = chatGptEvaluation.response.learner.id!!,
                    graderThatHaveBeenReported = chatGptEvaluationService.getAINameProvider(),
                    messageSource = messageSource,
                    numberOfReport = nbReport,
                )
            }
        }
        return reportedCandidateDetail
    }

    class ReportCandidateDetail(
        id: Long,
        contentReported: String,
        reportReasons: String?,
        reportComment: String?,
        type: ReportedCandidateType,
        val reporter: String,
        val reporterId: Long,
        val graderThatHaveBeenReported: String,
        val numberOfReport: Int = 0,
        private val messageSource: MessageSource,
    ) : ReportedCandidateModel(
        id,
        contentReported,
        reportReasons,
        reportComment,
        type
    ) {
        val reportReasonsI18N: List<String> = reasons.map { it.toHumanReadableString(messageSource) }
    }

    @GetMapping("/remove-report/{type}/{id}")
    @ResponseBody
    fun removeReport(
        authentication: Authentication,
        @PathVariable type: ReportedCandidateType,
        @PathVariable id: Long
    ): ResponseEntity<String> {
        val user = (authentication.principal as PrincipalUserResolver).elaasticUser

        when (type) {
            ReportedCandidateType.PEER_GRADING -> {
                peerGradingService.removeReport(user, id)
            }

            ReportedCandidateType.CHAT_GPT_EVALUATION -> {
                chatGptEvaluationService.removeReport(user, id)
            }
        }
        return ResponseEntity.ok("Report removed")
    }

    @GetMapping("/remove-reported-evaluation/{type}/{id}")
    @ResponseBody
    fun removeReportedEvaluation(
        authentication: Authentication,
        @PathVariable type: ReportedCandidateType,
        @PathVariable id: Long
    ): ResponseEntity<String> {
        val user = (authentication.principal as PrincipalUserResolver).elaasticUser

        when (type) {
            ReportedCandidateType.PEER_GRADING -> {
                val peerGrading = peerGradingRepository.findById(id).orElseThrow()
                peerGradingService.markAsRemoved(user, peerGrading)
            }

            ReportedCandidateType.CHAT_GPT_EVALUATION -> {
                val chatGptEvaluation = chatGptEvaluationRepository.findById(id).orElseThrow()
                chatGptEvaluationService.markAsRemoved(user, chatGptEvaluation)
            }
        }
        return ResponseEntity.ok("Evaluation completely hidden")
    }

    @GetMapping("/restore-reported-evaluation/{type}/{id}")
    @ResponseBody
    fun unremoveReportedEvaluation(
        authentication: Authentication,
        @PathVariable type: ReportedCandidateType,
        @PathVariable id: Long
    ): ResponseEntity<String> {
        val user = (authentication.principal as PrincipalUserResolver).elaasticUser

        when (type) {
            ReportedCandidateType.PEER_GRADING -> {
                val peerGrading = peerGradingRepository.findById(id).orElseThrow()
                peerGradingService.markAsRestored(user, peerGrading)
            }
            ReportedCandidateType.CHAT_GPT_EVALUATION -> {
                val chatGptEvaluation = chatGptEvaluationRepository.findById(id).orElseThrow()
                chatGptEvaluationService.markAsRestored(user, chatGptEvaluation)
            }
        }
        return ResponseEntity.ok("Evaluation restored")
    }
}