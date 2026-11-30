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

import org.elaastic.activity.response.ConfidenceDegree
import org.elaastic.activity.results.ConfidenceDistribution
import org.elaastic.activity.results.ConfidenceDistributionOnResponse
import org.elaastic.activity.results.GradingDistribution
import org.elaastic.activity.results.GradingDistributionOnResponse
import org.elaastic.activity.results.ResponsesDistribution
import org.elaastic.activity.results.ResponsesDistributionOnAttempt
import org.elaastic.material.instructional.question.legacy.LearnerChoice
import org.elaastic.player.chart.confidence.ConfidenceDistributionChartModel
import org.elaastic.player.chart.evaluation.EvaluationDistributionChartModel
import org.elaastic.player.chart.response.ChoiceSpecificationData
import org.elaastic.player.chart.response.ResponseDistributionChartModel
import org.elaastic.player.explanations.ChoiceExplanationViewerModel
import org.elaastic.player.explanations.ExplanationData
import org.elaastic.player.explanations.OpenExplanationViewerModel
import org.elaastic.player.explanations.ResponseData
import org.elaastic.player.explanations.TeacherExplanationData
import org.elaastic.player.recommendation.CorrectAndConfidenceDegreeComparator
import org.elaastic.player.recommendation.CorrectAndMeanGradeComparator
import org.elaastic.player.recommendation.IncorrectAndConfidenceDegreeComparator
import org.elaastic.player.recommendation.IncorrectAndMeanGradeComparator
import org.elaastic.player.results.ChoiceResultsModel
import org.elaastic.player.results.OpenResultsModel
import org.elaastic.player.results.ResultsModel
import java.math.BigDecimal
import kotlin.random.Random

internal data class ResultsSituation(
    val description: String,
    val resultsModel: ResultsModel
)

internal fun resultsScenarios(): List<ResultsSituation> =
    buildList {
        addAll(withoutResults())
        addAll(withResultsOrExplanations())
        addAll(withPeerEvaluations())
        addAll(withConfidenceScores())
        addAll(withTeacherExplanations())
    }

private fun withoutResults(): List<ResultsSituation> = listOf(
    ResultsSituation(
        description = "1. Sequence running, hasChoices, no results, no explanations",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 1
        )
    ),
    ResultsSituation(
        description = "2. Sequence stopped, hasChoices, no results, no explanations",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = true,
            sequenceId = 2
        )
    ),
    ResultsSituation(
        description = "3. Sequence running, Open question, no results, no explanations",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 3
        )
    ),
    ResultsSituation(
        description = "4. Sequence stopped, Open question, no results, no explanations",
        resultsModel = OpenResultsModel(
            sequenceIsStopped = true,
            sequenceId = 4
        )
    ),
)

