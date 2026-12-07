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
import org.elaastic.activity.evaluation.peergrading.draxo.criteria.CriteriaMessageKey
import org.elaastic.activity.evaluation.peergrading.draxo.option.Option
import org.springframework.context.MessageSource
import org.springframework.context.i18n.LocaleContextHolder
import org.springframework.stereotype.Component

@Suppress("unused") // used within Thymeleaf template
@Component
class DraxoFormDataProvider(
    val messageSource: MessageSource,
) {

    fun getCriteriaList() = Criteria.entries.toTypedArray()

    /**
     * Returns the translated DRAXO criteria messages for the current locale.
     *
     * The outer map is keyed by message type code (for example, `"header"`
     * or `"question"`). Each inner map maps a [Criteria] value to its
     * translated message for that type.
     */
    fun getCriteriaMessages() =
        CriteriaMessageKey.entries
            .associate { messageKey ->
                messageKey.code to
                        Criteria.entries
                            .associateWith { criteria ->
                                messageSource.getMessage(
                                    criteria.getMessageI18nKey(messageKey),
                                    null,
                                    LocaleContextHolder.getLocale()
                                )
                            }
            }

    /**
     * Maps each [Criteria] value to its list of [Option]s in scale order.
     *
     * Each option contains its identifier, its type, and its label translated
     * for the current locale.
     */
    fun getCriteriaScales() =
        Criteria.entries
            .associateWith { criteria ->
                criteria.scale.map { (optionId, optionSpecification) ->
                    Option(
                        optionId,
                        optionSpecification.type,
                        messageSource.getMessage(
                            optionId.codeI18n,
                            null,
                            LocaleContextHolder.getLocale()
                        )
                    )
                }
            }
}
