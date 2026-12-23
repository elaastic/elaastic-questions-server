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

package org.elaastic.sequence.phase.evaluation.all_at_once

import org.elaastic.user.PrincipalUserResolver

import org.elaastic.activity.evaluation.peergrading.LikertEvaluation
import org.elaastic.activity.evaluation.peergrading.PeerGradingService
import org.elaastic.activity.response.ConfidenceDegree
import org.elaastic.activity.response.Response
import org.elaastic.activity.response.ResponseService
import org.elaastic.activity.results.ItemIndex
import org.elaastic.ai.evaluation.chatgpt.api.ChatGptCompletionService
import org.elaastic.assignment.Assignment
import org.elaastic.sequence.SequenceService
import org.elaastic.sequence.phase.evaluation.AbstractEvaluationPhaseExecutionController
import org.elaastic.sequence.phase.evaluation.EvaluationPhaseConfig
import org.elaastic.user.User
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import java.util.*

@Controller
@RequestMapping("/player/sequence/{sequenceId}/phase/evaluation/all-at-once")
class AllAtOnceEvaluationPhaseExecutionController(
    override val sequenceService: SequenceService,
    val peerGradingService: PeerGradingService,
    override val responseService: ResponseService,
    override val chatGptCompletionService: ChatGptCompletionService
) : AbstractEvaluationPhaseExecutionController(
    sequenceService,
    responseService,
    chatGptCompletionService
) {

    @PostMapping("/submit-evaluation")
    fun submitEvaluation(
        authentication: Authentication,
        @PathVariable sequenceId: Long,
        @ModelAttribute evaluationPhaseSubmission: EvaluationPhaseSubmission,
        locale: Locale
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser
        var assignment: Assignment

        sequenceService.get(sequenceId, true).let { sequence ->
            assignment = sequence.assignment!!
            val evaluations = evaluationPhaseSubmission.parseEvaluations(
                withJustifications = sequence.evaluationPhaseConfig == EvaluationPhaseConfig.LIKERT_WITH_JUSTIFICATION
            )

            evaluations.forEach { peerGradingService.createOrUpdateLikert(user, it) }

            var lastResponse: Response? = null
            if (sequence.isSecondAttemptAllowed()
                && !responseService.hasResponseForUser(user, sequence, 2)
            ) {
                lastResponse = changeAnswer(
                    user,
                    sequence,
                    Answer(
                        evaluationPhaseSubmission.choiceList,
                        evaluationPhaseSubmission.confidenceDegree,
                        evaluationPhaseSubmission.explanation
                    )
                )
            }

            return finalizePhaseExecution(user, sequence, assignment.id!!, locale, lastResponse)
        }
    }

    /**
     * Data submitted by the learner at the evaluation phase of a sequence.
     */
    class EvaluationPhaseSubmission(
        /** The interaction id */
        val id: Long,

        /** The response choices at the 2nd attempt */
        val choiceList: List<ItemIndex>?,

        /** The confidence degree at the 2nd attempt */
        val confidenceDegree: ConfidenceDegree?,

        /** The explanation of its answer provided at the 2nd attempt */
        val explanation: String?
    ) {
        /** Likert grade given by the learner, indexed by the id of the graded Response */
        var grades: MutableMap<Long, Int> = mutableMapOf()

        /** Optional justifications of each grade, indexed by the id of the graded Response */
        var justifications: MutableMap<Long, String> = mutableMapOf()

        /**
         * Extract the evaluations from the EvaluationPhaseSubmission.
         * The Likert form always submits a grade for each response to assess: -1 when the learner
         * selected "no grade", which is stored as any other grade.
         * When the sequence is configured without justifications, all the grades are considered.
         * When the sequence is configured with justifications, only the grades provided with a justification of at least
         * [MIN_JUSTIFICATION_LENGTH] characters (once trimmed) are considered.
         */
        fun parseEvaluations(withJustifications: Boolean): List<LikertEvaluation> =
            if (withJustifications) {
                grades.mapNotNull { (responseId, grade) ->
                    justifications[responseId]?.trim()
                        ?.takeIf { it.length >= MIN_JUSTIFICATION_LENGTH }
                        ?.let { LikertEvaluation(responseId, grade, it) }
                }
            } else grades.map { (responseId, grade) ->
                LikertEvaluation(responseId = responseId, grade)
            }
    }

    companion object {
        const val MIN_JUSTIFICATION_LENGTH = 5
    }
}