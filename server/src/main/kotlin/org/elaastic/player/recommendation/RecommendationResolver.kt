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

package org.elaastic.player.recommendation

import org.elaastic.activity.evaluation.peergrading.PeerGrading
import org.elaastic.activity.response.Response
import org.elaastic.activity.response.ResponseSet
import org.elaastic.common.web.MessageBuilder
import org.elaastic.sequence.Sequence
import java.math.BigDecimal

object RecommendationResolver {

    private const val MIN_RESPONSES = 10
    private const val MESSAGE_PREFIX = "player.sequence.recommendation."
    private val CORRECT_SCORE = BigDecimal.valueOf(100)

    fun resolve(
        responseSet: ResponseSet,
        peerGradings: List<PeerGrading>?,
        sequence: Sequence,
        messageBuilder: MessageBuilder
    ): RecommendationModel? {
        val firstResponses = responseSet[1]
        val learnerResponses = firstResponses.filterNot { it.fake }
        if (learnerResponses.size < MIN_RESPONSES) return null

        return when {
            sequence.recommendableAfterPhase1() ->
                afterPhase1(firstResponses, learnerResponses, messageBuilder)

            !sequence.recommendableAfterPhase2() -> null

            peerGradings.isNullOrEmpty() ->
                afterSkippedPhase2(firstResponses, learnerResponses, messageBuilder)

            else -> afterPhase2(responseSet, peerGradings, messageBuilder)
        }
    }

    private fun afterPhase1(
        firstResponses: List<Response>,
        learnerResponses: List<Response>,
        messageBuilder: MessageBuilder
    ): RecommendationModel? {
        if (!hasCorrectExplanation(firstResponses)) {
            return RecommendationModel(
                noCorrectExplanation = true,
                message = messageBuilder.message("${MESSAGE_PREFIX}skipPhase2.message"),
                popupDetailedExplanation = PopupDetailedExplanation.NO_EXPLANATION_FOR_CORRECT_ANSWERS
            )
        }

        val p1 = IndicatorCalculator.computeP(learnerResponses) ?: return null
        if (IndicatorCalculator.veryHigh(p1)) {
            return RecommendationModel(
                message = messageBuilder.message("${MESSAGE_PREFIX}skipPhase2.weak_benefits.message"),
                explanationP1 = ExplanationP1.VERY_HIGH,
                popupDetailedExplanation = PopupDetailedExplanation.WEAK_BENEFITS
            )
        }
        if (!IndicatorCalculator.tooLow(p1)) return null

        val pConf = IndicatorCalculator.computePConf(learnerResponses)
        val explanationPConf = when {
            pConf == null -> null
            pConf < 0f -> ExplanationPConf.PCONF_NEG
            pConf > 0f -> ExplanationPConf.PCONF_POS
            else -> ExplanationPConf.PCONF_ZERO
        }
        val shouldSkip = explanationPConf == ExplanationPConf.PCONF_NEG
        val messageKey = if (shouldSkip) "skipPhase2.message" else "provide_hint.message"

        return RecommendationModel(
            message = messageBuilder.message(MESSAGE_PREFIX + messageKey),
            explanationP1 = ExplanationP1.TOO_LOW,
            explanationPConf = explanationPConf,
            popupDetailedExplanation = if (shouldSkip) {
                PopupDetailedExplanation.NON_SIGNIFICANT_BENEFITS
            } else {
                PopupDetailedExplanation.WEAK_BENEFITS
            }
        )
    }

