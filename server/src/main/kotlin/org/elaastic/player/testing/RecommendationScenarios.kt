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

package org.elaastic.player.testing

import org.elaastic.activity.results.ConfidenceDistribution
import org.elaastic.activity.results.ConfidenceDistributionOnResponse
import org.elaastic.activity.results.GradingDistribution
import org.elaastic.activity.results.GradingDistributionOnResponse
import org.elaastic.activity.results.ResponsesDistribution
import org.elaastic.activity.results.ResponsesDistributionOnAttempt
import org.elaastic.common.web.MessageBuilder
import org.elaastic.player.chart.confidence.ConfidenceDistributionChartModel
import org.elaastic.player.chart.evaluation.EvaluationDistributionChartModel
import org.elaastic.player.chart.response.ChoiceSpecificationData
import org.elaastic.player.chart.response.ResponseDistributionChartModel
import org.elaastic.player.recommendation.ExplanationD
import org.elaastic.player.recommendation.ExplanationP1
import org.elaastic.player.recommendation.ExplanationPConf
import org.elaastic.player.recommendation.ExplanationPPeer
import org.elaastic.player.recommendation.PopupDetailedExplanation
import org.elaastic.player.recommendation.RecommendationModel
import org.elaastic.player.results.ChoiceResultsModel
import org.elaastic.player.results.ResultsModel

internal data class RecommendationSituation(
    val description: String,
    val resultsModel: ResultsModel?,
    val sequenceId: Long
)

internal fun recommendationScenarios(messageBuilder: MessageBuilder): List<RecommendationSituation> =
    buildList {
        addAll(beforeEvaluation(messageBuilder))
        addAll(whenEvaluationWasSkipped(messageBuilder))
        addAll(afterEvaluation(messageBuilder))
    }

private fun beforeEvaluation(messageBuilder: MessageBuilder): List<RecommendationSituation> = listOf(
    RecommendationSituation(
        description = "1. End sequence because there are no explanations",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 1,
            recommendationModel = RecommendationModel(
                noCorrectExplanation = true,
                message = messageBuilder.message("player.sequence.recommendation.skipPhase2.message"),
                popupDetailedExplanation = PopupDetailedExplanation.NO_EXPLANATION_FOR_CORRECT_ANSWERS
            )
        ),
        sequenceId = 1
    ),
    RecommendationSituation(
        description = "2. End sequence because p1 > 70%",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 2,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 2,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(100, arrayOf(10, 83, 4, 3), 0)
                ).toLegacyFormat()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.skipPhase2.weak_benefits.message"),
                explanationP1 = ExplanationP1.VERY_HIGH,
                popupDetailedExplanation = PopupDetailedExplanation.WEAK_BENEFITS
            )
        ),
        sequenceId = 2
    ),
    RecommendationSituation(
        description = "3. Skip phase 2 because p1 < 30% and pconf < 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 3,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 3,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(100, arrayOf(42, 12, 33, 13), 0)
                ).toLegacyFormat()
            ),
            confidenceDistributionChartModel = ConfidenceDistributionChartModel(
                interactionId = 3,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ConfidenceDistribution(
                    listOf(
                        ConfidenceDistributionOnResponse(42, arrayOf(10, 10, 12, 10), 0),
                        ConfidenceDistributionOnResponse(12, arrayOf(8, 3, 0, 1), 0),
                        ConfidenceDistributionOnResponse(33, arrayOf(0, 0, 0, 33), 0),
                        ConfidenceDistributionOnResponse(13, arrayOf(3, 1, 5, 4), 0)
                    )
                ).toJSON()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.skipPhase2.message"),
                explanationP1 = ExplanationP1.TOO_LOW,
                explanationPConf = ExplanationPConf.PCONF_NEG,
                popupDetailedExplanation = PopupDetailedExplanation.NON_SIGNIFICANT_BENEFITS
            )
        ),
        sequenceId = 3
    ),
    RecommendationSituation(
        description = "4. Provide hint because p1 < 30% and pconf > 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 4,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 4,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(20, arrayOf(12, 3, 3, 2), 0)
                ).toLegacyFormat()
            ),
            confidenceDistributionChartModel = ConfidenceDistributionChartModel(
                interactionId = 4,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ConfidenceDistribution(
                    listOf(
                        ConfidenceDistributionOnResponse(12, arrayOf(3, 2, 3, 4), 0),
                        ConfidenceDistributionOnResponse(3, arrayOf(0, 0, 0, 3), 0),
                        ConfidenceDistributionOnResponse(3, arrayOf(3, 0, 0, 0), 0),
                        ConfidenceDistributionOnResponse(2, arrayOf(1, 0, 0, 1), 0)
                    )
                ).toJSON()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.provide_hint.message"),
                explanationP1 = ExplanationP1.TOO_LOW,
                explanationPConf = ExplanationPConf.PCONF_POS,
                popupDetailedExplanation = PopupDetailedExplanation.WEAK_BENEFITS
            )
        ),
        sequenceId = 4
    ),
    RecommendationSituation(
        description = "5. Provide hint because p1 < 30% and pconf = 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 5,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 5,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(84, arrayOf(20, 14, 32, 18), 0)
                ).toLegacyFormat()
            ),
            confidenceDistributionChartModel = ConfidenceDistributionChartModel(
                interactionId = 5,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ConfidenceDistribution(
                    listOf(
                        ConfidenceDistributionOnResponse(20, arrayOf(8, 9, 0, 3), 0),
                        ConfidenceDistributionOnResponse(14, arrayOf(4, 7, 1, 2), 0),
                        ConfidenceDistributionOnResponse(32, arrayOf(10, 20, 0, 2), 0),
                        ConfidenceDistributionOnResponse(18, arrayOf(2, 6, 5, 5), 0)
                    )
                ).toJSON()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.provide_hint.message"),
                explanationP1 = ExplanationP1.TOO_LOW,
                explanationPConf = ExplanationPConf.PCONF_ZERO,
                popupDetailedExplanation = PopupDetailedExplanation.WEAK_BENEFITS
            )
        ),
        sequenceId = 5
    ),
    RecommendationSituation(
        description = "6. Provide hint because p1 < 30% and pconf is null",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 6,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 6,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(10, arrayOf(4, 1, 3, 2), 0)
                ).toLegacyFormat()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.provide_hint.message"),
                explanationP1 = ExplanationP1.TOO_LOW,
                popupDetailedExplanation = PopupDetailedExplanation.WEAK_BENEFITS
            )
        ),
        sequenceId = 6
    ),
)

