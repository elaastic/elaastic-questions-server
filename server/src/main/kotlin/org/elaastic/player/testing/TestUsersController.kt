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

import org.elaastic.user.PrincipalUserResolver
import org.elaastic.user.Role
import org.elaastic.user.User
import org.elaastic.user.UserRepository
import org.elaastic.user.UserService
import org.elaastic.user.UserSource
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.ui.set
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import kotlin.random.Random

@Controller
@RequestMapping("/player/test")
@PreAuthorize("@featureManager.isActive(@featureResolver.getFeature('FUNCTIONAL_TESTING'))")
class TestUsersController(
    private val userService: UserService,
    private val userRepository: UserRepository,
) {

    @GetMapping("/getTestUsers")
    fun getTestUser(
        authentication: Authentication,
        model: Model,
        @RequestParam nbUserRequested: Int? = null,
    ): String {
        val safeNbUser = nbUserRequested ?: 0
        var existingUsers: List<User> = emptyList()
        if (0 < safeNbUser) {

            val emailDomain = "fakeemail"
            val testPswd = "1234"

            existingUsers = userRepository.findUsersByEmailLike("%$emailDomain%")
            if (safeNbUser < existingUsers.size) {
                existingUsers = existingUsers.subList(0, safeNbUser)
            } else if (existingUsers.size < safeNbUser) {
                val newUsers: MutableList<User> = emptyList<User>().toMutableList()
                val firstNames: List<String> = listOf(
                    "Emma",
                    "Jade",
                    "Louise",
                    "Alice",
                    "Chloé",
                    "Lina",
                    "Léa",
                    "Rose",
                    "Anna",
                    "Inès",
                    "Lucas",
                    "Maël",
                    "Nolan",
                    "Arthur",
                    "Théo",
                    "Ethan",
                    "Noah",
                    "Mathis"
                )
                val lastNames = listOf(
                    "Martin", "Bernard", "Dubois", "Thomas", "Robert", "Richard", "Petit", "Durand", "Leroy", "Moreau"
                )

                val nbUserToCreate = safeNbUser - existingUsers.size

                for (i in 1..nbUserToCreate) {
                    val firstName = firstNames.getRandom()
                    val lastName = lastNames.getRandom()
                    val username = userService.generateUsername(firstName, lastName)

                    val newUser = User(
                        firstName = firstName,
                        lastName = lastName,
                        username = username,
                        plainTextPassword = testPswd,
                        email = "$username@$emailDomain.com",
                        source = UserSource.ELAASTIC,
                    )

                    newUser.addRole(Role("STUDENT_ROLE"))
                    userService.addUser((newUser))
                    newUsers.add(newUser)
                }

                existingUsers = existingUsers + newUsers
            }
        }

        model["user"] = (authentication.principal as PrincipalUserResolver).elaasticUser
        model["newUsersString"] = existingUsers.joinToString("\n")
        model["nbNewUser"] = existingUsers.size

        return "test/get-test-user"
    }

    private fun <T> List<T>.getRandom() = this[Random.nextInt(0, size)]
}
