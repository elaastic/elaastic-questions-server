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
package org.elaastic.auth.oauth

import org.elaastic.user.PrincipalUserResolver
import org.elaastic.user.User
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.oauth2.core.oidc.AddressStandardClaim
import org.springframework.security.oauth2.core.oidc.user.OidcUser
import java.net.URL
import java.time.Instant

/**
 * Represents an OidcUser bound to an ElaasticUser
 * @author John Tranier
 */
class ElaasticOidcUser(val oidcUser: OidcUser, override val elaasticUser: User) : OidcUser by oidcUser, PrincipalUserResolver {


    @Suppress("unused") // actually used by <span sec:authentication="principal.fullname"> in Thymeleaf
    fun getFullname() = elaasticUser.getFullname()
    
    override fun <A : Any?> getAttribute(name: String?): A? {
        return oidcUser.getAttribute(name)
    }

    override fun getAuthorities(): MutableCollection<out GrantedAuthority> {
        return elaasticUser.authorities
    }

    override fun getIssuer(): URL? {
        return oidcUser.issuer
    }

    override fun getSubject(): String? {
        return oidcUser.subject
    }

    override fun getAudience(): List<String?>? {
        return oidcUser.audience
    }

    override fun getExpiresAt(): Instant? {
        return oidcUser.expiresAt
    }

    override fun getIssuedAt(): Instant? {
        return oidcUser.issuedAt
    }

    override fun getAuthenticatedAt(): Instant? {
        return oidcUser.authenticatedAt
    }

    override fun getNonce(): String? {
        return oidcUser.nonce
    }

    override fun getAuthenticationContextClass(): String? {
        return oidcUser.authenticationContextClass
    }

    override fun getAuthenticationMethods(): List<String?>? {
        return oidcUser.authenticationMethods
    }

    override fun getAuthorizedParty(): String? {
        return oidcUser.authorizedParty
    }

    override fun getAccessTokenHash(): String? {
        return oidcUser.accessTokenHash
    }

    override fun getAuthorizationCodeHash(): String? {
        return oidcUser.authorizationCodeHash
    }

    override fun getFullName(): String? {
        return oidcUser.fullName
    }

    override fun getGivenName(): String? {
        return oidcUser.givenName
    }

    override fun getFamilyName(): String? {
        return oidcUser.familyName
    }

    override fun getMiddleName(): String? {
        return oidcUser.middleName
    }

    override fun getNickName(): String? {
        return oidcUser.nickName
    }

    override fun getPreferredUsername(): String? {
        return oidcUser.preferredUsername
    }

    override fun getProfile(): String? {
        return oidcUser.profile
    }

    override fun getPicture(): String? {
        return oidcUser.picture
    }

    override fun getWebsite(): String? {
        return oidcUser.website
    }

    override fun getEmail(): String? {
        return oidcUser.email
    }

    override fun getEmailVerified(): Boolean? {
        return oidcUser.emailVerified
    }

    override fun getGender(): String? {
        return oidcUser.gender
    }

    override fun getBirthdate(): String? {
        return oidcUser.birthdate
    }

    override fun getZoneInfo(): String? {
        return oidcUser.zoneInfo
    }

    override fun getLocale(): String? {
        return oidcUser.locale
    }

    override fun getPhoneNumber(): String? {
        return oidcUser.phoneNumber
    }

    override fun getPhoneNumberVerified(): Boolean? {
        return oidcUser.phoneNumberVerified
    }

    override fun getAddress(): AddressStandardClaim? {
        return oidcUser.address
    }

    override fun getUpdatedAt(): Instant? {
        return oidcUser.updatedAt
    }

    override fun <T : Any?> getClaim(claim: String?): T? {
        return oidcUser.getClaim(claim)
    }

    override fun hasClaim(claim: String?): Boolean {
        return oidcUser.hasClaim(claim)
    }

    @Deprecated("Use hasClaim instead.", ReplaceWith("hasClaim(claim)"))
    override fun containsClaim(claim: String?): Boolean? {
        return oidcUser.containsClaim(claim)
    }

    override fun getClaimAsString(claim: String?): String? {
        return oidcUser.getClaimAsString(claim)
    }

    override fun getClaimAsBoolean(claim: String?): Boolean? {
        return oidcUser.getClaimAsBoolean(claim)
    }

    override fun getClaimAsInstant(claim: String?): Instant? {
        return oidcUser.getClaimAsInstant(claim)
    }

    override fun getClaimAsURL(claim: String?): URL? {
        return oidcUser.getClaimAsURL(claim)
    }

    override fun getClaimAsMap(claim: String?): Map<String?, Any?>? {
        return oidcUser.getClaimAsMap(claim)
    }

    override fun getClaimAsStringList(claim: String?): List<String?>? {
        return oidcUser.getClaimAsStringList(claim)
    }
}
