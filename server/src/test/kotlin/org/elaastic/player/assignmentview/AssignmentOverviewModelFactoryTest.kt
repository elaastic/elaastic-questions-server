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

package org.elaastic.player.assignmentview

import org.elaastic.assignment.Assignment
import org.elaastic.material.instructional.question.QuestionType
import org.elaastic.material.instructional.statement.Statement
import org.elaastic.player.assignmentview.AssignmentOverviewModelFactory.chartIcon
import org.elaastic.player.assignmentview.AssignmentOverviewModelFactory.commentIcon
import org.elaastic.player.assignmentview.AssignmentOverviewModelFactory.commentsIcon
import org.elaastic.player.assignmentview.AssignmentOverviewModelFactory.lockIcon
import org.elaastic.player.assignmentview.AssignmentOverviewModelFactory.minusIcon
import org.elaastic.player.assignmentview.AssignmentOverviewModelFactoryTest.PublicationStatus.NOT_PUBLISHED
import org.elaastic.player.assignmentview.AssignmentOverviewModelFactoryTest.PublicationStatus.PUBLISHED
import org.elaastic.player.assignmentview.AssignmentOverviewModelFactoryTest.Role.LEARNER
import org.elaastic.player.assignmentview.AssignmentOverviewModelFactoryTest.Role.TEACHER
import org.elaastic.sequence.ExecutionContext
import org.elaastic.sequence.Sequence
import org.elaastic.sequence.State
import org.elaastic.sequence.interaction.Interaction
import org.elaastic.sequence.interaction.InteractionType
import org.elaastic.user.User
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

class AssignmentOverviewModelFactoryTest {

    private enum class Role { LEARNER, TEACHER }

    private enum class PublicationStatus { NOT_PUBLISHED, PUBLISHED }

    /** Associate each interaction (and the lack of interaction) to an icon */
    private val interactionIcons = mapOf(
        null to minusIcon,
        InteractionType.ResponseSubmission to commentIcon,
        InteractionType.Evaluation to commentsIcon,
        InteractionType.Read to chartIcon
    )

    @TestFactory
    fun `stopped sequences show the publication status`() = ExecutionContext.values().flatMap { context ->
        Role.values().flatMap { role ->
            interactionIcons.keys.flatMap { interaction ->
                listOf(
                    iconsTest(role, context, State.afterStop, NOT_PUBLISHED, interaction, lockIcon),
                    iconsTest(role, context, State.afterStop, PUBLISHED, interaction, chartIcon)
                )
            }
        }
    }

    @TestFactory
    fun `learners see the active interaction`() = ExecutionContext.values().flatMap { context ->
        listOf(State.beforeStart, State.show).flatMap { state ->
            PublicationStatus.values().flatMap { publicationStatus ->
                interactionIcons.map { (interaction, icon) ->
                    iconsTest(LEARNER, context, state, publicationStatus, interaction, icon)
                }
            }
        }
    }

    @TestFactory
    fun `face-to-face teachers see the active interaction`() =
        listOf(State.beforeStart, State.show).flatMap { state ->
            PublicationStatus.values().flatMap { publicationStatus ->
                interactionIcons.map { (interaction, icon) ->
                    iconsTest(TEACHER, ExecutionContext.FaceToFace, state, publicationStatus, interaction, icon)
                }
            }
        }

    @TestFactory
    fun `distance and blended teachers see the phases available for the sequence`() =
        listOf(ExecutionContext.Distance, ExecutionContext.Blended).flatMap { context ->
            interactionIcons.keys.flatMap { interaction ->
                listOf(
                    iconsTest(TEACHER, context, State.beforeStart, NOT_PUBLISHED, interaction, minusIcon),
                    iconsTest(TEACHER, context, State.beforeStart, PUBLISHED, interaction, minusIcon),
                    iconsTest(TEACHER, context, State.show, NOT_PUBLISHED, interaction, commentIcon, commentsIcon),
                    iconsTest(TEACHER, context, State.show, PUBLISHED, interaction, commentIcon, commentsIcon, chartIcon)
                )
            }
        }

    /** Check the icons are expected given the provided situation */
    private fun iconsTest(
        role: Role,
        context: ExecutionContext,
        state: State,
        publicationStatus: PublicationStatus,
        interactionType: InteractionType?,
        vararg expectedIcons: AssignmentOverviewModel.PhaseIcon
    ) = dynamicTest("role=$role, context=$context, state=$state, publicationStatus=$publicationStatus, interaction=$interactionType") {
        val owner = User("First", "Last", "teacher", "password")
        val sequence = Sequence(
            owner = owner,
            statement = Statement(owner, "Question", "Content", questionType = QuestionType.OpenEnded),
            executionContext = context,
            state = state,
            resultsArePublished = publicationStatus == PUBLISHED
        )
        val interaction = interactionType?.let {
            Interaction(interactionType = it, sequence = sequence, owner = owner, rank = 1)
        }

        assertEquals(expectedIcons.toList(), AssignmentOverviewModelFactory.resolveIcons(role == TEACHER, sequence, interaction))
    }

    @Test
    fun `buildOnSequence includes the active phase icon`() {
        val owner = User("First", "Last", "teacher", "password")
        val assignment = Assignment(
            title = "Assignment",
            owner = owner,
            audience = "Class"
        ).apply { id = 1L }
        val sequence = Sequence(
            owner = owner,
            assignment = assignment,
            statement = Statement(owner, "Question", "Content", questionType = QuestionType.OpenEnded),
            state = State.show
        ).apply { id = 2L }
        assignment.sequences.add(sequence)
        val interaction = Interaction(
            interactionType = InteractionType.Evaluation,
            sequence = sequence,
            owner = owner,
            rank = 1
        )

        val overview = AssignmentOverviewModelFactory.buildOnSequence(false, assignment, 1, interaction, sequence)

        assertEquals(listOf(commentsIcon), overview.sequences.single().icons)
    }
}