private fun withResultsOrExplanations(): List<ResultsSituation> = listOf(
    ResultsSituation(
        description = "5. Sequence running, hasChoices, has results, no explanations",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 5,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 5,
                choiceSpecification = ChoiceSpecificationData(
                    2,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(4, arrayOf(1, 3), 0)
                ).toLegacyFormat()
            ),
            confidenceDistributionChartModel = ConfidenceDistributionChartModel(
                interactionId = 5,
                choiceSpecification = ChoiceSpecificationData(
                    2,
                    listOf(2)
                ),
                results = ConfidenceDistribution(
                    listOf(
                        ConfidenceDistributionOnResponse(1, arrayOf(1, 0, 0, 0), 0),
                        ConfidenceDistributionOnResponse(3, arrayOf(1, 0, 0, 2), 0)
                    )
                ).toJSON()
            )
        )
    ),
    ResultsSituation(
        description = "6. Sequence running, hasChoices, has results, has explanations",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 6,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 6,
                choiceSpecification = ChoiceSpecificationData(
                    2,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(4, arrayOf(1, 3), 0)
                ).toLegacyFormat()
            ),
            confidenceDistributionChartModel = ConfidenceDistributionChartModel(
                interactionId = 6,
                choiceSpecification = ChoiceSpecificationData(
                    2,
                    listOf(2)
                ),
                results = ConfidenceDistribution(
                    listOf(
                        ConfidenceDistributionOnResponse(1, arrayOf(0, 1, 0, 0), 0),
                        ConfidenceDistributionOnResponse(3, arrayOf(1, 1, 1, 0), 0)
                    )
                ).toJSON()
            ),
            explanationViewerModel = ChoiceExplanationViewerModel(
                explanationsByResponse = mapOf(
                    ResponseData(
                        listOf(1),
                        0,
                        false
                    )
                            to listOf(
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 1",
                            "Joe Walson (@Jwal)",
                            confidenceDegree = ConfidenceDegree.NOT_REALLY_CONFIDENT,
                            score = BigDecimal("0")

                        ),
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 2",
                            "Jack DiCaprio (@Jdic)",
                            confidenceDegree = ConfidenceDegree.CONFIDENT,
                            score = BigDecimal("0")
                        ),
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 3",
                            "Jane Doe (@Jdoe)",
                            confidenceDegree = ConfidenceDegree.TOTALLY_CONFIDENT,
                            score = BigDecimal("0")
                        )
                    ),
                    ResponseData(
                        listOf(2),
                        100,
                        true
                    )
                            to listOf(
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 4",
                            "Wiliam Shakespeare (@Wsha)",
                            confidenceDegree = ConfidenceDegree.CONFIDENT,
                            score = BigDecimal("100")
                        ),
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 5",
                            "Averell Collignon (@Acol)",
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL,
                            score = BigDecimal("100")
                        )
                    )
                )
            )
        )
    ),
    ResultsSituation(
        description = "7. Sequence running, Open question, has explanations",
        resultsModel = OpenResultsModel(
            sequenceIsStopped = false,
            sequenceId = 7,
            explanationViewerModel = OpenExplanationViewerModel(
                explanations = listOf(
                    ExplanationData(
                        responseId = Random.nextLong(),
                        "explication 1",
                        "Joe Walson (@Jwal)"
                    ),
                    ExplanationData(
                        responseId = Random.nextLong(),
                        "explication 2",
                        "Jack DiCaprio (@Jdic)"
                    ),

                    ExplanationData(
                        responseId = Random.nextLong(),
                        "explication 3",
                        "Wiliam Shakespeare (@Wsha)"
                    ),
                    ExplanationData(
                        responseId = Random.nextLong(),
                        "explication 4",
                        "Averell Collignon (@Acol)"
                    )
                )
            )
        )
    ),
)

