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

package org.elaastic.user.legal

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Service
import org.thymeleaf.TemplateEngine
import org.thymeleaf.context.Context
import java.util.*
import javax.annotation.PostConstruct
import javax.transaction.Transactional

@Service
@Transactional
class TermsService(
    @Autowired val termsRepository: TermsRepository,
    @Autowired val termsContentRepository: TermsContentRepository,
    @Autowired val templateEngine: TemplateEngine
) {

    // will be initialized by addTermsIfNotActiveOneAvailableAndSetIds
    companion object Cache {
        var ACTIVE_TERM_ID: Long = -1
        var TERM_CONTENT_EN_ID: Long = -1
        var TERM_CONTENT_FR_ID: Long = -1
        var TERM_CONTENT_ES_ID: Long = -1
    }

    /**
     * get active terms
     */
    fun getActive(): Terms {
        return termsRepository.getReferenceById(ACTIVE_TERM_ID)
    }


    /**
     * Get terms content by language
     * @param language the expected language
     * @return the terms content in expected language or terms content in english if language is not supported
     */
    fun getTermsContentByLanguage(language: String): String {
        return when(language) {
            Locale.FRENCH.language -> termsContentRepository.getReferenceById(TERM_CONTENT_FR_ID).content
            Locale.ENGLISH.language -> termsContentRepository.getReferenceById(TERM_CONTENT_EN_ID).content
            "es" -> termsContentRepository.getReferenceById(TERM_CONTENT_ES_ID).content
            else -> termsContentRepository.getReferenceById(TERM_CONTENT_EN_ID).content
        }
    }

    @PostConstruct
    @Transactional
    fun addTermsIfNotActiveOneAvailableAndSetIds() {
        val activeTerms = termsRepository.findByIsActive(true) ?: run {
            val startDate = Date()
            val context = Context().apply { setVariable("startDate", startDate) }
            val terms = Terms(startDate)
            for (language in listOf("fr", "en", "es")) {
                TermsContent(templateEngine.process("terms/terms_$language", context), terms, language)
            }
            save(terms)
        }

        val activeTermsId = checkNotNull(activeTerms.id) { "Active terms have no ID" }
        fun contentId(language: String): Long {
            val content = checkNotNull(activeTerms.termsContentsByLanguage[language]) {
                "Active terms $activeTermsId are missing content for '$language'"
            }
            return checkNotNull(content.id) {
                "Content for '$language' in active terms $activeTermsId has no ID"
            }
        }

        val englishId = contentId("en")
        val frenchId = contentId("fr")
        val spanishId = contentId("es")
        ACTIVE_TERM_ID = activeTermsId
        TERM_CONTENT_EN_ID = englishId
        TERM_CONTENT_FR_ID = frenchId
        TERM_CONTENT_ES_ID = spanishId
    }

    /**
     * Save the given terms
     * @param terms the given terms
     * @return the saved terms
     */
    internal fun save(terms: Terms): Terms {
        with(terms) {
            termsRepository.save(this)
            termsContentsByLanguage.forEach { (_, tc) ->
                termsContentRepository.save(tc)
            }
            updateInactiveTermsList(this)
        }.let {
            return it
        }
    }

    /**
     * Update inactive terms list when a new active terms has been added
     * @param activeTerms the new active terms
     * @return the active terms
     */
    internal fun updateInactiveTermsList(activeTerms: Terms): Terms {
        termsRepository.findAllByIdIsNot(activeTerms.id!!).forEach {
            with(it) {
                endDate = activeTerms.startDate
                isActive = false
                termsRepository.save(this)
            }
        }
        return activeTerms
    }

    fun findActive(): Terms? {
        return termsRepository.findByIsActive(true)
    }
}
