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

import org.elaastic.auth.cas.CasInfo
import org.elaastic.auth.cas.ElaasticCasAuthenticationFilter
import org.elaastic.auth.cas.ElaasticCasAuthenticationProvider
import org.jasig.cas.client.validation.Cas20ServiceTicketValidator
import org.jasig.cas.client.validation.Cas30ServiceTicketValidator
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory
import org.springframework.beans.factory.getBean
import org.springframework.beans.factory.support.BeanDefinitionBuilder
import org.springframework.beans.factory.support.BeanDefinitionRegistry
import org.springframework.beans.factory.support.BeanDefinitionRegistryPostProcessor
import org.springframework.boot.context.properties.bind.Binder
import org.springframework.context.ApplicationContext
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.env.ConfigurableEnvironment
import org.springframework.core.env.EnumerablePropertySource
import org.springframework.security.cas.ServiceProperties
import org.springframework.security.cas.authentication.CasAuthenticationProvider
import org.springframework.security.cas.web.CasAuthenticationEntryPoint
import org.springframework.security.web.util.matcher.AntPathRequestMatcher


private const val SERVICE_URL_PREFIX = "login/cas"

private const val SERVICE_PROPERTIES_BEAN_PREFIX = "serviceProperties_"
private const val CAS_AUTHENTICATION_FILTER_BEAN_PREFIX = "casAuthenticationFilter_"
private const val TICKET_VALIDATOR_BEAN_PREFIX = "ticketValidator_"
private const val CAS_AUTHENTICATION_PROVIDER_BEAN_PREFIX = "casAuthenticationProvider_"
private const val CAS_AUTHENTICATION_ENTRY_POINT = "casAuthenticationEntryPoint_"

private const val CAS_3_0 = "3.0"
private const val CAS_2_0 = "2.0"

// Bound directly by Binder during bean definition registration.
internal class CasProperties {
    var keyList: List<String>? = null
    var providers: Map<String, CasProviderProperties> = emptyMap()
}

internal class CasProviderProperties {
    var serverUrl: String? = null
    var label: String? = null
    var logo: String? = null
    var provider: String? = null
    var protocol: String? = null
}

/**
 * This configuration class is responsible for creating all the spring-security artifacts required to interconnect
 * elaastic with all the configured CAS server (@see application.properties #CAS section)
 *
 * Authentication in elaastic works as follows :
 * - URL of the form /cas/{casKey}/... will use the CAS identified by {casKey} to authenticate the user
 * - all other secured URLs will be handled by the native form login (/login)
 * - the service URL (i.e. URL on which elaastic will authenticate a CAS user with its CAS ticket) for a specific
 * CAS server is /login/cas/{casKey}
 * - The CAS config for elaastic is defined in application.properties ; it comprises the list of cas identifiers (cas.key-list)
 * and the settings in cas.providers for each CAS.
 *
 * When a CAS user is authenticated, the UserLink entity is looked up based on <casKey> and <principal.name>, and the
 * User bound the UserLink is loaded. User and UserLink are created for each first CAS authentication.
 *
 * @author John Tranier
 */
@Configuration
class CasSecurityConfig {

    companion object {
        private fun getServiceUrl(casKey: String) = "$SERVICE_URL_PREFIX/$casKey"

        @Bean
        fun casSecurityConfigurer(
            context: ApplicationContext,
            environment: ConfigurableEnvironment
        ): CasSecurityConfigurer {
            return CasSecurityConfigurer(context, environment)
        }
    }