private fun withPeerEvaluations(): List<ResultsSituation> = listOf(
    ResultsSituation(
        description = "8. Sequence running, hasChoices, has results, has explanations, has evaluations, ppeer > 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 8,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 8,
                choiceSpecification = ChoiceSpecificationData(
                    2,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(4, arrayOf(1, 3), 0)
                ).toLegacyFormat()
            ),
            confidenceDistributionChartModel = ConfidenceDistributionChartModel(
                interactionId = 8,
                choiceSpecification = ChoiceSpecificationData(
                    2,
                    listOf(2)
                ),
                results = ConfidenceDistribution(
                    listOf(
                        ConfidenceDistributionOnResponse(3, arrayOf(0, 1, 1, 1), 0),
                        ConfidenceDistributionOnResponse(3, arrayOf(1, 1, 1, 0), 0)
                    )
                ).toJSON()
            ),
            explanationViewerModel = ChoiceExplanationViewerModel(
                explanationsByResponse = mapOf(
                    ResponseData(
                        listOf(1),
                        0,
                        false
                    )
                            to listOf(
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 1 With Draxo eval",
                            "Joe Walson (@Jwal)",
                            4,
                            4,
                            BigDecimal("3.5"),
                            score = BigDecimal("0"),
                            choiceList = LearnerChoice(listOf(1))
                        ),
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 2 With Draxo eval",
                            "Jack DiCaprio (@Jdic)",
                            2,
                            2,
                            BigDecimal("1.5"),
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL,
                            score = BigDecimal("0"),
                            choiceList = LearnerChoice(listOf(1))
                        )
                    ),
                    ResponseData(
                        listOf(2),
                        100,
                        true
                    )
                            to listOf(
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 3 without Draxo Eval",
                            "Wiliam Shakespeare (@Wsha)",
                            1,
                            0,
                            BigDecimal("5"),
                            confidenceDegree = ConfidenceDegree.NOT_REALLY_CONFIDENT,
                            score = BigDecimal("100"),
                            choiceList = LearnerChoice(listOf(2))
                        ),
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 4 without Draxo Eval",
                            "Averell Collignon (@Acol)",
                            3,
                            0,
                            BigDecimal("1"),
                            confidenceDegree = ConfidenceDegree.TOTALLY_CONFIDENT,
                            score = BigDecimal("100"),
                            choiceList = LearnerChoice(listOf(2))
                        )
                    )
                ),
                recommendedExplanationsComparator = CorrectAndMeanGradeComparator()
            )
        )
    ),
    ResultsSituation(
        description = "9. Sequence running, hasChoices, has results, has explanations, has evaluations, ppeer < 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 9,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 9,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(10, arrayOf(1, 3, 4, 2), 0)
                ).toLegacyFormat()
            ),
            confidenceDistributionChartModel = ConfidenceDistributionChartModel(
                interactionId = 9,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ConfidenceDistribution(
                    listOf(
                        ConfidenceDistributionOnResponse(1, arrayOf(0, 1, 0, 0), 0),
                        ConfidenceDistributionOnResponse(3, arrayOf(0, 2, 1, 0), 0),
                        ConfidenceDistributionOnResponse(4, arrayOf(3, 1, 0, 0), 0),
                        ConfidenceDistributionOnResponse(2, arrayOf(1, 0, 1, 0), 0)
                    )
                ).toJSON()
            ),
            evaluationDistributionChartModel = EvaluationDistributionChartModel(
                interactionId = 9,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = GradingDistribution(
                    listOf(
                        GradingDistributionOnResponse(15, arrayOf(1, 7, 1, 1, 5), 0),
                        GradingDistributionOnResponse(12, arrayOf(1, 0, 2, 8, 1), 0),
                        GradingDistributionOnResponse(10, arrayOf(3, 0, 1, 4, 2), 0),
                        GradingDistributionOnResponse(3, arrayOf(1, 0, 1, 1, 0), 0)
                    )
                ).toLegacyFormat()
            ),
            explanationViewerModel = ChoiceExplanationViewerModel(
                explanationsByResponse = mapOf(
                    ResponseData(
                        listOf(1),
                        0,
                        false
                    )
                            to listOf(
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 1",
                            "Joe Walson (@Jwal)",
                            4,
                            4,
                            BigDecimal("3.5"),
                            confidenceDegree = ConfidenceDegree.CONFIDENT,
                            score = BigDecimal("0"),
                            choiceList = LearnerChoice(listOf(1))
                        ),
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 2",
                            "Jack DiCaprio (@Jdic)",
                            2,
                            2,
                            BigDecimal("1.5"),
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL,
                            score = BigDecimal("0"),
                            choiceList = LearnerChoice(listOf(1))
                        )
                    ),
                    ResponseData(
                        listOf(2),
                        100,
                        true
                    )
                            to listOf(
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 3",
                            "Wiliam Shakespeare (@Wsha)",
                            1,
                            1,
                            BigDecimal("5"),
                            confidenceDegree = ConfidenceDegree.NOT_REALLY_CONFIDENT,
                            score = BigDecimal("100"),
                            choiceList = LearnerChoice(listOf(2))
                        ),
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 4",
                            "Averell Collignon (@Acol)",
                            3,
                            3,
                            BigDecimal("1"),
                            confidenceDegree = ConfidenceDegree.TOTALLY_CONFIDENT,
                            score = BigDecimal("100"),
                            choiceList = LearnerChoice(listOf(2))
                        )
                    )
                ),
                recommendedExplanationsComparator = IncorrectAndMeanGradeComparator()
            )
        )
    ),
)

