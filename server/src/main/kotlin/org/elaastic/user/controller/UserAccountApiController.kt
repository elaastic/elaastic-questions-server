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

package org.elaastic.user.controller

import org.elaastic.user.RoleService
import org.elaastic.user.UserService
import org.elaastic.user.controller.command.UserData
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.MessageSource
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.validation.BindingResult
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RestController
import java.util.*
import java.util.logging.Logger
import javax.validation.Valid

@RestController
class UserAccountApiController(

    val roleService: RoleService,
    val userService: UserService,

    @param:Value("\${elaastic.auth.check_user_email:true}")
        val checkEmail: Boolean,

    val messageSource: MessageSource
) {

    val logger: Logger = Logger.getLogger(UserAccountApiController::class.java.name)

    @PostMapping("/api/users")
    fun ajaxDoSubscribe(
        @Valid userData: UserData,
        result: BindingResult,
        locale: Locale
    ): SubscriptionResponse {
        if (!result.hasErrors()) {
            val user = userData.populateNewUser(roleService)
            try {
                userService.addUser(
                        user = user,
                        language = userData.language,
                        checkEmailAccount = checkEmail
                )
            } catch (e: DataIntegrityViolationException) {
                userData.catchDataIntegrityViolationException(e, result)
            }
        }
        if (!result.hasErrors()) return SubscriptionResponse()

        val errorList = result.allErrors.map { error ->
            val code = error.codes?.firstOrNull()
            if (code == null) "" else messageSource.getMessage(code, emptyArray(), locale)
        }
        return SubscriptionResponse(success = false, errorList = errorList)
    }


    data class SubscriptionResponse(
            val success: Boolean = true,
            val errorList: List<String> = listOf()
    )
}