    private fun afterSkippedPhase2(
        firstResponses: List<Response>,
        learnerResponses: List<Response>,
        messageBuilder: MessageBuilder
    ): RecommendationModel? {
        if (!hasCorrectExplanation(firstResponses)) {
            return RecommendationModel(
                noCorrectExplanation = true,
                message = messageBuilder.message("${MESSAGE_PREFIX}focus_on_incorrect_detailed"),
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_INCORRECT,
                recommendedExplanationsComparator = IncorrectAndConfidenceDegreeComparator()
            )
        }

        val p1 = IndicatorCalculator.computeP(learnerResponses) ?: return null
        val explanationP1 = when {
            IndicatorCalculator.veryHigh(p1) -> ExplanationP1.VERY_HIGH_SKIP
            IndicatorCalculator.tooLow(p1) -> ExplanationP1.TOO_LOW_SKIP
            else -> return null
        }

        val pConf = IndicatorCalculator.computePConf(learnerResponses)
        val explanationPConf = when {
            pConf == null -> null
            pConf < 0f -> ExplanationPConf.PCONF_NEG_SKIP
            pConf > 0f -> ExplanationPConf.PCONF_POS_SKIP
            else -> ExplanationPConf.PCONF_ZERO_SKIP
        }
        val veryHigh = explanationP1 == ExplanationP1.VERY_HIGH_SKIP
        val focusOnCorrect = when (explanationPConf) {
            ExplanationPConf.PCONF_NEG_SKIP -> false
            null -> veryHigh
            else -> true
        }
        val messageKey = if (focusOnCorrect) {
            when {
                !veryHigh -> "focus_on_correct_detailed"
                pConf == null -> "focus_on_correct"
                else -> "focus_on_correct_brief"
            }
        } else {
            when {
                veryHigh -> "focus_on_incorrect_brief"
                pConf == null -> "focus_on_incorrect"
                else -> "focus_on_incorrect_detailed"
            }
        }

        return RecommendationModel(
            message = messageBuilder.message(MESSAGE_PREFIX + messageKey),
            explanationP1 = explanationP1,
            explanationPConf = explanationPConf,
            popupDetailedExplanation = discussionExplanation(focusOnCorrect),
            recommendedExplanationsComparator =
                if (focusOnCorrect) CorrectAndConfidenceDegreeComparator() else IncorrectAndConfidenceDegreeComparator()
        )
    }

    private fun afterPhase2(
        responseSet: ResponseSet,
        peerGradings: List<PeerGrading>,
        messageBuilder: MessageBuilder
    ): RecommendationModel? {
        val pPeer = IndicatorCalculator.computePPeer(peerGradings) ?: return null
        val d = IndicatorCalculator.computeD(responseSet) ?: return null

        val explanationPPeer = when {
            pPeer < 0f -> ExplanationPPeer.PPEER_NEG
            pPeer > 0f -> ExplanationPPeer.PPEER_POS
            else -> ExplanationPPeer.PPEER_ZERO
        }
        val explanationD = when {
            d < 0f -> ExplanationD.D_NEG
            d > 0f -> ExplanationD.D_POS
            else -> ExplanationD.D_ZERO
        }
        val focusOnCorrect = explanationPPeer != ExplanationPPeer.PPEER_NEG
        val messageKey = when {
            focusOnCorrect && explanationD == ExplanationD.D_POS -> "focus_on_correct"
            focusOnCorrect -> "focus_on_correct_detailed"
            explanationD == ExplanationD.D_POS -> "focus_on_incorrect"
            else -> "focus_on_incorrect_detailed"
        }

        return RecommendationModel(
            message = messageBuilder.message(MESSAGE_PREFIX + messageKey),
            explanationD = explanationD,
            explanationPPeer = explanationPPeer,
            popupDetailedExplanation = discussionExplanation(focusOnCorrect),
            recommendedExplanationsComparator =
                if (focusOnCorrect) CorrectAndMeanGradeComparator() else IncorrectAndMeanGradeComparator()
        )
    }

    private fun hasCorrectExplanation(responses: List<Response>): Boolean =
        responses.any { it.score?.compareTo(CORRECT_SCORE) == 0 && !it.explanation.isNullOrEmpty() }

    private fun discussionExplanation(focusOnCorrect: Boolean): PopupDetailedExplanation =
        if (focusOnCorrect) PopupDetailedExplanation.POPULAR_ANSWERS_CORRECT
        else PopupDetailedExplanation.POPULAR_ANSWERS_INCORRECT
}