private fun withConfidenceScores(): List<ResultsSituation> = listOf(
    ResultsSituation(
        description = "10. Sequence running, hasChoices, has results, has explanations, no evaluations, pconf > 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 10,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 10,
                choiceSpecification = ChoiceSpecificationData(
                    2,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(4, arrayOf(1, 3), 0)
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
                        ConfidenceDistributionOnResponse(10, arrayOf(1, 3, 1, 5), 0),
                        ConfidenceDistributionOnResponse(17, arrayOf(2, 3, 2, 10), 0),
                        ConfidenceDistributionOnResponse(7, arrayOf(1, 1, 2, 4), 0),
                        ConfidenceDistributionOnResponse(10, arrayOf(3, 1, 5, 1), 0)
                    )
                ).toJSON()
            ),
            explanationViewerModel = ChoiceExplanationViewerModel(
                explanationsByResponse = mapOf(
                    ResponseData(
                        listOf(1),
                        0,
                        false
                    )
                            to listOf(
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 1",
                            "Joe Walson (@Jwal)",
                            confidenceDegree = ConfidenceDegree.CONFIDENT,
                            score = BigDecimal("0"),
                            choiceList = LearnerChoice(listOf(1))
                        ),
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 2",
                            "Jack DiCaprio (@Jdic)",
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL,
                            score = BigDecimal("0"),
                            choiceList = LearnerChoice(listOf(1))
                        )
                    ),
                    ResponseData(
                        listOf(2),
                        100,
                        true
                    )
                            to listOf(
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 3",
                            "Wiliam Shakespeare (@Wsha)",
                            confidenceDegree = ConfidenceDegree.NOT_REALLY_CONFIDENT,
                            score = BigDecimal("100"),
                            choiceList = LearnerChoice(listOf(2))
                        ),
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 4",
                            "Averell Collignon (@Acol)",
                            confidenceDegree = ConfidenceDegree.TOTALLY_CONFIDENT,
                            score = BigDecimal("100"),
                            choiceList = LearnerChoice(listOf(2))
                        )
                    )
                ),
                recommendedExplanationsComparator = CorrectAndConfidenceDegreeComparator()
            )
        )
    ),
    ResultsSituation(
        description = "11. Sequence running, hasChoices, has results, has explanations, no evaluations, pconf < 0",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 11,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 11,
                choiceSpecification = ChoiceSpecificationData(
                    2,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(4, arrayOf(1, 3), 0)
                ).toLegacyFormat()
            ),
            confidenceDistributionChartModel = ConfidenceDistributionChartModel(
                interactionId = 11,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = ConfidenceDistribution(
                    listOf(
                        ConfidenceDistributionOnResponse(10, arrayOf(1, 3, 1, 5), 0),
                        ConfidenceDistributionOnResponse(18, arrayOf(10, 3, 2, 2), 0),
                        ConfidenceDistributionOnResponse(7, arrayOf(1, 1, 2, 4), 0),
                        ConfidenceDistributionOnResponse(10, arrayOf(3, 1, 5, 1), 0)
                    )
                ).toJSON()
            ),
            explanationViewerModel = ChoiceExplanationViewerModel(
                explanationsByResponse = mapOf(
                    ResponseData(
                        listOf(1),
                        0,
                        false
                    )
                            to listOf(
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 1",
                            "Joe Walson (@Jwal)",
                            confidenceDegree = ConfidenceDegree.CONFIDENT,
                            score = BigDecimal("0"),
                            choiceList = LearnerChoice(listOf(1))
                        ),
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 2",
                            "Jack DiCaprio (@Jdic)",
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL,
                            score = BigDecimal("0"),
                            choiceList = LearnerChoice(listOf(1))
                        )
                    ),
                    ResponseData(
                        listOf(2),
                        100,
                        true
                    )
                            to listOf(
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 3",
                            "Wiliam Shakespeare (@Wsha)",
                            confidenceDegree = ConfidenceDegree.NOT_REALLY_CONFIDENT,
                            score = BigDecimal("100"),
                            choiceList = LearnerChoice(listOf(2))
                        ),
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 4",
                            "Averell Collignon (@Acol)",
                            confidenceDegree = ConfidenceDegree.TOTALLY_CONFIDENT,
                            score = BigDecimal("100"),
                            choiceList = LearnerChoice(listOf(2))
                        )
                    )
                ),
                recommendedExplanationsComparator = IncorrectAndConfidenceDegreeComparator()
            )
        )
    ),
)

