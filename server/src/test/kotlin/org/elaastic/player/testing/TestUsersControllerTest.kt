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

import com.nhaarman.mockitokotlin2.argThat
import com.nhaarman.mockitokotlin2.whenever
import org.elaastic.common.abtesting.ElaasticFeatures
import org.elaastic.common.abtesting.FeatureResolver
import org.elaastic.user.User
import org.elaastic.user.UserRepository
import org.elaastic.user.UserService
import org.junit.jupiter.api.Test
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.model
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.view
import org.togglz.core.manager.FeatureManager

@WebMvcTest(TestUsersController::class, properties = ["spring.thymeleaf.enabled=false"])
@ContextConfiguration(
    classes = [TestUsersController::class, TestUsersControllerTest.MethodSecurityConfig::class, FeatureResolver::class]
)
internal class TestUsersControllerTest(@Autowired private val mockMvc: MockMvc) {
    @Configuration
    @EnableMethodSecurity
    class MethodSecurityConfig

    @MockBean(name = "featureManager")
    lateinit var featureManager: FeatureManager

    @MockBean
    lateinit var userService: UserService

    @MockBean
    lateinit var userRepository: UserRepository

    private val signedInUser = User(
        username = "teacher",
        email = "teacher@elaastic.org",
        firstName = "Test",
        lastName = "Teacher",
        plainTextPassword = "test-password",
    )

    @Test
    fun `test user route is forbidden when functional testing is disabled`() {
        mockMvc.perform(get("/player/test/getTestUsers").param("nbUserRequested", "1").with(user(signedInUser)))
            .andExpect(status().isForbidden)

        verifyNoInteractions(userRepository, userService)
    }

    @Test
    fun `test user route returns existing users when functional testing is enabled`() {
        whenever(featureManager.isActive(argThat { name() == ElaasticFeatures.FUNCTIONAL_TESTING.name }))
            .thenReturn(true)
        whenever(userRepository.findUsersByEmailLike("%fakeemail%")).thenReturn(listOf(signedInUser))

        mockMvc.perform(get("/player/test/getTestUsers").param("nbUserRequested", "1").with(user(signedInUser)))
            .andExpect(status().isOk)
            .andExpect(view().name("test/get-test-user"))
            .andExpect(model().attribute("user", signedInUser))
            .andExpect(model().attribute("nbNewUser", 1))
            .andExpect(model().attribute("newUsersString", signedInUser.username))

        verifyNoInteractions(userService)
    }
}