    class CasSecurityConfigurer(
        val context: ApplicationContext,
        val environment: ConfigurableEnvironment
    ) : BeanDefinitionRegistryPostProcessor {

        private val elaasticServerUrl = readProperty("elaastic.questions.url", environment)
        // Registry post-processors run before configuration properties beans are initialized.
        private val casProperties = Binder.get(environment).bind("cas", CasProperties::class.java)
            .orElseGet { CasProperties() }
        val casInfoList = readCasConfiguration()
        val casKeyToServerUrl = casInfoList.associate { it.casKey to it.serverUrl }

        fun getServiceCasLoginUrl(casKey: String): String =
            context.getBean<ServiceProperties>("$SERVICE_PROPERTIES_BEAN_PREFIX${casKey}").service

        /**
         * Each configured CAS server will require a CasAuthenticationProvider
         * This method returns the list of created CasAuthenticationProviders so that they can be used within WebSecurityConfig
         * @return the list of CasAuthenticationProviders created
         */
        fun getCasAuthenticationProviderBeanList(): List<CasAuthenticationProvider> =
            casInfoList.map { casInfo ->
                context.getBean<CasAuthenticationProvider>(
                    "$CAS_AUTHENTICATION_PROVIDER_BEAN_PREFIX${casInfo.casKey}"
                )
            }

        fun getCasAuthenticationProviderBean(casKey: String): CasAuthenticationProvider =
            context.getBean<CasAuthenticationProvider>(
                "$CAS_AUTHENTICATION_PROVIDER_BEAN_PREFIX${casKey}"
            )

        /**
         * Each configured CAS server will require a CasAuthenticationEntryPoint that is responsible to commence
         * authentication for some URLs
         *
         * This method returns the mapping RequestMatcher => CasAuthenticationEntryPoint to define which URLs must
         * be authenticated by a specific CAS server
         *
         * The provided config here is that the CAS server identified by {casKey} will operate for URL of the form
         * /cas/{casKey}/...
         *
         */
        fun getCasAuthenticationEntryPoints(): Array<Pair<AntPathRequestMatcher, CasAuthenticationEntryPoint>> =
            casInfoList.flatMap { casInfo ->
                listOf(
                    AntPathRequestMatcher("/cas/${casInfo.casKey}/**") to
                            context.getBean<CasAuthenticationEntryPoint>(
                                "$CAS_AUTHENTICATION_ENTRY_POINT${casInfo.casKey}"
                            ),
                    AntPathRequestMatcher("/elaastic-questions/cas/${casInfo.casKey}/**") to
                            context.getBean<CasAuthenticationEntryPoint>(
                                "$CAS_AUTHENTICATION_ENTRY_POINT${casInfo.casKey}"
                            ),
                )
            }.toTypedArray()

        fun getCasAuthenticationEntryPointBean(casKey: String): CasAuthenticationEntryPoint =
            context.getBean<CasAuthenticationEntryPoint>(
                "$CAS_AUTHENTICATION_ENTRY_POINT${casKey}"
            )

        override fun postProcessBeanFactory(beanFactory: ConfigurableListableBeanFactory) {}

        /**
         * Modify the application context's internal bean definition registry after its standard initialization.
         * All regular bean definitions will have been loaded, but no beans will have been instantiated yet.
         * This allows for adding further bean definitions before the next post-processing phase kicks in.
         *
         * We use this method to define programmatically the beans we need to handle CAS servers
         */
        override fun postProcessBeanDefinitionRegistry(registry: BeanDefinitionRegistry) {

            // Iterate on the list of configured CAS in application.properties
            casInfoList.forEach { registerCasBeans(registry, it.casKey, it.casProvider) }
        }

        /**
         * Register all the beans needed for a CAS server
         */
        private fun registerCasBeans(registry: BeanDefinitionRegistry, casKey: String, casProvider: String) {

            registerCasAuthenticationFilter(registry, casKey)
            registerServiceProperties(registry, casKey)
            registerCasAuthenticationProvider(registry, casKey, casProvider)
            registerTicketValidator(registry, casKey)
            registerCasAuthenticationEntryPoint(registry, casKey)
        }

        private fun registerCasAuthenticationFilter(registry: BeanDefinitionRegistry, casKey: String) {
            BeanDefinitionBuilder.genericBeanDefinition(ElaasticCasAuthenticationFilter::class.java).setLazyInit(true)
                .let { builder ->
                    builder.addAutowiredProperty("authenticationManager")
                    builder.addPropertyReference("serviceProperties", "$SERVICE_PROPERTIES_BEAN_PREFIX${casKey}")
                    builder.addPropertyValue("filterProcessesUrl", "/${getServiceUrl(casKey)}")
                    builder.addPropertyValue("casKey", casKey)
                    registry.registerBeanDefinition(
                        "$CAS_AUTHENTICATION_FILTER_BEAN_PREFIX${casKey}",
                        builder.beanDefinition
                    )
                }
        }

        private fun registerServiceProperties(registry: BeanDefinitionRegistry, casKey: String) {
            BeanDefinitionBuilder.genericBeanDefinition(ServiceProperties::class.java)
                .setLazyInit(true)
                .let { builder ->
                    val serviceUrl = "$elaasticServerUrl${getServiceUrl(casKey)}"
                    builder.addPropertyValue("service", serviceUrl)
                    builder.addPropertyValue("sendRenew", false)
                    registry.registerBeanDefinition("$SERVICE_PROPERTIES_BEAN_PREFIX${casKey}", builder.beanDefinition)
                }
        }

        private fun registerCasAuthenticationProvider(
            registry: BeanDefinitionRegistry,
            casKey: String,
            casProvider: String
        ) {
            BeanDefinitionBuilder.genericBeanDefinition(ElaasticCasAuthenticationProvider::class.java).setLazyInit(true)
                .let { builder ->
                    builder.addConstructorArgValue(casKey)
                    builder.addConstructorArgValue(casProvider)
                    builder.addConstructorArgReference("userLinkService")
                    builder.addConstructorArgReference("$SERVICE_PROPERTIES_BEAN_PREFIX${casKey}")
                    builder.addConstructorArgReference("$TICKET_VALIDATOR_BEAN_PREFIX${casKey}")
                    registry.registerBeanDefinition(
                        "$CAS_AUTHENTICATION_PROVIDER_BEAN_PREFIX${casKey}",
                        builder.beanDefinition
                    )
                }
        }

        private fun registerTicketValidator(registry: BeanDefinitionRegistry, casKey: String) {
            readCasProperty("protocol", casKey, casProperties.providers[casKey]?.protocol).let { protocol ->
                val validatorClass = when (protocol) {
                    CAS_3_0 -> Cas30ServiceTicketValidator::class.java
                    CAS_2_0 -> Cas20ServiceTicketValidator::class.java
                    else -> error("Unsupported CAS protocol $protocol")
                }

                registerBeanDefinition(registry, casKey, validatorClass)
            }
        }

        private fun registerBeanDefinition(
            registry: BeanDefinitionRegistry,
            casKey: String,
            validatorClass: Class<out Any>
        ) {
            BeanDefinitionBuilder.genericBeanDefinition(validatorClass)
                .setLazyInit(true)
                .let { builder ->
                    builder.addConstructorArgValue(casKeyToServerUrl.getValue(casKey))
                    registry.registerBeanDefinition(
                        "$TICKET_VALIDATOR_BEAN_PREFIX${casKey}",
                        builder.beanDefinition
                    )
                }
        }

        private fun registerCasAuthenticationEntryPoint(registry: BeanDefinitionRegistry, casKey: String) {
            BeanDefinitionBuilder.genericBeanDefinition(CasAuthenticationEntryPoint::class.java).setLazyInit(true)
                .let { builder ->
                    builder.addPropertyValue("loginUrl", "${casKeyToServerUrl.getValue(casKey)}/login")
                    builder.addPropertyReference("serviceProperties", "$SERVICE_PROPERTIES_BEAN_PREFIX${casKey}")
                    registry.registerBeanDefinition("$CAS_AUTHENTICATION_ENTRY_POINT${casKey}", builder.beanDefinition)
                }
        }

        private fun readCasConfiguration(): List<CasInfo> {
            val keys = casProperties.keyList
                ?: readOptionalProperty("cas.keyList", environment)?.split(',').orEmpty()
            return keys.map { casKey ->
                val provider = casProperties.providers[casKey]
                CasInfo(
                    casKey,
                    label = readCasProperty("label", casKey, provider?.label),
                    logoSrc = readCasProperty("logo", casKey, provider?.logo),
                    serverUrl = readCasProperty("server.url", casKey, provider?.serverUrl),
                    casProvider = readCasProperty("provider", casKey, provider?.provider),
                )
            }
        }

        /*
         * Iterates over all configuration sources, looking for the property value.
         * As Spring orders the property sources by relevance, the value of the first
         * encountered property with the correct name is read and returned.
         */
        private fun readOptionalProperty(propertyName: String, environment: ConfigurableEnvironment): String? =
            environment.propertySources.filterIsInstance<EnumerablePropertySource<Any>>()
                .find { source: EnumerablePropertySource<Any> ->
                    source.propertyNames.contains(propertyName)
                }?.getProperty(propertyName) as String?

        private fun readProperty(propertyName: String, environment: ConfigurableEnvironment): String =
            readOptionalProperty(propertyName, environment)
                ?: throw IllegalStateException("Unable to determine value of property $propertyName")

        private fun readCasProperty(casPropertyName: String, casKey: String, value: String?) =
            value ?: readProperty("cas.${casKey}.$casPropertyName", environment)
    }
}
