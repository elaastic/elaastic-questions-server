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

import org.elaastic.activity.evaluation.peergrading.draxo.DraxoEvaluation
import org.elaastic.activity.evaluation.peergrading.draxo.DraxoGrading
import org.elaastic.activity.evaluation.peergrading.draxo.criteria.Criteria
import org.elaastic.activity.evaluation.peergrading.draxo.option.OptionId
import org.elaastic.activity.response.ConfidenceDegree
import org.elaastic.activity.results.ResponsesDistribution
import org.elaastic.activity.results.ResponsesDistributionOnAttempt
import org.elaastic.ai.evaluation.chatgpt.ChatGptEvaluationStatus
import org.elaastic.common.abtesting.ElaasticFeatures
import org.elaastic.common.web.MessageBuilder
import org.elaastic.material.instructional.question.ChoiceItem
import org.elaastic.material.instructional.question.ExclusiveChoiceSpecification
import org.elaastic.material.instructional.question.MultipleChoiceSpecification
import org.elaastic.material.instructional.question.QuestionType
import org.elaastic.material.instructional.question.legacy.LearnerChoice
import org.elaastic.player.chart.response.ChoiceSpecificationData
import org.elaastic.player.chart.response.ResponseDistributionChartModel
import org.elaastic.player.command.CommandModel
import org.elaastic.player.command.CommandModelFactory
import org.elaastic.player.evaluation.EvaluationModel
import org.elaastic.player.evaluation.chatgpt.ChatGptEvaluationModel
import org.elaastic.player.evaluation.draxo.DraxoEvaluationModel
import org.elaastic.player.explanations.ExplanationData
import org.elaastic.player.results.learner.LearnerExclusiveChoiceResults
import org.elaastic.player.results.learner.LearnerMultipleChoiceResults
import org.elaastic.player.results.learner.LearnerOpenResults
import org.elaastic.player.results.learner.LearnerResultsModel
import org.elaastic.player.sequence.status.SequenceInfoModel
import org.elaastic.player.sequence.status.SequenceInfoResolver
import org.elaastic.player.statement.StatementInfo
import org.elaastic.player.statement.StatementPanelModel
import org.elaastic.player.steps.SequenceStatistics
import org.elaastic.player.steps.StepsModel
import org.elaastic.player.testing.attendeesTableScenarios
import org.elaastic.player.testing.explanationViewerScenarios
import org.elaastic.player.testing.recommendationScenarios
import org.elaastic.player.testing.resultsScenarios
import org.elaastic.sequence.Sequence
import org.elaastic.sequence.SequenceGenerator
import org.elaastic.sequence.State
import org.elaastic.sequence.config.ResponseSubmissionSpecification
import org.elaastic.sequence.phase.evaluation.all_at_once.AllAtOnceLearnerEvaluationPhase
import org.elaastic.sequence.phase.evaluation.all_at_once.AllAtOnceLearnerEvaluationPhaseViewModel
import org.elaastic.sequence.phase.evaluation.draxo.DraxoLearnerEvaluationPhase
import org.elaastic.sequence.phase.evaluation.draxo.DraxoLearnerEvaluationPhaseViewModel
import org.elaastic.sequence.phase.response.LearnerResponseFormViewModel
import org.elaastic.sequence.phase.response.LearnerResponsePhaseViewModel
import org.elaastic.user.PrincipalUserResolver
import org.elaastic.user.User
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.ui.set
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.togglz.core.Feature
import org.togglz.core.manager.FeatureManager
import java.math.BigDecimal
import kotlin.random.Random

