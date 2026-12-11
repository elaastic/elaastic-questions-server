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

package org.elaastic.activity.evaluation.peergrading

import org.elaastic.activity.response.Response
import org.elaastic.moderation.ReportCandidateRepository
import org.elaastic.sequence.interaction.Interaction
import org.elaastic.user.User
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Slice
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query


interface PeerGradingRepository : JpaRepository<PeerGrading, Long>, ReportCandidateRepository {
    fun findByGraderAndResponse(grader: User, response: Response): PeerGrading?

    fun findAllByResponseIn(response: List<Response>): List<PeerGrading>

    fun findAllByResponseAndHiddenByTeacherFalseAndRemovedByTeacherFalseOrderByIdAsc(response: Response): List<PeerGrading>

    fun findAllByResponseAndRemovedByTeacherFalseOrderByIdAsc(response: Response): List<PeerGrading>

    @Query(
        """
        select grading from PeerGrading grading
        where grading.response = :response
          and grading.removedByTeacher = false
          and (:includeHidden = true or grading.hiddenByTeacher = false)
          and (:includeLikert = true or grading.type = org.elaastic.activity.evaluation.peergrading.PeerGradingType.DRAXO)
        order by grading.id
        """
    )
    fun findReceivedEvaluations(
        response: Response,
        includeHidden: Boolean,
        includeLikert: Boolean,
        pageable: Pageable,
    ): Slice<PeerGrading>

    fun findAllByResponseAndType(response: Response, type: PeerGradingType): List<PeerGrading>

    @Query(
        """
        select grading
        from PeerGrading grading
        where grading.response.interaction = :interaction
          and grading.removedByTeacher = :removed
          and grading.reportReasons is not null
          and (:grader is null or grading.grader = :grader)
        order by grading.id
        """
    )
    fun findReported(interaction: Interaction, removed: Boolean, grader: User?): List<PeerGrading>
}
