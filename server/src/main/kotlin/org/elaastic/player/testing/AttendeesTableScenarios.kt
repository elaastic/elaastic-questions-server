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

import org.elaastic.player.dashboard.DashboardPhaseState
import org.elaastic.player.dashboard.LearnerMonitoringModel
import org.elaastic.player.dashboard.LearnerStateOnPhase
import org.elaastic.player.dashboard.SequenceMonitoringModel
import org.elaastic.sequence.ExecutionContext

internal data class TableAttendeesSituation(
    val description: String,
    val learnersMonitoringModel: SequenceMonitoringModel,
)

internal fun attendeesTableScenarios(): List<TableAttendeesSituation> = listOf(
    TableAttendeesSituation(
        "Phase 1 in progress with two students and one have finished",
        responsePhaseInProgress()
    ),
    TableAttendeesSituation(
        "Nothing is started",
        sequenceNotStarted()
    ),
    TableAttendeesSituation(
        "Remote sequence",
        remoteSequence()
    ),
    TableAttendeesSituation(
        "Phase 1 stopped and phase 2 in progress with two students with one student who hasn't submitted his " +
                "response",
        evaluationPhaseInProgress()
    ),
    TableAttendeesSituation(
        "Result phase started",
        resultsPhaseWithSixLearners()
    ),
    TableAttendeesSituation(
        "Test situation",
        resultsPhaseWithFourLearners()
    ),
)

private fun responsePhaseInProgress(): SequenceMonitoringModel {
    val learnersMonitoringModel: SequenceMonitoringModel = SequenceMonitoringModel(
        ExecutionContext.FaceToFace,
        DashboardPhaseState.IN_PROGRESS,
        DashboardPhaseState.NOT_STARTED,
        mutableListOf()
    )
    val learners = mutableListOf(
        LearnerMonitoringModel(
            1,
            "B - I've submitted my answer",
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            learnersMonitoringModel
        ),
        LearnerMonitoringModel(
            1,
            "A - John Doe",
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            learnersMonitoringModel
        ),
        LearnerMonitoringModel(
            3,
            "I didn't answer yet",
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            learnersMonitoringModel
        ),
    )
    learnersMonitoringModel.setLearners(learners)
    return learnersMonitoringModel
}

private fun sequenceNotStarted(): SequenceMonitoringModel {
    val learnersMonitoringModel: SequenceMonitoringModel = SequenceMonitoringModel(
        ExecutionContext.FaceToFace,
        DashboardPhaseState.NOT_STARTED,
        DashboardPhaseState.NOT_STARTED,
        mutableListOf()
    )
    val learners = mutableListOf(
        LearnerMonitoringModel(
            1,
            "The sequence is not started",
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            learnersMonitoringModel
        ),
    )
    learnersMonitoringModel.setLearners(learners)
    return learnersMonitoringModel
}

private fun remoteSequence(): SequenceMonitoringModel {
    val learnersMonitoringModel: SequenceMonitoringModel = SequenceMonitoringModel(
        ExecutionContext.Distance,
        DashboardPhaseState.IN_PROGRESS,
        DashboardPhaseState.IN_PROGRESS,
        mutableListOf()
    )
    val learners = mutableListOf(
        LearnerMonitoringModel(
            4,
            "B - I've finished this sequence",
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            learnersMonitoringModel
        ),
        LearnerMonitoringModel(
            5,
            "A - I've finished this sequence",
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            learnersMonitoringModel
        ),
        LearnerMonitoringModel(
            3,
            "C - I've submitted my response and my evaluation",
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            learnersMonitoringModel
        ),
        LearnerMonitoringModel(
            2,
            "D - I've submitted my response",
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            learnersMonitoringModel
        ),
        LearnerMonitoringModel(
            1,
            "B - I didn't start",
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            learnersMonitoringModel
        ),
    )

    learnersMonitoringModel.setLearners(learners)

    return learnersMonitoringModel
}

private fun evaluationPhaseInProgress(): SequenceMonitoringModel {
    val learnersMonitoringModel: SequenceMonitoringModel = SequenceMonitoringModel(
        ExecutionContext.FaceToFace,
        DashboardPhaseState.STOPPED,
        DashboardPhaseState.IN_PROGRESS,
        mutableListOf()
    )
    val learners = mutableListOf(
        LearnerMonitoringModel(
            1,
            "I've submitted my answer",
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            sequenceMonitoringModel = learnersMonitoringModel
        ),
        LearnerMonitoringModel(
            2,
            "B - I've not submitted my answer",
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            sequenceMonitoringModel = learnersMonitoringModel
        ),
        LearnerMonitoringModel(
            5,
            "A - I've not submitted my answer",
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            sequenceMonitoringModel = learnersMonitoringModel
        ),
        LearnerMonitoringModel(
            3,
            "I've finished both",
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            sequenceMonitoringModel = learnersMonitoringModel
        ),
        LearnerMonitoringModel(
            4,
            "B - I've didn't submit but i've evaluate",
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            sequenceMonitoringModel = learnersMonitoringModel
        ),
        LearnerMonitoringModel(
            6,
            "A - I've didn't submit but i've evaluate",
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            sequenceMonitoringModel = learnersMonitoringModel
        ),
    )

    learnersMonitoringModel.setLearners(learners)

    return learnersMonitoringModel
}

private fun resultsPhaseWithSixLearners(): SequenceMonitoringModel {
    val learnersMonitoringModel: SequenceMonitoringModel = SequenceMonitoringModel(
        ExecutionContext.FaceToFace,
        DashboardPhaseState.STOPPED,
        DashboardPhaseState.STOPPED,
        mutableListOf()
    )

    val learners = mutableListOf(
        LearnerMonitoringModel(
            1,
            "Alice",
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            learnersMonitoringModel
        ),
        LearnerMonitoringModel(
            3,
            "Jean",
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            learnersMonitoringModel
        ),
        LearnerMonitoringModel(
            3,
            "Ines",
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            learnersMonitoringModel
        ),
        LearnerMonitoringModel(
            4,
            "Pierre",
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            learnersMonitoringModel
        ),
        LearnerMonitoringModel(
            4,
            "Marc",
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            learnersMonitoringModel
        ),
        LearnerMonitoringModel(
            2,
            "Bob",
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            learnersMonitoringModel
        ),
    )

    learnersMonitoringModel.setLearners(learners)

    return learnersMonitoringModel
}

private fun resultsPhaseWithFourLearners(): SequenceMonitoringModel {
    val sequenceMonitoringModel: SequenceMonitoringModel = SequenceMonitoringModel(
        ExecutionContext.FaceToFace,
        DashboardPhaseState.STOPPED,
        DashboardPhaseState.STOPPED,
        mutableListOf()
    )

    val learners = mutableListOf(
        LearnerMonitoringModel(
            1,
            "Bob",
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            sequenceMonitoringModel
        ),
        LearnerMonitoringModel(
            3,
            "Albert",
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            sequenceMonitoringModel
        ),
        LearnerMonitoringModel(
            3,
            "Charlie",
            LearnerStateOnPhase.ACTIVITY_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            sequenceMonitoringModel
        ),
        LearnerMonitoringModel(
            4,
            "Pierre",
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            LearnerStateOnPhase.ACTIVITY_NOT_TERMINATED,
            sequenceMonitoringModel
        ),
    )
    sequenceMonitoringModel.setLearners(learners)
    return sequenceMonitoringModel
}