@Controller
@RequestMapping("/player/test")
@PreAuthorize("@featureManager.isActive(@featureResolver.getFeature('FUNCTIONAL_TESTING'))")
class ComponentTestingController(
    @Autowired
    val messageBuilder: MessageBuilder,

    @Autowired
    val featureManager: FeatureManager,
) {

    @GetMapping("/index", "/", "")
    fun index(
        authentication: Authentication,
        model: Model
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser
        model.addAttribute("user", user)

        return "player/test-index"
    }


    @GetMapping("/steps")
    fun testSteps(
        authentication: Authentication,
        model: Model,
        @RequestParam responseSubmissionState: StepsModel.PhaseState?,
        @RequestParam evaluationState: StepsModel.PhaseState?,
        @RequestParam readState: StepsModel.PhaseState?,
        @RequestParam showStatistics: Boolean?,
        @RequestParam studentsProvideExplanation: Boolean?
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser

        model.addAttribute("user", user)
        model.addAttribute(
            "stepsModel",
            StepsModel(
                responseSubmissionState = responseSubmissionState ?: StepsModel.PhaseState.COMPLETED,
                evaluationState = evaluationState ?: StepsModel.PhaseState.ACTIVE,
                readState = readState ?: StepsModel.PhaseState.DISABLED,
                showStatistics = showStatistics ?: false,
                studentsProvideExplanation = studentsProvideExplanation ?: true
            )
        )
        model.addAttribute("sequenceStatistics", SequenceStatistics(10, 8, 5))

        return "player/assignment/sequence/components/steps/test-steps"
    }

    @GetMapping("/explanation-viewer")
    fun testExplanationViewer(
        authentication: Authentication,
        model: Model
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser

        model.addAttribute("user", user)
        model.addAttribute("explanationViewerSituationArray", explanationViewerScenarios())

        return "player/assignment/sequence/components/explanation-viewer/test-explanation-viewer"
    }

    @GetMapping("/response-distribution-chart")
    fun testResponseDistributionChat(
        authentication: Authentication,
        model: Model
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser

        model.addAttribute("user", user)
        model.addAttribute(
            "responseDistributionChartSituations",
            listOf(
                ResponseDistributionChartSituation(
                    description = "1 seule tentative, 2 items, pas de sans réponse",
                    model = ResponseDistributionChartModel(
                        interactionId = 12,
                        choiceSpecification = ChoiceSpecificationData(
                            2,
                            listOf(1)
                        ),
                        results = ResponsesDistribution(
                            ResponsesDistributionOnAttempt(10, arrayOf(7, 3), 0)
                        ).toLegacyFormat()
                    )

                ),
                ResponseDistributionChartSituation(
                    description = "1 seule tentative, 4 items, avec sans réponse",
                    model = ResponseDistributionChartModel(
                        interactionId = 14,
                        choiceSpecification = ChoiceSpecificationData(
                            4,
                            listOf(3)
                        ),
                        results = ResponsesDistribution(
                            ResponsesDistributionOnAttempt(10, arrayOf(1, 0, 5, 2), 2)
                        ).toLegacyFormat()
                    )

                ),
                ResponseDistributionChartSituation(
                    description = "1 seule tentative, 10 items, avec sans réponse",
                    model = ResponseDistributionChartModel(
                        interactionId = 110,
                        choiceSpecification = ChoiceSpecificationData(
                            10,
                            listOf(7)
                        ),
                        results = ResponsesDistribution(
                            ResponsesDistributionOnAttempt(60, arrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10))
                        ).toLegacyFormat()
                    )

                ),
                ResponseDistributionChartSituation(
                    description = "2 tentatives, 2 items, pas de sans réponse",
                    model = ResponseDistributionChartModel(
                        interactionId = 22,
                        choiceSpecification = ChoiceSpecificationData(
                            2,
                            listOf(1)
                        ),
                        results = ResponsesDistribution(
                            ResponsesDistributionOnAttempt(10, arrayOf(7, 3)),
                            ResponsesDistributionOnAttempt(10, arrayOf(9, 1))
                        ).toLegacyFormat()
                    )

                ),
                ResponseDistributionChartSituation(
                    description = "2 tentatives, 4 items, avec sans réponse à la 1ère tentative",
                    model = ResponseDistributionChartModel(
                        interactionId = 241,
                        choiceSpecification = ChoiceSpecificationData(
                            4,
                            listOf(3)
                        ),
                        results = ResponsesDistribution(
                            ResponsesDistributionOnAttempt(10, arrayOf(1, 0, 5, 2), 2),
                            ResponsesDistributionOnAttempt(10, arrayOf(1, 2, 1, 0), 0)
                        ).toLegacyFormat()
                    )

                ),
                ResponseDistributionChartSituation(
                    description = "2 tentatives, 4 items, avec sans réponse à la 2ème tentative",
                    model = ResponseDistributionChartModel(
                        interactionId = 242,
                        choiceSpecification = ChoiceSpecificationData(
                            4,
                            listOf(3)
                        ),
                        results = ResponsesDistribution(
                            ResponsesDistributionOnAttempt(10, arrayOf(1, 2, 5, 2), 0),
                            ResponsesDistributionOnAttempt(10, arrayOf(1, 0, 1, 0), 2)
                        ).toLegacyFormat()
                    )

                ),
                ResponseDistributionChartSituation(
                    description = "2 tentatives, 4 items, avec sans réponse aux 2 tentatives",
                    model = ResponseDistributionChartModel(
                        interactionId = 243,
                        choiceSpecification = ChoiceSpecificationData(
                            4,
                            listOf(3)
                        ),
                        results = ResponsesDistribution(
                            ResponsesDistributionOnAttempt(10, arrayOf(1, 1, 5, 1), 2),
                            ResponsesDistributionOnAttempt(10, arrayOf(1, 0, 1, 0), 2)
                        ).toLegacyFormat()
                    )

                ),
                ResponseDistributionChartSituation(
                    description = "2 tentatives, 10 items, avec sans réponse",
                    model = ResponseDistributionChartModel(
                        interactionId = 210,
                        choiceSpecification = ChoiceSpecificationData(
                            10,
                            listOf(7)
                        ),
                        results = ResponsesDistribution(
                            ResponsesDistributionOnAttempt(60, arrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10), 5),
                            ResponsesDistributionOnAttempt(60, arrayOf(10, 9, 8, 7, 6, 5, 4, 3, 2, 1), 5)
                        ).toLegacyFormat()
                    )

                ),
                ResponseDistributionChartSituation(
                    description = "Choix multiples",
                    model = ResponseDistributionChartModel(
                        interactionId = 999,
                        choiceSpecification = ChoiceSpecificationData(
                            4,
                            listOf(1, 3)
                        ),
                        results = ResponsesDistribution(
                            ResponsesDistributionOnAttempt(4, arrayOf(2, 1, 1, 1), 2),
                            ResponsesDistributionOnAttempt(4, arrayOf(2, 1, 3, 1), 0)
                        ).toLegacyFormat()
                    )

                )
            )

        )

        return "player/assignment/sequence/components/response-distribution-chart/test-response-distribution-chart"
    }

    data class ResponseDistributionChartSituation(
        val description: String,
        val model: ResponseDistributionChartModel
    )

    @GetMapping("/statement")
    fun testStatement(
        authentication: Authentication,
        model: Model,
        @RequestParam panelClosed: Boolean?,
        @RequestParam hideQuestionType: Boolean?,
        @RequestParam hideStatement: Boolean?
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser

        model.addAttribute("user", user)
        model.addAttribute(
            "statementPanelModel",
            StatementPanelModel(
                panelClosed = panelClosed ?: false,
                hideQuestionType = hideQuestionType ?: false,
                hideStatement = hideStatement ?: false
            )
        )
        model.addAttribute(
            "statement",
            StatementInfo(
                "Énoncé de test",
                QuestionType.ExclusiveChoice,
                "Le <strong>contenu</strong> de cet énoncé de test."
            )
        )

        return "player/assignment/sequence/components/statement/test-statement"
    }

    @GetMapping("/my-results")
    fun testMyResults(
        authentication: Authentication,
        model: Model
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser
        model.addAttribute("user", user)

        model.addAttribute(
            "myResultsSituations",
            listOf(
                MyResultsSituation(
                    description = "Choix exclusif, incorrect puis correct, avec explications",
                    learnerResultsModel = LearnerExclusiveChoiceResults(
                        explanationFirstTry = ExplanationData(responseId = Random.nextLong(), content = "I was wrong"),
                        explanationSecondTry = ExplanationData(
                            responseId = Random.nextLong(),
                            content = "And I've changed my mind"
                        ),
                        choiceFirstTry = LearnerChoice(listOf(2)),
                        choiceSecondTry = LearnerChoice(listOf(1)),
                        scoreFirstTry = 0,
                        scoreSecondTry = 100,
                        expectedChoice = ExclusiveChoiceSpecification(
                            nbCandidateItem = 4,
                            expectedChoice = ChoiceItem(1, 1.0f)
                        )
                    )
                ),
                MyResultsSituation(
                    description = "Choix exclusif, incorrect puis correct, sans explications",
                    learnerResultsModel = LearnerExclusiveChoiceResults(
                        explanationFirstTry = null,
                        explanationSecondTry = null,
                        choiceFirstTry = LearnerChoice(listOf(2)),
                        choiceSecondTry = LearnerChoice(listOf(1)),
                        scoreFirstTry = 0,
                        scoreSecondTry = 100,
                        expectedChoice = ExclusiveChoiceSpecification(
                            nbCandidateItem = 4,
                            expectedChoice = ChoiceItem(1, 1.0f)
                        )
                    )
                ),
                MyResultsSituation(
                    description = "Choix exclusif, réponses identiques, sans explications",
                    learnerResultsModel = LearnerExclusiveChoiceResults(
                        explanationFirstTry = null,
                        explanationSecondTry = null,
                        choiceFirstTry = LearnerChoice(listOf(2)),
                        choiceSecondTry = LearnerChoice(listOf(2)),
                        scoreFirstTry = 0,
                        scoreSecondTry = 0,
                        expectedChoice = ExclusiveChoiceSpecification(
                            nbCandidateItem = 4,
                            expectedChoice = ChoiceItem(1, 1.0f)
                        )
                    )
                ),
                MyResultsSituation(
                    description = "Choix multiple, résultats qui s'améliorent, avec explications",
                    learnerResultsModel = LearnerMultipleChoiceResults(
                        explanationFirstTry = ExplanationData(responseId = Random.nextLong(), content = "so-so"),
                        explanationSecondTry = ExplanationData(
                            responseId = Random.nextLong(),
                            content = "a bit better"
                        ),
                        choiceFirstTry = LearnerChoice(listOf(2, 4)),
                        choiceSecondTry = LearnerChoice(listOf(2, 3, 4)),
                        scoreFirstTry = 0,
                        scoreSecondTry = 50,
                        expectedChoice = MultipleChoiceSpecification(
                            nbCandidateItem = 4,
                            expectedChoiceList = listOf(
                                ChoiceItem(2, 0.5f),
                                ChoiceItem(3, 0.5f)
                            )
                        )
                    )
                ),
                MyResultsSituation(
                    description = "Question ouverte - 2 explanations",
                    learnerResultsModel = LearnerOpenResults(
                        explanationFirstTry = ExplanationData(responseId = Random.nextLong(), content = "1st guess"),
                        explanationSecondTry = ExplanationData(responseId = Random.nextLong(), content = "2nd guess")
                    )
                ),
                MyResultsSituation(
                    description = "Question ouverte - 1 explanation only",
                    learnerResultsModel = LearnerOpenResults(
                        explanationFirstTry = ExplanationData(responseId = Random.nextLong(), content = "Only one"),
                        explanationSecondTry = null
                    )
                ),
                MyResultsSituation(
                    description = "Question ouverte - 2 identical explanations",
                    learnerResultsModel = LearnerOpenResults(
                        explanationFirstTry = ExplanationData(
                            responseId = Random.nextLong(),
                            content = "same explanation"
                        ),
                        explanationSecondTry = ExplanationData(
                            responseId = Random.nextLong(),
                            content = "same explanation"
                        )
                    )
                ),
                MyResultsSituation(
                    description = "Question ouverte - 2 identical explanations, second graded",
                    learnerResultsModel = LearnerOpenResults(
                        explanationFirstTry = ExplanationData(
                            responseId = Random.nextLong(),
                            content = "same explanation"
                        ),
                        explanationSecondTry = ExplanationData(
                            responseId = 456L,
                            content = "same explanation",
                            nbEvaluations = 2,
                            meanGrade = BigDecimal("3.5")
                        )
                    )
                ),
                MyResultsSituation(
                    description = "Question ouverte - only the second explanation",
                    learnerResultsModel = LearnerOpenResults(
                        explanationFirstTry = null,
                        explanationSecondTry = ExplanationData(responseId = Random.nextLong(), content = "Just the 2nd")
                    )
                ),
                MyResultsSituation(
                    description = "Question ouverte - no explanations",
                    learnerResultsModel = LearnerOpenResults(
                        explanationFirstTry = null,
                        explanationSecondTry = null
                    )
                )

            )
        )

        return "player/assignment/sequence/components/my-results/test-my-results"
    }

    data class MyResultsSituation(
        val description: String,
        val learnerResultsModel: LearnerResultsModel
    )

    @GetMapping("/results")
    fun testResults(
        authentication: Authentication,
        model: Model
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser

        model.addAttribute("user", user)

        model.addAttribute("resultsSituations", resultsScenarios())

        return "player/assignment/sequence/components/results/test-results"
    }

    @GetMapping("/recommendation")
    fun testRecommendation(
        authentication: Authentication,
        model: Model
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser

        model.addAttribute("user", user)

        model.addAttribute("recommendationSituations", recommendationScenarios(messageBuilder))

        return "/player/assignment/sequence/components/test-recommendation"
    }

    @GetMapping("/sequence-info")
    fun testSequenceInfo(
        authentication: Authentication,
        model: Model
    ): String {

        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser

        model.addAttribute("user", user)
        model.addAttribute(
            "sequenceInfoSituations",
            SequenceGenerator.generateAllTypes(user)
                .map {
                    SequenceInfoSituation(
                        describeSequence(it),
                        SequenceInfoResolver.resolve(true, it, messageBuilder)
                    )
                }
        )

        return "player/assignment/sequence/components/sequence-info/test-sequence-info"
    }

    data class SequenceInfoSituation(
        val description: String,
        val model: SequenceInfoModel
    )

    private fun describeSequence(sequence: Sequence): String =
        "sequenceState=${sequence.state}, " +
                "executionContext=${sequence.executionContext}, " +
                "resultsArePublished=${sequence.resultsArePublished}" +

                (sequence.activeInteraction?.let {
                    ", interaction=(${it.interactionType},${it.state} )"
                } ?: "")


    @GetMapping("/command")
    fun testCommand(
        authentication: Authentication,
        model: Model
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser

        model.addAttribute("user", user)
        model.addAttribute(
            "commandSituations",
            SequenceGenerator.generateAllTypes(user)
                .map {
                    CommandSituation(
                        describeSequence(it),
                        CommandModelFactory.build(user, it)
                    )
                }
        )

        return "player/assignment/sequence/components/command/test-command"
    }

    data class CommandSituation(
        val description: String,
        val model: CommandModel
    )

    @GetMapping("/response-phase")
    fun testResponsePhase(
        authentication: Authentication,
        model: Model
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser

        model.addAttribute("user", user)
        model.addAttribute(
            "responsePhaseModel",
            LearnerResponsePhaseViewModel(
                sequenceId = 622L,
                interactionId = 1731L,
                learnerPhaseState = State.show,
                responseSubmitted = false,
                responseFormModel = LearnerResponseFormViewModel(
                    interactionId = 1731L,
                    attempt = 1,
                    responseSubmissionSpecification = ResponseSubmissionSpecification(
                        studentsProvideExplanation = true,
                        studentsProvideConfidenceDegree = true
                    ),
                    hasChoices = true,
                    multipleChoice = true,
                    firstAttemptChoices = arrayOf(2),
                    firstAttemptExplanation = "Hello World",
                    firstAttemptConfidenceDegree = ConfidenceDegree.CONFIDENT,
                    nbItem = 3
                )

            )
        )

        return "player/assignment/sequence/phase/response/test-response-phase"
    }

    @GetMapping("/evaluation-phase/all-at-once")
    fun testEvaluationPhaseAllAtOnce(
        authentication: Authentication,
        model: Model
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser

        model.addAttribute("user", user)
        model.addAttribute("phaseTemplate", AllAtOnceLearnerEvaluationPhase.TEMPLATE)

        model.addAttribute(
            "evaluationPhaseViewModel",
            AllAtOnceLearnerEvaluationPhaseViewModel(
                sequenceId = 12,
                interactionId = 123,
                choices = true,
                userHasCompletedPhase2 = false,
                responsesToGrade = listOf(
                    org.elaastic.sequence.phase.evaluation.ResponseData(
                        id = 1,
                        choiceList = listOf(1),
                        explanation = "1st explanation"
                    ),
                    org.elaastic.sequence.phase.evaluation.ResponseData(
                        id = 2,
                        choiceList = listOf(2),
                        explanation = "2nd explanation"
                    )
                ),
                secondAttemptAllowed = true,
                secondAttemptAlreadySubmitted = false,
                responseFormModel = LearnerResponseFormViewModel(
                    interactionId = 1731L,
                    attempt = 2,
                    responseSubmissionSpecification = ResponseSubmissionSpecification(
                        studentsProvideExplanation = true,
                        studentsProvideConfidenceDegree = true
                    ),
                    hasChoices = true,
                    multipleChoice = true,
                    firstAttemptChoices = arrayOf(2),
                    firstAttemptExplanation = "Hello World",
                    firstAttemptConfidenceDegree = ConfidenceDegree.CONFIDENT,
                    nbItem = 3
                ),
                phaseState = State.show,
                userHasPerformedEvaluation = false
            )
        )

        return "player/assignment/sequence/phase/evaluation/test-evaluation-phase"
    }

    @GetMapping("/evaluation-phase/draxo")
    fun testEvaluationPhaseDraxo(
        authentication: Authentication,
        model: Model
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser

        model.addAttribute("user", user)
        model.addAttribute("phaseTemplate", DraxoLearnerEvaluationPhase.TEMPLATE)

        model.addAttribute(
            "evaluationPhaseViewModel",
            DraxoLearnerEvaluationPhaseViewModel(
                sequenceId = 12,
                interactionId = 123,
                choices = true,
                userHasCompletedPhase2 = false,
                nextResponseToGrade =
                org.elaastic.sequence.phase.evaluation.ResponseData(
                    id = 1,
                    choiceList = listOf(1),
                    explanation = "1st explanation"
                ),
                lastResponseToGrade = false,
                secondAttemptAllowed = true,
                secondAttemptAlreadySubmitted = false,
                responseFormModel = LearnerResponseFormViewModel(
                    interactionId = 1731L,
                    attempt = 2,
                    responseSubmissionSpecification = ResponseSubmissionSpecification(
                        studentsProvideExplanation = true,
                        studentsProvideConfidenceDegree = true
                    ),
                    hasChoices = true,
                    multipleChoice = true,
                    firstAttemptChoices = arrayOf(2),
                    firstAttemptExplanation = "Hello World",
                    firstAttemptConfidenceDegree = ConfidenceDegree.CONFIDENT,
                    nbItem = 3
                ),
                phaseState = State.show,
            )
        )

        return "player/assignment/sequence/phase/evaluation/test-evaluation-phase"
    }

    @GetMapping("/recommendations")
    fun testRecommendations(): ResponseEntity<String> {
        val recommendationIsActive = featureManager.isActive(Feature { ElaasticFeatures.RECOMMENDATIONS.name })

        return ResponseEntity.ok("Recommendation feature : ${if (recommendationIsActive) "active" else "Inactive"}")

    }

    @GetMapping("/evaluation-phase/draxo-form")
    fun testDraxoForm(
        authentication: Authentication,
        model: Model
    ): String {

        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser
        val draxoEvaluation = DraxoEvaluation()
            .addEvaluation(Criteria.D, OptionId.YES)
            .addEvaluation(Criteria.R, OptionId.NO, "Off-topic !")

        model.addAttribute("user", user)
        model.addAttribute("sequenceId", 123L)
        model.addAttribute("responseId", 456L)
        model.addAttribute("draxoEvaluation", draxoEvaluation)

        return "player/assignment/sequence/phase/evaluation/method/draxo/test-draxo-form"
    }

    @GetMapping("/evaluation-phase/draxo-show")
    fun testDraxoShow(
        authentication: Authentication,
        model: Model
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser
        val draxoEvaluation = DraxoEvaluation()
            .addEvaluation(Criteria.D, OptionId.YES)
            .addEvaluation(Criteria.R, OptionId.NO, "Off-topic !")

        model.addAttribute("user", user)
        model.addAttribute(
            "model",
            DraxoEvaluationModel(
                graderName = "Joe",
                graderNum = 1,
                score = DraxoGrading.computeGrade(draxoEvaluation),
                draxoEvaluation,

                )
        )

        return "player/assignment/sequence/phase/evaluation/method/draxo/test-draxo-show"
    }

    @GetMapping("/evaluation-phase/draxo-show-list")
    fun testDraxoShowList(
        authentication: Authentication,
        model: Model
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser
        val draxoEvaluationList =
            listOf(
                DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.NO, "I don't get it..."),

                DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.PARTIALLY, "I partially get it..."),

                DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.YES)
                    .addEvaluation(Criteria.R, OptionId.NO, "Off-topic !"),

                DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.YES)
                    .addEvaluation(Criteria.R, OptionId.PARTIALLY, "Partially off-topic..."),

                DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.YES)
                    .addEvaluation(Criteria.R, OptionId.DONT_KNOW),

                DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.YES)
                    .addEvaluation(Criteria.R, OptionId.YES)
                    .addEvaluation(Criteria.A, OptionId.NO, "I disagree"),

                DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.YES)
                    .addEvaluation(Criteria.R, OptionId.YES)
                    .addEvaluation(Criteria.A, OptionId.PARTIALLY, "I partially agree"),

                DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.YES)
                    .addEvaluation(Criteria.R, OptionId.YES)
                    .addEvaluation(Criteria.A, OptionId.NO_OPINION),

                DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.YES)
                    .addEvaluation(Criteria.R, OptionId.YES)
                    .addEvaluation(Criteria.A, OptionId.YES)
                    .addEvaluation(Criteria.X, OptionId.NO, "Man, it's incomplete"),

                DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.YES)
                    .addEvaluation(Criteria.R, OptionId.YES)
                    .addEvaluation(Criteria.A, OptionId.YES)
                    .addEvaluation(Criteria.X, OptionId.DONT_KNOW),

                DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.YES)
                    .addEvaluation(Criteria.R, OptionId.YES)
                    .addEvaluation(Criteria.A, OptionId.YES)
                    .addEvaluation(Criteria.X, OptionId.YES)
                    .addEvaluation(Criteria.O, OptionId.YES, "I know how to do better"),

                DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.YES)
                    .addEvaluation(Criteria.R, OptionId.YES)
                    .addEvaluation(Criteria.A, OptionId.YES)
                    .addEvaluation(Criteria.X, OptionId.YES)
                    .addEvaluation(Criteria.O, OptionId.YES, "I just have no idea"),

                DraxoEvaluation()
                    .addEvaluation(Criteria.D, OptionId.YES)
                    .addEvaluation(Criteria.R, OptionId.YES)
                    .addEvaluation(Criteria.A, OptionId.YES)
                    .addEvaluation(Criteria.X, OptionId.YES)
                    .addEvaluation(Criteria.O, OptionId.NO),
            )



        model.addAttribute("user", user)
        model.addAttribute(
            "evaluationModelList",
            draxoEvaluationList.mapIndexed() { i, draxoEvaluation ->
                EvaluationModel(
                    listOf(
                        DraxoEvaluationModel(
                            (i + 1).toString(),
                            (i + 1),
                            DraxoGrading.computeGrade(draxoEvaluation),
                            draxoEvaluation,
                            canReactOnPeerGrading = true,
                            canHidePeerGrading = true
                        )
                    ),
                    null,
                    false,
                    true
                )
            }
        )
        return "player/assignment/sequence/phase/evaluation/method/draxo/test-draxo-show-list"
    }

    @GetMapping("/chat-gpt-evaluation")
    fun testChatGptResponse(
        authentication: Authentication,
        model: Model
    ): String {

        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser

        model.addAttribute("user", user)
        model.addAttribute(
            "chatGptEvaluationSituations",
            listOf(
                ChatGptEvaluationSituations(
                    description = "Annotation with grade",
                    model = ChatGptEvaluationModel(
                        0,
                        "La réponse semble manquer de précision et de soutien factuel. Il est essentiel de fournir des arguments solides et étayés par des preuves tangibles afin de renforcer ta position. De plus, certaines de tes affirmations sont en contradiction avec les connaissances actuelles sur le sujet, ce qui peut entraîner une confusion pour les autres participants. Je t'encourage à approfondir tes recherches et à consulter des sources fiables pour obtenir des informations précises et actualisées.",
                        BigDecimal(3),
                        ChatGptEvaluationStatus.DONE.name,
                        0,
                        canHideGrading = true
                    )
                ),
                ChatGptEvaluationSituations(
                    description = "Annotation with grade Hidden",
                    model = ChatGptEvaluationModel(
                        10,
                        "La réponse semble manquer de précision et de soutien factuel. Il est essentiel de fournir des arguments solides et étayés par des preuves tangibles afin de renforcer ta position. De plus, certaines de tes affirmations sont en contradiction avec les connaissances actuelles sur le sujet, ce qui peut entraîner une confusion pour les autres participants. Je t'encourage à approfondir tes recherches et à consulter des sources fiables pour obtenir des informations précises et actualisées.",
                        BigDecimal(3),
                        ChatGptEvaluationStatus.DONE.name,
                        0,
                        hiddenByTeacher = true,
                        canHideGrading = true
                    )
                ),
                ChatGptEvaluationSituations(
                    description = "Only annotation",
                    model = ChatGptEvaluationModel(
                        1,
                        "La réponse semble manquer de précision et de soutien factuel. Il est essentiel de fournir des arguments solides et étayés par des preuves tangibles afin de renforcer ta position. De plus, certaines de tes affirmations sont en contradiction avec les connaissances actuelles sur le sujet, ce qui peut entraîner une confusion pour les autres participants. Je t'encourage à approfondir tes recherches et à consulter des sources fiables pour obtenir des informations précises et actualisées.",
                        null,
                        ChatGptEvaluationStatus.DONE.name,
                        0,
                        canHideGrading = true
                    )
                ),
                ChatGptEvaluationSituations(
                    description = "Not Found",
                    model = ChatGptEvaluationModel(
                        2,
                        null,
                        null,
                        null,
                        0,
                        canHideGrading = true
                    )
                ),
                ChatGptEvaluationSituations(
                    description = "In progress",
                    model = ChatGptEvaluationModel(
                        3,
                        null,
                        null,
                        ChatGptEvaluationStatus.PENDING.name,
                        0,
                        canHideGrading = true
                    )
                ),
                ChatGptEvaluationSituations(
                    description = "Error",
                    model = ChatGptEvaluationModel(
                        4,
                        null,
                        null,
                        ChatGptEvaluationStatus.ERROR.name,
                        0,
                        canHideGrading = true
                    )
                )
            )
        )

        return "player/assignment/sequence/components/chat-gpt-evaluation/test-chat-gpt-evaluation-viewer"
    }

    data class ChatGptEvaluationSituations(
        val description: String,
        val model: ChatGptEvaluationModel
    )

    @GetMapping("/explanation-details")
    fun testExplanationDetails(
        authentication: Authentication,
        model: Model
    ): String {

        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser

        model.addAttribute("user", user)
        model.addAttribute(
            "explanationDetailsSituations",
            listOf(
                ExplanationDetailsSituations(
                    description = "",
                    chatGptEvaluationModel = ChatGptEvaluationModel(
                        0,
                        "La réponse semble manquer de précision et de soutien factuel. Il est essentiel de fournir des arguments solides et étayés par des preuves tangibles afin de renforcer ta position. De plus, certaines de tes affirmations sont en contradiction avec les connaissances actuelles sur le sujet, ce qui peut entraîner une confusion pour les autres participants. Je t'encourage à approfondir tes recherches et à consulter des sources fiables pour obtenir des informations précises et actualisées.",
                        BigDecimal(3),
                        ChatGptEvaluationStatus.DONE.name,
                        0,
                    ),
                    learnerResultsModel = LearnerExclusiveChoiceResults(
                        explanationFirstTry = ExplanationData(responseId = Random.nextLong(), content = "I was wrong"),
                        explanationSecondTry = ExplanationData(
                            responseId = Random.nextLong(),
                            content = "And I've changed my mind"
                        ),
                        choiceFirstTry = LearnerChoice(listOf(2)),
                        choiceSecondTry = LearnerChoice(listOf(1)),
                        scoreFirstTry = 0,
                        scoreSecondTry = 100,
                        expectedChoice = ExclusiveChoiceSpecification(
                            nbCandidateItem = 4,
                            expectedChoice = ChoiceItem(1, 1.0f)
                        )
                    )
                )
            )
        )

        return "player/assignment/sequence/components/explanation-details/test-explanation-details"
    }

    data class ExplanationDetailsSituations(
        val description: String,
        val chatGptEvaluationModel: ChatGptEvaluationModel,
        val learnerResultsModel: LearnerResultsModel
    )


    @GetMapping("/dashboard/attendees-table")
    fun testDashboardAttendeesTable(
        authentication: Authentication,
        model: Model
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser

        model.addAttribute("user", user)
        model["situationList"] = attendeesTableScenarios()

        return "player/assignment/sequence/components/dashboard/test-attendees-table"
    }
}
