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

package org.elaastic.security

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.annotation.Order
import org.springframework.security.authentication.AuthenticationProvider
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.authentication.ProviderManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.config.web.servlet.invoke
import org.springframework.security.core.Authentication
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.web.SecurityFilterChain
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.UrlBasedCorsConfigurationSource

@Configuration
@EnableWebSecurity
@ConditionalOnProperty(name = ["rest.api.enabled"], havingValue = "true")
@Order(1)
class RestSecurityConfig(
    apiProperties: RestApiProperties,
    userProperties: RestUserProperties
) {

    private val restUserName = requireNotNull(userProperties.name) { "rest.user.name must be set" }
    private val restUserPassword = requireNotNull(userProperties.password) { "rest.user.password must be set" }
    private val restAllowedUrl = requireNotNull(apiProperties.allowedUrl) { "rest.api.allowed-url must be set" }

    companion object {
        const val ROLE_REST_CLIENT = "rest-client"
    }

    @Bean
    fun restFilterChain(http: HttpSecurity): SecurityFilterChain {
        val practiceApiPattern = "/api/practice/**"

        (http.securityMatcher(practiceApiPattern)) {

            authorizeHttpRequests {
                authorize(practiceApiPattern, hasAuthority(ROLE_REST_CLIENT))
            }

            sessionManagement {
                sessionCreationPolicy = SessionCreationPolicy.STATELESS
            }

            httpBasic { }

            cors {
                val config = CorsConfiguration().apply {
                    allowedOrigins = listOf(restAllowedUrl)
                    allowedMethods = listOf("GET")
                    allowedHeaders = listOf("*")
                    allowCredentials = true
                }
                UrlBasedCorsConfigurationSource().apply {
                    registerCorsConfiguration(practiceApiPattern, config)
                }
            }

            csrf { disable() }

            exceptionHandling {}
        }

        http.authenticationManager(restAuthenticationManager())

        return http.build()
    }

    fun restAuthenticationManager() = ProviderManager(restAuthenticationProvider())

    fun restAuthenticationProvider(): AuthenticationProvider =
        object : AuthenticationProvider {
            override fun authenticate(authentication: Authentication): Authentication {
                val username = authentication.principal.toString()
                val password = authentication.credentials.toString()

                if (username == restUserName && password == restUserPassword) {
                    val authorities: List<GrantedAuthority> = listOf(SimpleGrantedAuthority(ROLE_REST_CLIENT))
                    val userDetails: UserDetails =
                        org.springframework.security.core.userdetails.User(username, password, authorities)
                    return UsernamePasswordAuthenticationToken(userDetails, password, authorities)
                }

                throw BadCredentialsException("Invalid username or password")
            }

            override fun supports(authentication: Class<*>?) =
                authentication == UsernamePasswordAuthenticationToken::class.java
        }

}