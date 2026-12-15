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

package org.elaastic.player.statement

import org.elaastic.material.instructional.question.QuestionType
import org.elaastic.material.instructional.question.attachment.Attachment
import org.elaastic.material.instructional.question.attachment.MimeTypesOfDisplayableImage
import org.elaastic.material.instructional.statement.Statement
import org.elaastic.user.User
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class StatementViewTest {

    private val owner = User("First", "Last", "teacher", "password")

    @Test
    fun `copies the statement title, question type, content and attachment`() {
        val attachment = Attachment(
            name = "diagram",
            originalFileName = "diagram.png",
            size = 1024,
            mimeType = MimeTypesOfDisplayableImage.png.toMimeType()
        )
        val statement = Statement(
            owner = owner,
            title = "Read the diagram",
            questionType = QuestionType.ExclusiveChoice,
            content = "Which answer matches the diagram?"
        ).apply { this.attachment = attachment }

        val view = StatementView(statement)

        assertEquals("Read the diagram", view.title)
        assertEquals(QuestionType.ExclusiveChoice, view.questionType)
        assertEquals("Which answer matches the diagram?", view.content)
        assertSame(attachment, view.attachment)
    }

    @Test
    fun `uses the one-based question number when the statement has no title`() {
        val statement = Statement(
            owner = owner,
            questionType = QuestionType.OpenEnded,
            rank = 2
        )

        val view = StatementView(statement)

        assertEquals("Question 3", view.title)
        assertNull(view.attachment)
    }
}