private fun withTeacherExplanations(): List<ResultsSituation> = listOf(
    ResultsSituation(
        description = "12. Sequence running, hasChoices, has results, has explanations, teacherExplanation",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 12,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 12,
                choiceSpecification = ChoiceSpecificationData(
                    2,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(4, arrayOf(1, 3), 0)
                ).toLegacyFormat()
            ),
            confidenceDistributionChartModel = ConfidenceDistributionChartModel(
                interactionId = 12,
                choiceSpecification = ChoiceSpecificationData(
                    2,
                    listOf(2)
                ),
                results = ConfidenceDistribution(
                    listOf(
                        ConfidenceDistributionOnResponse(1, arrayOf(0, 1, 0, 0), 0),
                        ConfidenceDistributionOnResponse(3, arrayOf(1, 1, 1, 0), 0)
                    )
                ).toJSON()
            ),
            explanationViewerModel = ChoiceExplanationViewerModel(
                explanationsByResponse = mapOf(
                    ResponseData(
                        listOf(1),
                        0,
                        false
                    )
                            to listOf(
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 1",
                            "Joe Walson (@Jwal)",
                            confidenceDegree = ConfidenceDegree.NOT_REALLY_CONFIDENT,
                            score = BigDecimal("0")

                        ),
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 2",
                            "Jack DiCaprio (@Jdic)",
                            confidenceDegree = ConfidenceDegree.CONFIDENT,
                            score = BigDecimal("0")
                        ),
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 3",
                            "Jane Doe (@Jdoe)",
                            confidenceDegree = ConfidenceDegree.TOTALLY_CONFIDENT,
                            score = BigDecimal("0")
                        )
                    ),
                    ResponseData(
                        listOf(2),
                        100,
                        true
                    )
                            to listOf(
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 4",
                            "Wiliam Shakespeare (@Wsha)",
                            confidenceDegree = ConfidenceDegree.CONFIDENT,
                            score = BigDecimal("100")
                        ),
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 5",
                            "Averell Collignon (@Acol)",
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL,
                            score = BigDecimal("100")
                        ),
                        TeacherExplanationData(
                            responseId = Random.nextLong(),
                            "explication de l'enseignant",
                            "Franck Sil (@fsil)",
                            confidenceDegree = ConfidenceDegree.CONFIDENT,
                            score = BigDecimal("100")
                        )
                    )
                )
            )
        )
    ),
    ResultsSituation(
        description = "13. Sequence running, hasChoices, has results, has explanations, has evaluations, teacherExplanation",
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
                    ResponsesDistributionOnAttempt(10, arrayOf(1, 3, 4, 2), 0)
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
                        ConfidenceDistributionOnResponse(1, arrayOf(0, 1, 0, 0), 0),
                        ConfidenceDistributionOnResponse(3, arrayOf(0, 2, 1, 0), 0),
                        ConfidenceDistributionOnResponse(4, arrayOf(3, 1, 0, 0), 0),
                        ConfidenceDistributionOnResponse(2, arrayOf(1, 0, 1, 0), 0)
                    )
                ).toJSON()
            ),
            evaluationDistributionChartModel = EvaluationDistributionChartModel(
                interactionId = 13,
                choiceSpecification = ChoiceSpecificationData(
                    4,
                    listOf(2)
                ),
                results = GradingDistribution(
                    listOf(
                        GradingDistributionOnResponse(15, arrayOf(1, 7, 1, 1, 5), 0),
                        GradingDistributionOnResponse(12, arrayOf(1, 0, 2, 8, 1), 0),
                        GradingDistributionOnResponse(10, arrayOf(3, 0, 1, 4, 2), 0),
                        GradingDistributionOnResponse(3, arrayOf(1, 0, 1, 1, 0), 0)
                    )
                ).toLegacyFormat()
            ),
            explanationViewerModel = ChoiceExplanationViewerModel(
                explanationsByResponse = mapOf(
                    ResponseData(
                        listOf(1),
                        0,
                        false
                    )
                            to listOf(
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 1",
                            "Joe Walson (@Jwal)",
                            4,
                            4,
                            BigDecimal("3.5"),
                            confidenceDegree = ConfidenceDegree.CONFIDENT,
                            score = BigDecimal("0"),
                            choiceList = LearnerChoice(listOf(1))
                        ),
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 2",
                            "Jack DiCaprio (@Jdic)",
                            2,
                            2,
                            BigDecimal("1.5"),
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL,
                            score = BigDecimal("0"),
                            choiceList = LearnerChoice(listOf(1))
                        )
                    ),
                    ResponseData(
                        listOf(2),
                        100,
                        true
                    )
                            to listOf(
                        TeacherExplanationData(
                            responseId = Random.nextLong(),
                            "explication de l'enseignant",
                            "Franck Sil (@fsil)",
                            3,
                            3,
                            BigDecimal("2.75"),
                            confidenceDegree = ConfidenceDegree.CONFIDENT,
                            score = BigDecimal("0"),
                            choiceList = LearnerChoice(listOf(2)),
                        ),
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 3",
                            "Wiliam Shakespeare (@Wsha)",
                            1,
                            1,
                            BigDecimal("5"),
                            confidenceDegree = ConfidenceDegree.NOT_REALLY_CONFIDENT,
                            score = BigDecimal("100"),
                            choiceList = LearnerChoice(listOf(2))
                        ),
                        ExplanationData(
                            responseId = Random.nextLong(),
                            "explication 4",
                            "Averell Collignon (@Acol)",
                            3,
                            3,
                            BigDecimal("1"),
                            confidenceDegree = ConfidenceDegree.TOTALLY_CONFIDENT,
                            score = BigDecimal("100"),
                            choiceList = LearnerChoice(listOf(2))
                        )
                    )
                )
            )
        )
    ),
    ResultsSituation(
        description = "14. Sequence running, hasChoices, has results, only teacherExplanation",
        resultsModel = ChoiceResultsModel(
            sequenceIsStopped = false,
            sequenceId = 14,
            responseDistributionChartModel = ResponseDistributionChartModel(
                interactionId = 14,
                choiceSpecification = ChoiceSpecificationData(
                    2,
                    listOf(2)
                ),
                results = ResponsesDistribution(
                    ResponsesDistributionOnAttempt(1, arrayOf(0, 1), 0)
                ).toLegacyFormat()
            ),
            confidenceDistributionChartModel = ConfidenceDistributionChartModel(
                interactionId = 14,
                choiceSpecification = ChoiceSpecificationData(
                    2,
                    listOf(2)
                ),
                results = ConfidenceDistribution(
                    listOf(
                        ConfidenceDistributionOnResponse(1, arrayOf(0, 0, 0, 0), 0),
                        ConfidenceDistributionOnResponse(1, arrayOf(0, 0, 1, 0), 0)
                    )
                ).toJSON()
            ),
            explanationViewerModel = ChoiceExplanationViewerModel(
                explanationsByResponse = mapOf(
                    ResponseData(
                        listOf(1),
                        0,
                        false
                    )
                            to listOf(
                    ),
                    ResponseData(
                        listOf(2),
                        100,
                        true
                    )
                            to listOf(
                        TeacherExplanationData(
                            responseId = Random.nextLong(),
                            "explication de l'enseignant",
                            "Franck Sil (@fsil)",
                            confidenceDegree = ConfidenceDegree.CONFIDENT,
                            score = BigDecimal("100")
                        )
                    )
                )
            )
        )
    ),
)
