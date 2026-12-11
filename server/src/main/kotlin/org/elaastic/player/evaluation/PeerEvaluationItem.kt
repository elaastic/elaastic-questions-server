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

package org.elaastic.player.evaluation

import org.elaastic.activity.evaluation.peergrading.PeerGrading
import org.elaastic.activity.evaluation.peergrading.PeerGradingType
import org.elaastic.activity.evaluation.peergrading.draxo.DraxoPeerGrading
import org.elaastic.player.evaluation.draxo.DraxoEvaluationModel
import java.math.BigDecimal

sealed interface PeerEvaluationItem {
    val type: PeerGradingType

    data class Likert(
        val reviewerNumber: Int,
        val reviewerName: String?,
        val grade: BigDecimal?,
        val feedback: PeerEvaluationFeedback,
    ) : PeerEvaluationItem {
        override val type = PeerGradingType.LIKERT
    }

    data class Draxo(val model: DraxoEvaluationModel) : PeerEvaluationItem {
        override val type = PeerGradingType.DRAXO
    }

    companion object {
        fun from(
            evaluations: List<PeerGrading>,
            showIdentity: Boolean,
            canReact: Boolean,
            canHide: Boolean,
            reviewerOffset: Int = 0,
        ): List<PeerEvaluationItem> =
            evaluations.mapIndexed { index, evaluation ->
                when (evaluation.type) {
                    PeerGradingType.LIKERT -> Likert(
                        reviewerOffset + index + 1,
                        if (showIdentity) evaluation.grader.getDisplayName() else null,
                        evaluation.grade,
                        PeerEvaluationFeedback(
                            evaluationId = evaluation.id,
                            responseId = evaluation.response.id,
                            text = evaluation.feedbackText,
                            utilityGrade = evaluation.utilityGrade,
                            hidden = evaluation.hiddenByTeacher,
                            reported = !evaluation.reportReasons.isNullOrBlank(),
                            canReactOnResponse = canReact,
                            canModerate = canHide,
                        ),
                    )
                    PeerGradingType.DRAXO -> Draxo(
                        DraxoEvaluationModel(
                            reviewerOffset + index,
                            evaluation as DraxoPeerGrading,
                            userCanDisplayStudentsIdentity = showIdentity,
                            canReactOnPeerGrading = canReact,
                            canHidePeerGrading = canHide,
                        )
                    )
                }
            }
    }
}
