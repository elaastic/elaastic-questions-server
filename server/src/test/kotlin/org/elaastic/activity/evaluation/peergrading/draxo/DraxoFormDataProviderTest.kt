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

package org.elaastic.activity.evaluation.peergrading.draxo

import org.elaastic.activity.evaluation.peergrading.draxo.criteria.Criteria
import org.elaastic.activity.evaluation.peergrading.draxo.option.Option
import org.elaastic.activity.evaluation.peergrading.draxo.option.OptionId
import org.elaastic.activity.evaluation.peergrading.draxo.option.OptionType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.context.i18n.LocaleContextHolder
import org.springframework.context.support.StaticMessageSource
import java.util.Locale

class DraxoFormDataProviderTest {

    @Test
    fun `returns translated messages for every message type and criterion`() {
        withEachLocale { locale ->
            val messages = StaticMessageSource()
            val expected = listOf("header", "question", "rejectedQuestion").associateWith { type ->
                Criteria.entries.associateWith { criterion ->
                    val key = "draxo.criteria.${criterion.name}.$type"
                    val translation = "${locale.language}:$key"
                    messages.addMessage(key, locale, translation)
                    translation
                }
            }

            assertEquals(expected, DraxoFormDataProvider(messages).getCriteriaMessages(), locale.language)
        }
    }

    @Test
    fun `returns each criterion scale with ordered options and localized labels`() {
        withEachLocale { locale ->
            val messages = StaticMessageSource()
            messages.addMessage("common.no", locale, "${locale.language}:no")
            messages.addMessage("common.partially", locale, "${locale.language}:partially")
            messages.addMessage("common.yes", locale, "${locale.language}:yes")
            messages.addMessage("draxo.value.dontKnow", locale, "${locale.language}:dontKnow")
            messages.addMessage("draxo.value.noOpinion", locale, "${locale.language}:noOpinion")

            val no = Option(OptionId.NO, OptionType.NEGATIVE, "${locale.language}:no")
            val partially = Option(OptionId.PARTIALLY, OptionType.NEGATIVE, "${locale.language}:partially")
            val yes = Option(OptionId.YES, OptionType.POSITIVE, "${locale.language}:yes")
            val dontKnow = Option(OptionId.DONT_KNOW, OptionType.UNKNOWN, "${locale.language}:dontKnow")
            val noOpinion = Option(OptionId.NO_OPINION, OptionType.UNKNOWN, "${locale.language}:noOpinion")
            val expected = mapOf(
                Criteria.D to listOf(no, partially, yes),
                Criteria.R to listOf(no, partially, yes, dontKnow),
                Criteria.A to listOf(no, partially, yes, noOpinion),
                Criteria.X to listOf(no, yes, dontKnow),
                Criteria.O to listOf(
                    yes.copy(type = OptionType.NEGATIVE),
                    no.copy(type = OptionType.POSITIVE),
                    dontKnow,
                ),
            )

            assertEquals(expected, DraxoFormDataProvider(messages).getCriteriaScales(), locale.language)
        }
    }

    private fun withEachLocale(test: (Locale) -> Unit) {
        val previousContext = LocaleContextHolder.getLocaleContext()
        try {
            for (locale in listOf(Locale.FRENCH, Locale.ENGLISH)) {
                LocaleContextHolder.setLocale(locale)
                test(locale)
            }
        } finally {
            LocaleContextHolder.setLocaleContext(previousContext)
        }
    }
}