private fun whenEvaluationWasSkipped(messageBuilder: MessageBuilder): List<RecommendationSituation> = listOf(
    RecommendationSituation(
        description = "7. Phase 2 was skipped: no explanations for correct answers",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 7,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 7,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(10, arrayOf(4, 1, 3, 2), 0)
                ).toLegacyFormat()
            ),
            recommendationModel = RecommendationModel(
                noCorrectExplanation = true,
                message = messageBuilder.message("player.sequence.recommendation.focus_on_incorrect_detailed"),
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_INCORRECT
            )
        ),
        sequenceId = 7
    ),
    RecommendationSituation(
        description = "8. Phase 2 was skipped: discussion must be brief and focus on incorrect answers because p1 > 70% and pConf < 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 8,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 8,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(3)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(100, arrayOf(10, 2, 81, 7), 0)
                ).toLegacyFormat()
            ),
            confidenceDistributionChartModel = ConfidenceDistributionChartModel(
                interactionId = 8,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(3)
                ),
                results = ConfidenceDistribution(
                    listOf(
                        ConfidenceDistributionOnResponse(10, arrayOf(4, 3, 2, 1), 0),
                        ConfidenceDistributionOnResponse(2, arrayOf(0, 2, 0, 0), 0),
                        ConfidenceDistributionOnResponse(81, arrayOf(81, 0, 0, 0), 0),
                        ConfidenceDistributionOnResponse(7, arrayOf(1, 2, 1, 3), 0)
                    )
                ).toJSON()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.focus_on_incorrect_brief"),
                explanationP1 = ExplanationP1.VERY_HIGH_SKIP,
                explanationPConf = ExplanationPConf.PCONF_NEG_SKIP,
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_INCORRECT
            )
        ),
        sequenceId = 8
    ),
    RecommendationSituation(
        description = "9. Phase 2 was skipped: discussion must focus on incorrect answers because p1 > 70% and pConf > 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 9,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 9,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(3)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(100, arrayOf(10, 2, 81, 7), 0)
                ).toLegacyFormat()
            ),
            confidenceDistributionChartModel = ConfidenceDistributionChartModel(
                interactionId = 9,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(3)
                ),
                results = ConfidenceDistribution(
                    listOf(
                        ConfidenceDistributionOnResponse(10, arrayOf(4, 3, 2, 1), 0),
                        ConfidenceDistributionOnResponse(2, arrayOf(0, 2, 0, 0), 0),
                        ConfidenceDistributionOnResponse(81, arrayOf(1, 2, 10, 68), 0),
                        ConfidenceDistributionOnResponse(7, arrayOf(1, 2, 1, 3), 0)
                    )
                ).toJSON()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.focus_on_correct_brief"),
                explanationP1 = ExplanationP1.VERY_HIGH_SKIP,
                explanationPConf = ExplanationPConf.PCONF_POS_SKIP,
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_CORRECT
            )
        ),
        sequenceId = 9
    ),
    RecommendationSituation(
        description = "10. Phase 2 was skipped: discussion must be detailed and focus on incorrect answers because p1 > 70% and pConf = 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 10,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 10,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(84, arrayOf(7, 70, 7, 0), 0)
                ).toLegacyFormat()
            ),
            confidenceDistributionChartModel = ConfidenceDistributionChartModel(
                interactionId = 10,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ConfidenceDistribution(
                    listOf(
                        ConfidenceDistributionOnResponse(7, arrayOf(0, 0, 3, 4), 0),
                        ConfidenceDistributionOnResponse(70, arrayOf(10, 10, 20, 30), 0),
                        ConfidenceDistributionOnResponse(7, arrayOf(2, 2, 1, 2), 0),
                        ConfidenceDistributionOnResponse(0, arrayOf(0, 0, 0, 0), 0)
                    )
                ).toJSON()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.focus_on_correct_brief"),
                explanationP1 = ExplanationP1.VERY_HIGH_SKIP,
                explanationPConf = ExplanationPConf.PCONF_ZERO_SKIP,
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_CORRECT
            )
        ),
        sequenceId = 10
    ),
    RecommendationSituation(
        description = "11. Phase 2 was skipped: discussion must focus on correct answers because p1 > 70% and pConf is null",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 11,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 11,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(84, arrayOf(7, 70, 7, 0), 0)
                ).toLegacyFormat()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.focus_on_correct"),
                explanationP1 = ExplanationP1.VERY_HIGH_SKIP,
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_CORRECT
            )
        ),
        sequenceId = 11
    ),
    RecommendationSituation(
        description = "12. Phase 2 was skipped: discussion must be detailed and focus on correct answers because p1 < 30% and pConf < 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 12,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 12,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(11, arrayOf(5, 1, 3, 2), 0)
                ).toLegacyFormat()
            ),
            confidenceDistributionChartModel = ConfidenceDistributionChartModel(
                interactionId = 12,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ConfidenceDistribution(
                    listOf(
                        ConfidenceDistributionOnResponse(5, arrayOf(1, 2, 1, 1), 0),
                        ConfidenceDistributionOnResponse(1, arrayOf(1, 0, 0, 0), 0),
                        ConfidenceDistributionOnResponse(3, arrayOf(1, 1, 0, 1), 0),
                        ConfidenceDistributionOnResponse(2, arrayOf(0, 1, 0, 1), 0)
                    )
                ).toJSON()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.focus_on_incorrect_detailed"),
                explanationP1 = ExplanationP1.TOO_LOW_SKIP,
                explanationPConf = ExplanationPConf.PCONF_NEG_SKIP,
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_INCORRECT
            )
        ),
        sequenceId = 12
    ),
    RecommendationSituation(
        description = "13. Phase 2 was skipped: discussion must be detailed and focus on incorrect answers because p1 < 30% and pConf > 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 13,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 13,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(11, arrayOf(5, 1, 3, 2), 0)
                ).toLegacyFormat()
            ),
            confidenceDistributionChartModel = ConfidenceDistributionChartModel(
                interactionId = 13,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ConfidenceDistribution(
                    listOf(
                        ConfidenceDistributionOnResponse(5, arrayOf(1, 2, 1, 1), 0),
                        ConfidenceDistributionOnResponse(1, arrayOf(0, 0, 0, 1), 0),
                        ConfidenceDistributionOnResponse(3, arrayOf(1, 1, 0, 1), 0),
                        ConfidenceDistributionOnResponse(2, arrayOf(0, 1, 0, 1), 0)
                    )
                ).toJSON()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.focus_on_correct_detailed"),
                explanationP1 = ExplanationP1.TOO_LOW_SKIP,
                explanationPConf = ExplanationPConf.PCONF_POS_SKIP,
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_CORRECT
            )
        ),
        sequenceId = 13
    ),
    RecommendationSituation(
        description = "14. Phase 2 was skipped: discussion must be detailed and focus on incorrect answers because p1 < 30% and pConf = 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 14,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 14,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(11, arrayOf(5, 1, 3, 2), 0)
                ).toLegacyFormat()
            ),
            confidenceDistributionChartModel = ConfidenceDistributionChartModel(
                interactionId = 14,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ConfidenceDistribution(
                    listOf(
                        ConfidenceDistributionOnResponse(5, arrayOf(0, 0, 0, 5), 0),
                        ConfidenceDistributionOnResponse(1, arrayOf(0, 0, 0, 1), 0),
                        ConfidenceDistributionOnResponse(3, arrayOf(0, 0, 0, 3), 0),
                        ConfidenceDistributionOnResponse(2, arrayOf(0, 0, 0, 2), 0)
                    )
                ).toJSON()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.focus_on_correct_detailed"),
                explanationP1 = ExplanationP1.TOO_LOW_SKIP,
                explanationPConf = ExplanationPConf.PCONF_ZERO_SKIP,
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_CORRECT
            )
        ),
        sequenceId = 14
    ),
    RecommendationSituation(
        description = "15. Phase 2 was skipped: discussion must be detailed and focus on incorrect answers because p1 < 30% and pConf is null",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 15,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 15,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(11, arrayOf(5, 1, 3, 2), 0)
                ).toLegacyFormat()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.focus_on_incorrect"),
                explanationP1 = ExplanationP1.TOO_LOW_SKIP,
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_INCORRECT
            )
        ),
        sequenceId = 15
    ),
)

