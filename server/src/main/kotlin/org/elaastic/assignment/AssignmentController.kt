/*
 * Elaastic - formative assessment system
 * Copyright (C) 2019-2026. University Toulouse 1 Capitole, University Toulouse 3 Paul Sabatier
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

package org.elaastic.assignment

import org.elaastic.user.PrincipalUserResolver

import org.elaastic.common.web.MessageBuilder
import org.elaastic.material.instructional.subject.Subject
import org.elaastic.material.instructional.subject.SubjectService
import org.elaastic.user.User
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.validation.BindingResult
import org.springframework.web.bind.annotation.*
import org.springframework.web.servlet.mvc.support.RedirectAttributes
import javax.transaction.Transactional
import javax.validation.Valid
import javax.validation.constraints.NotBlank
import javax.validation.constraints.NotNull

@Controller
@RequestMapping("/assignment")
@Transactional
class AssignmentController(
    val assignmentService: AssignmentService,
    val messageBuilder: MessageBuilder,
    val subjectService: SubjectService
) {
    @GetMapping("{id}/edit")
    fun edit(
        authentication: Authentication,
        model: Model,
        @PathVariable id: Long
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser

        assignmentService.get(user, id).let {
            model.addAttribute("user", user)
            model.addAttribute("assignment", it)
            model.addAttribute("subject", it.subject)
        }

        return "assignment/edit"
    }

    @PostMapping("{id}/update")
    fun update(
        authentication: Authentication,
        @Valid @ModelAttribute assignmentData: AssignmentData,
        result: BindingResult,
        model: Model,
        @PathVariable id: Long,
        redirectAttributes: RedirectAttributes
    ): String {

        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser
        val assignment: Assignment = assignmentService.get(id)

        return if (result.hasErrors()) {

            model.addAttribute("user", user)
            model.addAttribute("nbAssignments", assignment.subject!!.assignments.size)
            if (!model.containsAttribute("assignment")) {
                model.addAttribute(
                    "assignment",
                    AssignmentData(owner = user, subject = assignment.subject!!, readyForConsolidation = assignment.readyForConsolidation)
                )
            }
            "assignment/create"

        } else {
            assignmentService.get(user, id).let {
                it.updateFrom(assignmentData.toEntity())
                assignmentService.save(it)

                with(messageBuilder) {
                    success(
                        redirectAttributes,
                        message(
                            "assignment.updated.message",
                            message("assignment.label"),
                            it.title
                        )
                    )
                }
                redirectAttributes.addAttribute("activeTab", "assignments")
                "redirect:/subject/${assignment.subject!!.id}"
            }
        }
    }

    @GetMapping("{id}/delete")
    fun delete(
        authentication: Authentication,
        @PathVariable id: Long,
        redirectAttributes: RedirectAttributes
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser

        val assignment = assignmentService.get(user, id)
        subjectService.removeAssignment(user, assignment)

        with(messageBuilder) {
            success(
                redirectAttributes,
                message(
                    "assignment.deleted.message",
                    message("assignment.label"),
                    assignment.title
                )
            )
        }
        redirectAttributes.addAttribute("activeTab", "assignments")
        return "redirect:/subject/${assignment.subject!!.id}"
    }

    @GetMapping("{id}/up")
    fun up(
        authentication: Authentication,
        subjectId: Long,
        @PathVariable id: Long,
        redirectAttributes: RedirectAttributes
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser

        val subject = subjectService.get(user, subjectId)
        subjectService.moveUpAssignment(subject, id)
        redirectAttributes.addAttribute("activeTab", "assignments")
        return "redirect:/subject/$subjectId#assignment_${id}"
    }

    @GetMapping("{id}/down")
    fun down(
        authentication: Authentication,
        subjectId: Long,
        @PathVariable id: Long,
        redirectAttributes: RedirectAttributes
    ): String {
        val user: User = (authentication.principal as PrincipalUserResolver).elaasticUser

        val subject = subjectService.get(user, subjectId)
        subjectService.moveDownAssignment(subject, id)
        redirectAttributes.addAttribute("activeTab", "assignments")
        return "redirect:/subject/$subjectId#assignment_${id}"
    }


    data class AssignmentData(
        var id: Long? = null,
        var version: Long? = null,
        @field:NotBlank var title: String? = null,
        @field:NotNull var owner: User? = null,
        var subject: Subject,
        var audience: String = "",
        var description: String = "",
        var scholarYear: String = "",
        var acceptAnonymousUsers: Boolean = false,
        var readyForConsolidation: ReadyForConsolidation = ReadyForConsolidation.NotAtAll
    ) {
        fun toEntity(): Assignment {
            return Assignment(
                title = title!!,
                owner = owner!!,
                subject = subject,
                scholarYear = scholarYear,
                audience = audience,
                acceptAnonymousUsers = acceptAnonymousUsers,
                readyForConsolidation = readyForConsolidation,
            ).let {
                it.id = id
                it.version = version
                it.audience = audience
                it.description = description
                it
            }
        }
    }
}