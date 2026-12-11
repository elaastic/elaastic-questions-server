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
package org.elaastic.player.evaluation.draxo

import org.elaastic.player.evaluation.PeerEvaluationFeedback
import org.elaastic.activity.evaluation.peergrading.draxo.DraxoEvaluation
import org.elaastic.activity.evaluation.peergrading.draxo.DraxoGrading
import org.elaastic.activity.evaluation.peergrading.draxo.DraxoPeerGrading
import org.elaastic.activity.evaluation.peergrading.draxo.criteria.Criteria
import org.elaastic.activity.evaluation.peergrading.draxo.option.OptionId
import org.elaastic.moderation.UtilityGrade
import java.math.BigDecimal

data class DraxoEvaluationModel(
    val graderName: String,
    val graderNum: Int,
    val score: BigDecimal?,
    val draxoEvaluation: DraxoEvaluation,
    val userCanDisplayStudentsIdentity: Boolean = false,
    val draxoPeerGradingId: Long? = null,
    val utilityGrade: UtilityGrade? = null,
    val hiddenByTeacher: Boolean = false,
    val responseId: Long? = null,
    val canReactOnPeerGrading: Boolean = false,
    val canHidePeerGrading: Boolean = false,
    private val draxoPeerGrading: DraxoPeerGrading? = null
) {
    constructor(
        graderIndex: Int,
        draxoPeerGrading: DraxoPeerGrading,
        userCanDisplayStudentsIdentity: Boolean = false,
        canReactOnPeerGrading: Boolean = false,
        canHidePeerGrading: Boolean = false,
    ) : this(
        if (userCanDisplayStudentsIdentity) draxoPeerGrading.grader.getDisplayName() else "",
        graderIndex + 1,
        DraxoGrading.computeGrade(draxoPeerGrading),
        draxoPeerGrading.getDraxoEvaluation(),
        userCanDisplayStudentsIdentity,
        draxoPeerGrading.id,
        draxoPeerGrading.utilityGrade,
        draxoPeerGrading.hiddenByTeacher,
        draxoPeerGrading.response.id,
        canReactOnPeerGrading = canReactOnPeerGrading,
        canHidePeerGrading = canHidePeerGrading,
        draxoPeerGrading = draxoPeerGrading
    )

    val reviewerName: String?
        get() = graderName.takeIf { userCanDisplayStudentsIdentity }

    private val feedbackText: String?
        get() = if (draxoPeerGrading != null) {
            draxoPeerGrading.feedbackText
        } else {
            draxoEvaluation.getExplanation()?.takeUnless(String::isBlank)
        }

    val feedback: PeerEvaluationFeedback
        get() = PeerEvaluationFeedback(
            evaluationId = draxoPeerGradingId,
            responseId = responseId,
            text = feedbackText,
            utilityGrade = utilityGrade,
            hidden = hiddenByTeacher,
            reported = isReported(),
            canReactOnResponse = canReactOnPeerGrading && canBeReacted(),
            canModerate = canHidePeerGrading,
            hasFeedback = true,
        )

    /**
     * Check if the student has reported this peer grading
     *
     * @return true if the student has reported this peer grading, false
     *    otherwise
     */
    fun isReported() = draxoPeerGrading?.reportReasons.isNullOrBlank().not()

    /**
     * Check if this peer grading can be reacted by a student
     *
     * A peer grading can be reacted if:
     * - it is not hidden by the teacher
     * - it is not reported
     * - the selected option different from DONT_KNOW and NO_OPINION
     *
     * @return true if the student can react to this peer grading, false
     *    otherwise
     */
    fun canBeReacted(): Boolean {
        // We want to check if the last-evaluated critéria is not `DONT_KNOW` or `NO_OPINION`
        // If the `currentCriteria` is null, it means that all the criteria have been evaluated,
        // and we want the last one.
        // For DRAXO, the last criteria is the `O` criteria.
        val currentCriteria: Criteria = this.draxoEvaluation.currentCriteria ?: Criteria.O
        val optionIdSelected: OptionId? = this.draxoEvaluation[currentCriteria]
        return !this.hiddenByTeacher && !this.isReported() && (optionIdSelected != OptionId.DONT_KNOW && optionIdSelected != OptionId.NO_OPINION)
    }

    /** @return the score in a printable format */
    fun prettyScore(): String {
        return (score?.stripTrailingZeros() ?: "-").toString()
    }
}