private fun afterEvaluation(messageBuilder: MessageBuilder): List<RecommendationSituation> = listOf(
    RecommendationSituation(
        description = "16. Phase 2 was played: discussion must be detailed and focus on correct answers because pPeer > 0 and d < 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 16,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 16,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(11, arrayOf(5, 1, 3, 2), 0),
                    ResponsesDistributionOnAttempt(11, arrayOf(5, 0, 4, 2), 0)
                ).toLegacyFormat()
            ),
            evaluationDistributionChartModel = EvaluationDistributionChartModel(
                interactionId = 16,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = GradingDistribution(
                    listOf(
                        GradingDistributionOnResponse(10, arrayOf(2, 6, 2, 0, 0), 0),
                        GradingDistributionOnResponse(2, arrayOf(0, 0, 0, 0, 2), 0),
                        GradingDistributionOnResponse(6, arrayOf(2, 2, 0, 0, 2), 0),
                        GradingDistributionOnResponse(4, arrayOf(0, 2, 0, 2, 0), 0)
                    )
                ).toLegacyFormat()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.focus_on_correct_detailed"),
                explanationD = ExplanationD.D_NEG,
                explanationPPeer = ExplanationPPeer.PPEER_POS,
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_CORRECT
            )
        ),
        sequenceId = 16
    ),
    RecommendationSituation(
        description = "17. Phase 2 was played: discussion must focus on incorrect answers because pPeer < 0 and d = 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 17,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 17,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(45, arrayOf(16, 1, 14, 14), 0),
                    ResponsesDistributionOnAttempt(45, arrayOf(7, 1, 15, 22), 0)
                ).toLegacyFormat()
            ),
            evaluationDistributionChartModel = EvaluationDistributionChartModel(
                interactionId = 17,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = GradingDistribution(
                    listOf(
                        GradingDistributionOnResponse(30, arrayOf(10, 5, 2, 13, 10), 0),
                        GradingDistributionOnResponse(45, arrayOf(13, 8, 7, 13, 4), 0),
                        GradingDistributionOnResponse(30, arrayOf(5, 1, 6, 7, 11), 0),
                        GradingDistributionOnResponse(30, arrayOf(5, 10, 6, 6, 3), 0)
                    )
                ).toLegacyFormat()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.focus_on_incorrect_detailed"),
                explanationD = ExplanationD.D_ZERO,
                explanationPPeer = ExplanationPPeer.PPEER_NEG,
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_INCORRECT
            )
        ),
        sequenceId = 17
    ),
    RecommendationSituation(
        description = "18. Phase 2 was played: discussion must be detailed and focus on correct answers because pPeer = 0 and d < 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 18,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 18,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(11, arrayOf(5, 1, 3, 2), 0),
                    ResponsesDistributionOnAttempt(11, arrayOf(5, 0, 4, 2), 0)
                ).toLegacyFormat()
            ),
            evaluationDistributionChartModel = EvaluationDistributionChartModel(
                interactionId = 18,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = GradingDistribution(
                    listOf(
                        GradingDistributionOnResponse(15, arrayOf(0, 0, 0, 0, 15), 0),
                        GradingDistributionOnResponse(3, arrayOf(0, 0, 0, 0, 3), 0),
                        GradingDistributionOnResponse(9, arrayOf(0, 0, 0, 0, 9), 0),
                        GradingDistributionOnResponse(6, arrayOf(0, 0, 0, 0, 6), 0)
                    )
                ).toLegacyFormat()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.focus_on_correct_detailed"),
                explanationD = ExplanationD.D_NEG,
                explanationPPeer = ExplanationPPeer.PPEER_ZERO,
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_CORRECT
            )
        ),
        sequenceId = 18
    ),
    RecommendationSituation(
        description = "19. Phase 2 was played: discussion must focus on correct answers because pPeer > 0 and d > 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 19,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 19,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(45, arrayOf(16, 1, 14, 14), 0),
                    ResponsesDistributionOnAttempt(45, arrayOf(14, 3, 14, 14), 0)
                ).toLegacyFormat()
            ),
            evaluationDistributionChartModel = EvaluationDistributionChartModel(
                interactionId = 19,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = GradingDistribution(
                    listOf(
                        GradingDistributionOnResponse(42, arrayOf(13, 23, 2, 5, 2), 0),
                        GradingDistributionOnResponse(22, arrayOf(1, 4, 3, 1, 13), 0),
                        GradingDistributionOnResponse(36, arrayOf(14, 10, 6, 0, 6), 0),
                        GradingDistributionOnResponse(35, arrayOf(3, 19, 6, 1, 6), 0)
                    )
                ).toLegacyFormat()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.focus_on_correct"),
                explanationD = ExplanationD.D_POS,
                explanationPPeer = ExplanationPPeer.PPEER_POS,
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_CORRECT
            )
        ),
        sequenceId = 19
    ),
    RecommendationSituation(
        description = "20. Phase 2 was played: discussion must focus on correct answers because pPeer = 0 and d > 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 20,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 20,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(45, arrayOf(16, 1, 14, 14), 0),
                    ResponsesDistributionOnAttempt(45, arrayOf(14, 3, 14, 14), 0)
                ).toLegacyFormat()
            ),
            evaluationDistributionChartModel = EvaluationDistributionChartModel(
                interactionId = 20,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = GradingDistribution(
                    listOf(
                        GradingDistributionOnResponse(30, arrayOf(10, 5, 2, 13, 10), 0),
                        GradingDistributionOnResponse(45, arrayOf(10, 8, 7, 13, 7), 0),
                        GradingDistributionOnResponse(30, arrayOf(5, 1, 6, 7, 11), 0),
                        GradingDistributionOnResponse(30, arrayOf(5, 10, 6, 6, 3), 0)
                    )
                ).toLegacyFormat()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.focus_on_correct"),
                explanationD = ExplanationD.D_POS,
                explanationPPeer = ExplanationPPeer.PPEER_ZERO,
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_CORRECT
            )
        ),
        sequenceId = 20
    ),
    RecommendationSituation(
        description = "21. Phase 2 was played: discussion must be focus on correct answers because pPeer > 0 and d = 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 21,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 21,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(45, arrayOf(16, 1, 14, 14), 0),
                    ResponsesDistributionOnAttempt(45, arrayOf(16, 1, 14, 14), 0)
                ).toLegacyFormat()
            ),
            evaluationDistributionChartModel = EvaluationDistributionChartModel(
                interactionId = 21,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = GradingDistribution(
                    listOf(
                        GradingDistributionOnResponse(42, arrayOf(13, 23, 2, 5, 2), 0),
                        GradingDistributionOnResponse(22, arrayOf(1, 4, 3, 1, 13), 0),
                        GradingDistributionOnResponse(36, arrayOf(14, 10, 6, 0, 6), 0),
                        GradingDistributionOnResponse(35, arrayOf(3, 19, 6, 1, 6), 0)
                    )
                ).toLegacyFormat()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.focus_on_correct_detailed"),
                explanationD = ExplanationD.D_ZERO,
                explanationPPeer = ExplanationPPeer.PPEER_POS,
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_CORRECT
            )
        ),
        sequenceId = 21
    ),
    RecommendationSituation(
        description = "22. Phase 2 was played: discussion focus on correct answers because pPeer = 0 and d = 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 22,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 22,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(45, arrayOf(16, 1, 14, 14), 0),
                    ResponsesDistributionOnAttempt(45, arrayOf(16, 1, 14, 14), 0)
                ).toLegacyFormat()
            ),
            evaluationDistributionChartModel = EvaluationDistributionChartModel(
                interactionId = 22,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = GradingDistribution(
                    listOf(
                        GradingDistributionOnResponse(30, arrayOf(10, 5, 2, 13, 10), 0),
                        GradingDistributionOnResponse(45, arrayOf(10, 8, 7, 13, 7), 0),
                        GradingDistributionOnResponse(30, arrayOf(5, 1, 6, 7, 11), 0),
                        GradingDistributionOnResponse(30, arrayOf(5, 10, 6, 6, 3), 0)
                    )
                ).toLegacyFormat()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.focus_on_correct_detailed"),
                explanationD = ExplanationD.D_ZERO,
                explanationPPeer = ExplanationPPeer.PPEER_ZERO,
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_CORRECT
            )
        ),
        sequenceId = 22
    ),
    RecommendationSituation(
        description = "23. Phase 2 was played: discussion must be detailed and focus on incorrect answers because pPeer < 0 and d < 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 23,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 23,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(45, arrayOf(16, 1, 14, 14), 0),
                    ResponsesDistributionOnAttempt(45, arrayOf(16, 0, 15, 14), 0)
                ).toLegacyFormat()
            ),
            evaluationDistributionChartModel = EvaluationDistributionChartModel(
                interactionId = 23,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = GradingDistribution(
                    listOf(
                        GradingDistributionOnResponse(30, arrayOf(10, 5, 2, 13, 10), 0),
                        GradingDistributionOnResponse(45, arrayOf(13, 8, 7, 13, 4), 0),
                        GradingDistributionOnResponse(30, arrayOf(5, 1, 6, 7, 11), 0),
                        GradingDistributionOnResponse(30, arrayOf(5, 10, 6, 6, 3), 0)
                    )
                ).toLegacyFormat()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.focus_on_incorrect_detailed"),
                explanationD = ExplanationD.D_NEG,
                explanationPPeer = ExplanationPPeer.PPEER_NEG,
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_INCORRECT
            )
        ),
        sequenceId = 23
    ),
    RecommendationSituation(
        description = "24. Phase 2 was played: discussion must focus on incorrect answers because pPeer < 0 and d > 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 24,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 24,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(45, arrayOf(16, 1, 14, 14), 0),
                    ResponsesDistributionOnAttempt(45, arrayOf(7, 10, 15, 14), 0)
                ).toLegacyFormat()
            ),
            evaluationDistributionChartModel = EvaluationDistributionChartModel(
                interactionId = 24,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = GradingDistribution(
                    listOf(
                        GradingDistributionOnResponse(30, arrayOf(10, 5, 2, 13, 10), 0),
                        GradingDistributionOnResponse(45, arrayOf(13, 8, 7, 13, 4), 0),
                        GradingDistributionOnResponse(30, arrayOf(5, 1, 6, 7, 11), 0),
                        GradingDistributionOnResponse(30, arrayOf(5, 10, 6, 6, 3), 0)
                    )
                ).toLegacyFormat()
            ),
            recommendationModel = RecommendationModel(
                message = messageBuilder.message("player.sequence.recommendation.focus_on_incorrect"),
                explanationD = ExplanationD.D_POS,
                explanationPPeer = ExplanationPPeer.PPEER_NEG,
                popupDetailedExplanation = PopupDetailedExplanation.POPULAR_ANSWERS_INCORRECT
            )
        ),
        sequenceId = 24
    ),
)
