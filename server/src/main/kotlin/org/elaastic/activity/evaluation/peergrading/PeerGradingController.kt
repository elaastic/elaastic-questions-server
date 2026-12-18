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
package org.elaastic.activity.evaluation.peergrading

import org.elaastic.common.util.requireAccess
import org.elaastic.moderation.UtilityGrade
import org.elaastic.user.PrincipalUserResolver
import org.springframework.context.MessageSource
import org.springframework.context.i18n.LocaleContextHolder
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import javax.persistence.EntityNotFoundException

@RestController
@RequestMapping("/peer-grading")
class PeerGradingController(
    private val peerGradingRepository: PeerGradingRepository,
    private val peerGradingService: PeerGradingService,
    private val messageSource: MessageSource,
) {

    /**
     * Allow a learner to indicate how an evaluation (peer assessment) is useful for its learning.
     */
    @PostMapping("/submit-utility-grade")
    fun submitUtilityGrade(
        authentication: Authentication,
        @RequestParam evaluationId: Long,
        @RequestParam utilityGrade: UtilityGrade,
    ): ResponseSubmissionAsynchronous {
        val user = (authentication.principal as PrincipalUserResolver).elaasticUser
        val evaluation = getEvaluation(evaluationId)

        return try {
            peerGradingService.updateUtilityGrade(user, evaluation, utilityGrade)
            buildResponse(true, "$SUBMIT_UTILITY_GRADE.success.header", "$SUBMIT_UTILITY_GRADE.success.content")
        } catch (_: IllegalAccessException) {
            buildResponse(false, ACCESS_DENIED_HEADER, "$SUBMIT_UTILITY_GRADE.error.content")
        } catch (_: IllegalStateException) {
            buildResponse(false, "$SUBMIT_UTILITY_GRADE.error.header", "$SUBMIT_UTILITY_GRADE.error.content")
        } catch (_: IllegalArgumentException) {
            buildResponse(false, "$SUBMIT_UTILITY_GRADE.error.header", "$SUBMIT_UTILITY_GRADE.error.content")
        }
    }

    /**
     * Allow a user to report an evaluation (peer assessment) as inappropriate.
     */
    @PostMapping("/report")
    fun report(
        authentication: Authentication,
        @RequestParam evaluationId: Long,
        @RequestParam("reason") reasons: List<String>,
        @RequestParam("other-reason-comment", required = false) otherReasonComment: String?,
    ): ResponseSubmissionAsynchronous {
        val user = (authentication.principal as PrincipalUserResolver).elaasticUser
        val evaluation = getEvaluation(evaluationId)

        return try {
            peerGradingService.updateReport(user, evaluation, reasons, otherReasonComment?.ifBlank { null })
            buildResponse(true, "$REPORT_EVALUATION.success.header", "$REPORT_EVALUATION.success.content")
        } catch (_: IllegalAccessException) {
            buildResponse(false, ACCESS_DENIED_HEADER, "$REPORT_EVALUATION.error.content")
        } catch (_: IllegalStateException) {
            buildResponse(false, "$REPORT_EVALUATION.error.header", "$REPORT_EVALUATION.error.content")
        } catch (_: IllegalArgumentException) {
            buildResponse(false, "$REPORT_EVALUATION.error.header", "$REPORT_EVALUATION.error.content")
        }
    }

    /**
     * Mark an evaluation (peer assessment) as hidden.
     * I won't be visible anymore for the learners and won't be taken into account for the final grade.
     *
     * Only the assignment owner can hide peer feedback (and unhide).
     */
    @PostMapping("/hide/{id}")
    fun hide(authentication: Authentication, @PathVariable id: Long): ResponseSubmissionAsynchronous {
        val user = (authentication.principal as PrincipalUserResolver).elaasticUser
        val evaluation = getEvaluation(id)

        return try {
            requireAccess(peerGradingService.canHidePeerGrading(user, evaluation)) {
                "Only the assignment owner can hide peer feedback"
            }
            check(evaluation.hasFeedback) { "The evaluation has no feedback to hide" }
            peerGradingService.markAsHidden(user, evaluation)
            buildResponse(true, "$HIDE_EVALUATION.success.header", "$HIDE_EVALUATION.success.content")
        } catch (_: IllegalAccessException) {
            buildResponse(false, ACCESS_DENIED_HEADER, "$HIDE_EVALUATION.accesDenied.content")
        } catch (_: IllegalStateException) {
            buildResponse(false, "$HIDE_EVALUATION.error.header", "$HIDE_EVALUATION.error.content")
        } catch (_: IllegalArgumentException) {
            buildResponse(false, "$HIDE_EVALUATION.error.header", "$HIDE_EVALUATION.error.content")
        }
    }

    /**
     * Mark a hidden evaluation (peer assessment) as visible.
     *
     * Only the assignment owner can unhide peer feedback.
     */
    @PostMapping("/unhide/{id}")
    fun unhide(authentication: Authentication, @PathVariable id: Long): ResponseSubmissionAsynchronous {
        val user = (authentication.principal as PrincipalUserResolver).elaasticUser
        val evaluation = getEvaluation(id)

        return try {
            peerGradingService.markAsShow(user, evaluation)
            buildResponse(true, "$UNHIDE_EVALUATION.success.header", "$UNHIDE_EVALUATION.success.content")
        } catch (_: IllegalAccessException) {
            buildResponse(false, ACCESS_DENIED_HEADER, "$UNHIDE_EVALUATION.accesDenied.content")
        } catch (_: IllegalStateException) {
            buildResponse(false, "$UNHIDE_EVALUATION.error.header", "$UNHIDE_EVALUATION.error.content")
        } catch (_: IllegalArgumentException) {
            buildResponse(false, "$UNHIDE_EVALUATION.error.header", "$UNHIDE_EVALUATION.error.content")
        }
    }

    private fun getEvaluation(evaluationId: Long): PeerGrading =
        peerGradingRepository.findById(evaluationId).orElseThrow {
            EntityNotFoundException("Peer evaluation $evaluationId was not found")
        }

    private fun buildResponse(success: Boolean, headerKey: String, contentKey: String): ResponseSubmissionAsynchronous {
        val locale = LocaleContextHolder.getLocale()
        return ResponseSubmissionAsynchronous(
            success,
            messageSource.getMessage(headerKey, null, locale),
            messageSource.getMessage(contentKey, null, locale),
        )
    }

    private companion object {
        const val SUBMIT_UTILITY_GRADE = "evaluation.submitUtilityGrade"
        const val REPORT_EVALUATION = "evaluation.reportEvaluation"
        const val HIDE_EVALUATION = "evaluation.hideEvaluation"
        const val UNHIDE_EVALUATION = "evaluation.unhideEvaluation"
        const val ACCESS_DENIED_HEADER = "evaluation.accesDenied.header"
    }

    data class ResponseSubmissionAsynchronous(val success: Boolean, val header: String, val content: String)
}
