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
import org.elaastic.user.User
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

    @PostMapping("/submit-utility-grade")
    fun submitUtilityGrade(
        authentication: Authentication,
        @RequestParam evaluationId: Long,
        @RequestParam utilityGrade: UtilityGrade,
    ): ResponseSubmissionAsynchronous =
        perform(authentication, evaluationId, "evaluation.submitUtilityGrade") { user, evaluation ->
            peerGradingService.updateUtilityGrade(user, evaluation, utilityGrade)
        }

    @PostMapping("/report")
    fun report(
        authentication: Authentication,
        @RequestParam evaluationId: Long,
        @RequestParam("reason") reasons: List<String>,
        @RequestParam("other-reason-comment", required = false) otherReasonComment: String?,
    ): ResponseSubmissionAsynchronous =
        perform(authentication, evaluationId, "evaluation.reportEvaluation") { user, evaluation ->
            peerGradingService.updateReport(user, evaluation, reasons, otherReasonComment?.ifBlank { null })
        }

    @PostMapping("/hide/{id}")
    fun hide(authentication: Authentication, @PathVariable id: Long): ResponseSubmissionAsynchronous =
        perform(authentication, id, "evaluation.hideEvaluation") { user, evaluation ->
            requireAccess(peerGradingService.canHidePeerGrading(user, evaluation)) {
                "Only the assignment owner can hide peer feedback"
            }
            check(evaluation.hasFeedback) { "The evaluation has no feedback to hide" }
            peerGradingService.markAsHidden(user, evaluation)
        }

    @PostMapping("/unhide/{id}")
    fun unhide(authentication: Authentication, @PathVariable id: Long): ResponseSubmissionAsynchronous =
        perform(authentication, id, "evaluation.unhideEvaluation") { user, evaluation ->
            peerGradingService.markAsShow(user, evaluation)
        }

    private fun perform(
        authentication: Authentication,
        evaluationId: Long,
        messageKey: String,
        operation: (User, PeerGrading) -> Unit,
    ): ResponseSubmissionAsynchronous {
        val user = (authentication.principal as PrincipalUserResolver).elaasticUser
        val evaluation = peerGradingRepository.findById(evaluationId).orElseThrow {
            EntityNotFoundException("Peer evaluation $evaluationId was not found")
        }
        val locale = LocaleContextHolder.getLocale()

        fun feedback(success: Boolean, headerKey: String, contentKey: String) =
            ResponseSubmissionAsynchronous(
                success,
                messageSource.getMessage(headerKey, null, locale),
                messageSource.getMessage(contentKey, null, locale),
            )

        return try {
            operation(user, evaluation)
            feedback(true, "$messageKey.success.header", "$messageKey.success.content")
        } catch (_: IllegalAccessException) {
            val contentKey = when (messageKey) {
                "evaluation.hideEvaluation", "evaluation.unhideEvaluation" -> "$messageKey.accesDenied.content"
                else -> "$messageKey.error.content"
            }
            feedback(false, "evaluation.accesDenied.header", contentKey)
        } catch (_: IllegalStateException) {
            feedback(false, "$messageKey.error.header", "$messageKey.error.content")
        } catch (_: IllegalArgumentException) {
            feedback(false, "$messageKey.error.header", "$messageKey.error.content")
        }
    }

    data class ResponseSubmissionAsynchronous(val success: Boolean, val header: String, val content: String)
}
