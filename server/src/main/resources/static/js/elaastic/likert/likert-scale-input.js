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

/**
 * Likert scale input (grades 1 to 5, or -1 for "no grade").
 *
 * Usage:
 *   <likert-scale-input :current-response-id="..." value="-1" :i18n="..."></likert-scale-input>
 *
 * Pass min-justification-length to show the optional justification field.
 * i18n includes noGrade, grade, evaluationLabel, justificationLabel and justificationHint.
 */
Vue.component('likert-scale-input', {
  props: {
    currentResponseId: {type: [String, Number], required: true},
    value: {type: [String, Number], default: -1},
    minJustificationLength: {type: [String, Number], default: null},
    i18n: {type: Object, required: true},
  },

  data () {
    return {
      grade: Number(this.value),
      justification: '',
      gradeNumList: [1, 2, 3, 4, 5],
    }
  },

  computed: {
    justificationId () {
      return `justification_${this.currentResponseId}`
    },
    justificationTooShort () {
      return this.justification.trim().length < Number(this.minJustificationLength)
    },
    showJustificationHint () {
      return this.gradeNumList.includes(Number(this.grade)) && this.justificationTooShort
    },
    fieldName () {
      return `grades[${this.currentResponseId}]`
    },
  },

  methods: {
    selectGrade (grade) {
      this.grade = grade
      this.$emit('change-grade', grade)
    },
  },

  template: `
    <div>
      <div class="grouped fields" role="group" :aria-label="i18n.evaluationLabel">
        <label>{{ i18n.evaluationLabel }}</label>
        <div class="field grade likert-scale-input">
          <div class="likert-options">
            <label v-for="option in [-1].concat(gradeNumList)" :key="option"
                   class="ui fluid basic button" :class="{ active: grade === option }">
              <input type="radio"
                     :name="fieldName"
                     :value="option"
                     :checked="grade === option"
                     @change="selectGrade(option)">
              <span>{{ option === -1 ? i18n.noGrade : i18n.grade[option - 1] }}</span>
            </label>
          </div>
          <div :id="justificationId + '_hint'" aria-live="polite">
            <small style="color: #b03030"
                   :style="{ visibility: showJustificationHint ? 'visible' : 'hidden' }">
              {{ i18n.justificationHint }}
            </small>
          </div>
        </div>
      </div>
      <div v-if="minJustificationLength !== null" class="ui hidden divider"></div>
      <div v-if="minJustificationLength !== null" class="field">
        <label :for="justificationId">
          {{ i18n.justificationLabel }} <small style="color: #b03030" aria-hidden="true">*</small>
        </label>
        <textarea rows="3"
                  v-model="justification"
                  :id="justificationId"
                  :name="'justifications[' + currentResponseId + ']'"
                  :aria-describedby="showJustificationHint ? justificationId + '_hint' : null"
                  :aria-invalid="String(showJustificationHint)"></textarea>
      </div>
    </div>
  `,
})
