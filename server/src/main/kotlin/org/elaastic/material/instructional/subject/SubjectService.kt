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

package org.elaastic.material.instructional.subject

import org.elaastic.assignment.Assignment
import org.elaastic.assignment.AssignmentRepository
import org.elaastic.assignment.AssignmentService
import org.elaastic.material.instructional.question.attachment.Attachment
import org.elaastic.material.instructional.question.attachment.AttachmentService
import org.elaastic.material.instructional.statement.Statement
import org.elaastic.material.instructional.statement.StatementRepository
import org.elaastic.material.instructional.statement.StatementService
import org.elaastic.sequence.FakeExplanationData
import org.elaastic.sequence.SequenceService
import org.elaastic.user.User
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.data.repository.findByIdOrNull
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.*
import javax.persistence.EntityManager
import javax.persistence.EntityNotFoundException

@Service
@Transactional
class SubjectService(
    val subjectRepository: SubjectRepository,
    val statementService: StatementService,
    val statementRepository: StatementRepository,
    val assignmentService: AssignmentService,
    val assignmentRepository: AssignmentRepository,
    val entityManager: EntityManager,
    val sequenceService: SequenceService,
    val sharedSubjectRepository: SharedSubjectRepository,
    val attachmentService: AttachmentService,
) {

    /** Entities associated to Subject that may be optionally fetched when getting a subject */
    enum class FetchableAssociation {
        STATEMENTS,
        ASSIGNMENTS,
    }

    @Transactional(readOnly = true)
    fun get(id: Long, fetch: Set<FetchableAssociation> = setOf()): Subject {
        val subject = when(fetch) {
            emptySet<FetchableAssociation>() -> subjectRepository.findByIdOrNull(id)

            setOf(FetchableAssociation.STATEMENTS) ->
                subjectRepository.findOneWithStatementsById(id)

            setOf(FetchableAssociation.ASSIGNMENTS) ->
                subjectRepository.findOneWithAssignmentsById(id)


            setOf(FetchableAssociation.STATEMENTS, FetchableAssociation.ASSIGNMENTS) ->
                subjectRepository.findOneWithStatementsById(id)?.also { subjectRepository.findOneWithAssignmentsById(id) }


            else -> error("Invalid fetch associations")
        }

        return subject ?: throw EntityNotFoundException("There is no subject for id \"$id\"")
    }

    @Transactional(readOnly = true)
    fun get(user: User, id: Long, fetch: Set<FetchableAssociation> = setOf()): Subject {
        get(id, fetch).let {
            if (!user.isTeacher()) {
                throw AccessDeniedException("You are not authorized to access to this subject")
            }
            if (user != it.owner && sharedSubjectRepository.findByTeacherAndSubject(user, it) == null) {
                throw AccessDeniedException("The subject \"${it.title}\" is not shared with you")
            }
            return it
        }
    }

    /** Loads assignments on a subject managed by the caller's persistence context. */
    @Transactional(readOnly = true)
    fun loadAssignments(subject: Subject) {
        require(entityManager.contains(subject)) { "The subject must be managed to load its assignments" }
        subjectRepository.findOneWithAssignmentsById(requireNotNull(subject.id))
    }

    @Transactional(readOnly = true)
    fun findByGlobalId(globalId: UUID): Subject? {
        return subjectRepository.findByGlobalId(globalId)
    }

    fun save(subject: Subject): Subject {
        subjectRepository.save(subject).let { savedSubject ->
            savedSubject.course?.subjects?.add(savedSubject)
            return savedSubject
        }
    }

    fun createFromExportData(
        user: User,
        subjectData: ExportSubjectData,
    ): Subject {
        val subject = save(
            Subject(
                title = subjectData.title,
                owner = user
            )
        )

        subjectData.statements.forEach { statementExport ->
            val statement = addStatement(
                subject,
                Statement(
                    title = statementExport.title,
                    owner = user,
                    content = statementExport.content,
                    choiceSpecification = statementExport.choiceSpecification,
                    questionType = statementExport.questionType,
                    expectedExplanation = statementExport.expectedExplanation,
                )
            )

            statementExport.fakeExplanationList.forEach {
                statementService.addFakeExplanation(
                    statement,
                    FakeExplanationData(
                        it.correspondingItem,
                        it.content
                    )
                )
            }

            statementExport.attachment?.let { attachmentExport ->
                attachmentExport.attachmentFile?.let { file ->
                    attachmentService.saveStatementAttachment(
                        statement,
                        Attachment(
                            name = attachmentExport.name,
                            size = file.length(),
                            originalFileName = attachmentExport.originalFileName,
                            mimeType = attachmentExport.mimeType,
                        ),
                        file.inputStream()
                    )
                }
            }
        }

        return subject
    }

    @Transactional(readOnly = true)
    fun findAllByOwner(
        owner: User,
        pageable: Pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "lastUpdated"))
    ): Page<Subject> {
        return subjectRepository.findAllByOwner(owner, pageable)
    }

    @Transactional(readOnly = true)
    fun findAllWithoutCourseByOwner(
        owner: User,
        pageable: Pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "lastUpdated"))
    ): Page<Subject> {
        return subjectRepository.findAllByOwnerAndCourseIsNull(owner, pageable)
    }


    fun touch(subject: Subject) {
        val now = Date()
        // Mark the subject dirty even when two changes occur in the same millisecond.
        subject.lastUpdated = if (now == subject.lastUpdated) Date(now.time + 1) else now
        subjectRepository.save(subject)
    }

    fun addStatement(subject: Subject, statement: Statement): Statement {
        statement.subject = subject
        statement.rank = subject.statements.size
        statementService.save(statement)
        subject.statements.add(statement)
        addCorrespondingSequenceInAssignments(statement, subject)
        touch(subject)
        return statement
    }

    private fun addCorrespondingSequenceInAssignments(statement: Statement, subject: Subject) {
        subject.assignments.forEach {
            assignmentService.addSequence(it, statement)
        }
    }

    @Transactional(readOnly = true)
    fun countAllStatement(subject: Subject): Int {
        return statementRepository.countAllBySubject(subject)
    }

    @Transactional(readOnly = true)
    fun count(): Long {
        return subjectRepository.count()
    }

    @Transactional(readOnly = true)
    fun countWithoutCourse(owner: User): Long {
        return subjectRepository.countByCourseIsNullAndOwner(owner)
    }

    fun delete(user: User, subject: Subject) {
        require(user == subject.owner) {
            "Only the owner can delete an assignment"
        }
        for (statement: Statement in subject.statements) {
            statementService.delete(statement)
        }
        for (assignment: Assignment in subject.assignments) {
            assignmentService.delete(subject.owner, assignment)
        }
        subjectRepository.delete(subject) // all other linked entities are deletes by DB cascade
    }

    fun removeStatement(user: User, statement: Statement) {
        removeStatementFromSubject(user, statement)
        deleteStatementIfNotUsed(statement)
    }

    fun removeStatementFromSubject(user: User, statement: Statement) {
        require(user == statement.owner) {
            "Only the owner can delete a statement"
        }
        val subject = statement.subject!!
        touch(subject)
        subject.statements.remove(statement)
        statement.subject = null
        statementService.save(statement)
        updateAllStatementRank(subject)
    }

    private fun deleteStatementIfNotUsed(statement: Statement) {
        val statementAlreadyUsed =
            statementService.responsesExistForStatement(statement) || statementService.eventLogsExistForStatement(
                statement
            )
        if (!statementAlreadyUsed) {
            sequenceService.findAllSequencesByStatement(statement).forEach {
                assignmentService.removeSequence(statement.owner, it)
            }
            statementService.delete(statement)
        }
    }

    fun moveUpStatement(subject: Subject, statementId: Long) {
        moveStatement(subject, statementId, -1)
    }

    fun moveDownStatement(subject: Subject, statementId: Long) {
        moveStatement(subject, statementId, 1)
    }

    private fun moveStatement(subject: Subject, statementId: Long, offset: Int) {
        val statements = subject.statements
        val position = statements.indexOfFirst { it.id == statementId }
        check(position >= 0) {
            "This statement $statementId does not belong to subject ${subject.id}"
        }

        val target = position + offset
        if (target in statements.indices) {
            Collections.swap(statements, position, target)
            updateAllStatementRank(subject)
            touch(subject)
        }
    }

    fun updateAllStatementRank(subject: Subject) {
        subject.statements.forEachIndexed { index, statement -> statement.rank = index }
    }

    fun addAssignment(subject: Subject, assignment: Assignment): Assignment {
        assignment.subject = subject
        assignment.rank = (subject.assignments.map { it.rank }.maxOrNull() ?: 0) + 1
        assignmentService.save(assignment)
        assignmentService.buildFromSubject(assignment, subject)
        subject.assignments.add(assignment)
        touch(subject)

        return assignment
    }

    fun moveUpAssignment(subject: Subject, assignmentId: Long) {
        val idsArray = subject.assignments.map { it.id }.toTypedArray()
        val pos = idsArray.indexOf(assignmentId)

        check(pos != -1) {
            "This assignment $assignmentId does not belong to subject ${subject.id}"
        }

        if (pos != 0) {
            entityManager.createNativeQuery(
                """
                UPDATE assignment 
                SET `rank` = CASE 
                WHEN id=${assignmentId} THEN $pos 
                WHEN id=${idsArray[pos - 1]} THEN ${pos + 1}
                END 
                WHERE id in (${idsArray[pos - 1]}, ${assignmentId})
                """.trimIndent()
            ).executeUpdate()
        }
    }

    fun moveDownAssignment(subject: Subject, assignmentId: Long) {
        val idsArray = subject.assignments.map { it.id }.toTypedArray()
        val pos = idsArray.indexOf(assignmentId)
        val posValue = pos + 1

        check(pos != -1) {
            "This assignment $assignmentId does not belong to subject ${subject.id}"
        }

        if (pos != subject.assignments.size - 1) {
            entityManager.createNativeQuery(
                """
                UPDATE assignment 
                SET `rank` = CASE 
                WHEN id=${assignmentId} THEN ${posValue + 1} 
                WHEN id=${idsArray[pos + 1]} THEN $posValue 
                END 
                WHERE id in (${idsArray[pos + 1]}, ${assignmentId})
                """.trimIndent()
            ).executeUpdate()
        }
    }

    fun removeAssignment(user: User, assignment: Assignment) {
        require(user == assignment.owner) {
            "Only the owner can delete an assignment"
        }
        val subject = assignment.subject!!
        touch(subject)
        subject.assignments.remove(assignment)
        entityManager.flush()
        assignmentRepository.delete(assignment) // all other linked entities are deletes by DB cascade
        entityManager.flush()
        entityManager.clear()
        updateAllAssignmentRank(subject)
    }

    fun updateAllAssignmentRank(subject: Subject) {
        val assignmentIds = subject.assignments.map { it.id }

        if (assignmentIds.isNotEmpty()) {
            entityManager.createNativeQuery(
                """
                UPDATE assignment 
                SET `rank` = CASE 
                ${assignmentIds.mapIndexed { index, id -> "WHEN id=$id THEN $index" }.joinToString(" ")} 
                END 
                WHERE id in (${assignmentIds.joinToString(",")})
                """.trimIndent()
            ).executeUpdate()

            subject.assignments.mapIndexed { index, assignment -> assignment.rank = index + 1 }
        }
    }

    fun sharedToTeacher(user: User, subject: Subject): SharedSubject? {
        if (subject.owner == user) {
            return null
        }

        return sharedSubjectRepository.findByTeacherAndSubject(
            user,
            subject
        ) ?: sharedSubjectRepository.save(
            SharedSubject(user, subject)
        )
    }

    @Transactional(readOnly = true)
    fun findAllSharedSubjects(
        user: User,
        pageable: Pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "lastUpdated"))
    ): Page<Subject> {
        return sharedSubjectRepository.findAllSubjectsForTeacher(user, pageable)
    }

    fun duplicate(user: User, initialSubject: Subject, inSameCourse: Boolean = true): Subject {
        val normalizedTitle = normalizeTitle(initialSubject.title)

        val indexTitle = subjectRepository.countAllStartingWithTitle(user, normalizedTitle) + 1
        val duplicateTitle = if (indexTitle == 1) initialSubject.title else "$normalizedTitle ($indexTitle) "
        val duplicateSubject = Subject(duplicateTitle, user)
        duplicateSubject.parentSubject = initialSubject
        if (inSameCourse) {
            duplicateSubject.course = initialSubject.course
        }
        save(duplicateSubject)
        entityManager.flush()
        for (statement: Statement in initialSubject.statements) {
            importStatementInSubject(statement, duplicateSubject)
        }

        return duplicateSubject
    }

    fun import(user: User, sharedSubject: Subject): Subject {
        if (sharedSubjectRepository.findByTeacherAndSubject(user, sharedSubject) == null)
            throw EntityNotFoundException("The subject \"${sharedSubject.title}\" is not shared with you")

        return duplicate(user, sharedSubject, false)
    }

    @Transactional(readOnly = true)
    fun isUsedAsParentSubject(user: User, parentSubject: Subject): Boolean {
        return subjectRepository.countAllByParentSubject(user, parentSubject) > 0
    }

    fun importStatementInSubject(
        statement: Statement,
        subject: Subject,
        titleSuffixIfCopyInSameSubject: String = " (Copy)"
    ): Statement {
        val sameSubject = subject == statement.subject
        if (sameSubject) {
            // Load the list before duplicate() saves the copy with the original subject.
            org.hibernate.Hibernate.initialize(subject.statements)
        }
        val duplicatedStatement = statementService.duplicate(statement)
        if (sameSubject) {
            duplicatedStatement.title = duplicatedStatement.title?.plus(titleSuffixIfCopyInSameSubject)
        }
        duplicatedStatement.owner = subject.owner
        return addStatement(subject, duplicatedStatement)
    }

    fun newVersionOfStatementInSubject(statement: Statement): Statement {
        val statements = statement.subject!!.statements
        val position = statements.indexOfFirst { it.id == statement.id }
        check(position >= 0) { "Statement ${statement.id} is missing from its subject" }

        val duplicatedStatement = statementService.duplicate(statement)
        statements.add(position + 1, duplicatedStatement)
        // update sequences with new statement
        sequenceService.findAllNotTerminatedSequencesByStatement(statement).forEach {
            it.statement = duplicatedStatement
            sequenceService.save(it)
        }
        return duplicatedStatement
    }

    fun normalizeTitle(title: String): String {
        val regex = Regex("(.*)\\((\\d+)\\)")
        val match = regex.find(title) ?: return title

        val (radical) = match.destructured
        return radical.trimEnd()
    }
}
