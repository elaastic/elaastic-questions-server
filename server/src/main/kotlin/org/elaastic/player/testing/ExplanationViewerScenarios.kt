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
import org.elaastic.player.explanations.ExplanationViewerModel
import java.math.BigDecimal

class ExplanationViewerSituation(
    val description: String,
    val sequenceId: Long,
    val explanationViewerModel: ExplanationViewerModel
)

internal fun explanationViewerScenarios(): Array<ExplanationViewerSituation> =
    with(ExplanationViewerCmd) {
        arrayOf(
            choiceQuestionSituation {
                sequenceId = 1
                description = "1. Question à choix, cas général"
                explanationsByResponse {
                    response(listOf(1), 100, true) {
                        explanation {
                            nbEvaluations = 1
                            meanGrade = BigDecimal(3)
                            confidenceDegree = ConfidenceDegree.TOTALLY_CONFIDENT
                            author = "Joe Walson (@Jwal)"
                            content = "Explication B"
                        }
                        explanation {
                            nbEvaluations = 4
                            meanGrade = BigDecimal(5)
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL
                            author = "Bob Hart (@Bhar)"
                            content = "Explication C"
                        }
                        explanation {
                            nbEvaluations = 0
                            author = "Arthur Rodriguez (@Arod)"
                            confidenceDegree = ConfidenceDegree.NOT_REALLY_CONFIDENT
                            content = "Explication D"
                        }
                    }
                    response(listOf(2), 0, false) {
                        explanation {
                            nbEvaluations = 2
                            meanGrade = BigDecimal("1.33")
                            author = "Bill Gates (@Bgat)"
                            confidenceDegree = ConfidenceDegree.CONFIDENT
                            content = "Explication A"
                        }
                    }
                }
            },
            choiceQuestionSituation {
                sequenceId = 2
                description = "2. Aucune explication fournie"
                explanationsByResponse {
                    response(listOf(1), 100, true) {}
                    response(listOf(2), 0, false) {}
                }
            },
            choiceQuestionSituation {
                sequenceId = 3
                description = "3. Uniquement 2 explications correctes"
                explanationsByResponse {
                    response(listOf(1), 100, true) {
                        explanation {
                            nbEvaluations = 1
                            meanGrade = BigDecimal(3)
                            author = "Joe Walson (@Jwal)"
                            confidenceDegree = ConfidenceDegree.CONFIDENT
                            content = "Explication B"
                        }
                        explanation {
                            nbEvaluations = 4
                            meanGrade = BigDecimal(5)
                            author = "Bob Hart (@Bhar)"
                            confidenceDegree = ConfidenceDegree.TOTALLY_CONFIDENT
                            content = "Explication C"
                        }
                    }
                }
            },
            choiceQuestionSituation {
                sequenceId = 4
                description = "4. Seulement des explications incorrectes"
                explanationsByResponse {
                    response(listOf(1), 100, true) {}
                    response(listOf(2), 0, false) {
                        explanation {
                            nbEvaluations = 1
                            meanGrade = BigDecimal(3)
                            author = "Joe Walson (@Jwal)"
                            confidenceDegree = ConfidenceDegree.NOT_REALLY_CONFIDENT
                            content = "Explication B"
                        }
                        explanation {
                            nbEvaluations = 4
                            meanGrade = BigDecimal(5)
                            author = "Bob Hart (@Bhar)"
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL
                            content = "Explication C"
                        }
                    }
                }
            },
            openQuestionSituation {
                sequenceId = 5
                description = "5. Plusieurs explications pour une question ouverte"
                explanations {
                    explanation {
                        nbEvaluations = 2
                        meanGrade = BigDecimal("1.33")
                        author = "Bill Gates (@Bgat)"
                        confidenceDegree = ConfidenceDegree.CONFIDENT
                        content = "Explication A"
                    }
                    explanation {
                        nbEvaluations = 1
                        meanGrade = BigDecimal(3)
                        author = "Joe Walson (@Jwal)"
                        confidenceDegree = ConfidenceDegree.TOTALLY_CONFIDENT
                        content = "Explication B"
                    }
                    explanation {
                        nbEvaluations = 4
                        meanGrade = BigDecimal(5)
                        author = "Bob Hart (@Bhar)"
                        confidenceDegree = ConfidenceDegree.CONFIDENT
                        content = "Explication C"
                    }
                    explanation {
                        nbEvaluations = 0
                        author = "Arthur Rodriguez (@Arod)"
                        confidenceDegree = ConfidenceDegree.TOTALLY_CONFIDENT
                        content = "Explication D"
                    }
                }
            },
            choiceQuestionSituation {
                sequenceId = 6
                description = "6. Question à choix multiples"
                explanationsByResponse {
                    response(listOf(1, 3), 100, true) {
                        explanation {
                            nbEvaluations = 1
                            meanGrade = BigDecimal(3)
                            author = "Joe Walson (@Jwal)"
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL
                            content = "Explication B"
                        }
                        explanation {
                            nbEvaluations = 4
                            meanGrade = BigDecimal(5)
                            author = "Bob Hart (@Bhar)"
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL
                            content = "Explication C"
                        }
                        explanation {
                            nbEvaluations = 0
                            author = "Arthur Rodriguez (@Arod)"
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL
                            content = "Explication D"
                        }
                    }
                    response(listOf(1, 2), 30, false) {
                        explanation {
                            nbEvaluations = 2
                            meanGrade = BigDecimal("1.33")
                            author = "Bill Gates (@Bgat)"
                            confidenceDegree = ConfidenceDegree.NOT_REALLY_CONFIDENT
                            content = "Explication A"
                        }
                    }
                    response(listOf(3), 0, false) {
                        explanation {
                            nbEvaluations = 2
                            meanGrade = BigDecimal("1.33")
                            author = "Bill Gates (@Bgat)"
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL
                            content = "Explication E"
                        }
                        explanation {
                            nbEvaluations = 0
                            meanGrade = null
                            author = "Bill Gates (@Bgat)"
                            confidenceDegree = ConfidenceDegree.TOTALLY_CONFIDENT
                            content = "Explication F"
                        }
                        explanation {
                            nbEvaluations = 1
                            meanGrade = BigDecimal(5)
                            author = "Bill Gates (@Bgat)"
                            confidenceDegree = ConfidenceDegree.CONFIDENT
                            content = "Explication G"
                        }
                        explanation {
                            nbEvaluations = 4
                            meanGrade = BigDecimal(2)
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL
                            author = "Bill Gates (@Bgat)"
                            content = "Explication H"
                        }
                    }
                }
            },
            choiceQuestionSituation {
                sequenceId = 7
                description = "7. Uniquement l'explication de l'enseignant, pour une question a choix multiples"
                explanationsByResponse {
                    response(listOf(1), 100, true) {
                        explanation {
                            author = "Franck Sil (@fsil)"
                            confidenceDegree = ConfidenceDegree.CONFIDENT
                            content = "Explication de l'enseignant"
                            fromTeacher = true
                        }
                    }
                }
            },
            choiceQuestionSituation {
                sequenceId = 8
                description =
                    "8. Plusieurs explications et explication de l'enseignant, pour une question a choix multiples"
                explanationsByResponse {
                    response(listOf(1, 3), 100, true) {
                        explanation {
                            nbEvaluations = 3
                            meanGrade = BigDecimal("3.25")
                            author = "Franck Sil (@fsil)"
                            confidenceDegree = ConfidenceDegree.CONFIDENT
                            content = "Explication de l'enseignant"
                            fromTeacher = true
                        }
                        explanation {
                            nbEvaluations = 1
                            meanGrade = BigDecimal(3)
                            author = "Joe Walson (@Jwal)"
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL
                            content = "Explication B"
                        }
                        explanation {
                            nbEvaluations = 4
                            meanGrade = BigDecimal(5)
                            author = "Bob Hart (@Bhar)"
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL
                            content = "Explication C"
                        }
                        explanation {
                            nbEvaluations = 0
                            author = "Arthur Rodriguez (@Arod)"
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL
                            content = "Explication D"
                        }
                    }
                    response(listOf(1, 2), 30, false) {
                        explanation {
                            nbEvaluations = 2
                            meanGrade = BigDecimal("1.33")
                            author = "Bill Gates (@Bgat)"
                            confidenceDegree = ConfidenceDegree.NOT_REALLY_CONFIDENT
                            content = "Explication A"
                        }
                    }
                    response(listOf(3), 0, false) {
                        explanation {
                            nbEvaluations = 2
                            meanGrade = BigDecimal("1.33")
                            author = "Bill Gates (@Bgat)"
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL
                            content = "Explication E"
                        }
                        explanation {
                            nbEvaluations = 0
                            meanGrade = null
                            author = "Bill Gates (@Bgat)"
                            confidenceDegree = ConfidenceDegree.TOTALLY_CONFIDENT
                            content = "Explication F"
                        }
                        explanation {
                            nbEvaluations = 1
                            meanGrade = BigDecimal(5)
                            author = "Bill Gates (@Bgat)"
                            confidenceDegree = ConfidenceDegree.CONFIDENT
                            content = "Explication G"
                        }
                        explanation {
                            nbEvaluations = 4
                            meanGrade = BigDecimal(2)
                            confidenceDegree = ConfidenceDegree.NOT_CONFIDENT_AT_ALL
                            author = "Bill Gates (@Bgat)"
                            content = "Explication H"
                        }
                    }
                }
            },
        )
    }
