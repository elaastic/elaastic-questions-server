package org.elaastic.sequence

import org.elaastic.sequence.SequenceGenerator.SequenceInfoSetup
import org.elaastic.sequence.interaction.InteractionType
import org.elaastic.user.User
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

internal class SequenceGeneratorTest {

    @Test
    fun `generates each sequence configuration once per execution context`() {
        val user = User("Test", "Teacher", "test_teacher", null)

        val actualByContext = SequenceGenerator.generateAllTypes(user).groupBy { it.executionContext }

        assertEquals(ExecutionContext.entries.toSet(), actualByContext.keys)
        for ((context, sequences) in actualByContext) {
            val expected = buildSet {
                add(SequenceInfoSetup(context, State.beforeStart))
                add(SequenceInfoSetup(context, State.afterStop))

                for (state in State.entries) {
                    for (type in InteractionType.entries) {
                        add(SequenceInfoSetup(context, State.show, interactionType = type, interactionState = state))
                    }
                    add(SequenceInfoSetup(context, State.show, true, InteractionType.Read, state))
                }
            }

            val actual = sequences.groupingBy { sequence ->
                SequenceInfoSetup(
                    executionContext = sequence.executionContext,
                    sequenceState = sequence.state,
                    resultsArePublished = sequence.resultsArePublished,
                    interactionType = sequence.activeInteraction?.interactionType,
                    interactionState = sequence.activeInteraction?.state
                )
            }.eachCount()

            assertEquals(expected.associateWith { 1 }, actual, "Configurations for $context")
        }
    }
}
