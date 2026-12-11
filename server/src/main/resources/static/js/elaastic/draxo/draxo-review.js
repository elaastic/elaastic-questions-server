window.elaastic = window.elaastic || {}

window.elaastic.draxoReview = (function () {
    function showFeedback(feedback, response) {
        feedback.querySelector('.header').textContent = response.header
        feedback.querySelector('.content').textContent = response.content
        feedback.classList.toggle('positive', response.success)
        feedback.classList.toggle('negative', !response.success)
        feedback.hidden = false
    }

    function reportCanSubmit(form) {
        const reasons = [...form.querySelectorAll('[name="reason"]:checked')]
        return reasons.length > 0 && (!reasons.some(reason => reason.value === 'OTHER') ||
            form.elements['other-reason-comment'].value.trim().length > 0)
    }

    function updateReportForm(form) {
        const modal = form.closest('[data-draxo-report-modal]')
        form.querySelector('[data-draxo-other-reason]').hidden = !form.querySelector('[value="OTHER"]').checked
        const button = modal.querySelector('[data-draxo-report-submit]')
        button.disabled = button.classList.contains('loading') || !reportCanSubmit(form)
    }

    return {
        toggleContent(button) {
            const content = button.closest('[data-draxo-review]').querySelector('[data-draxo-hidden-content]')
            const show = content.hidden
            content.hidden = !show
            button.setAttribute('aria-expanded', String(show))
            button.querySelector('[data-draxo-show-content]').hidden = show
            button.querySelector('[data-draxo-hide-content]').hidden = !show
        },

        setVisibility(button) {
            const review = button.closest('[data-draxo-review]')
            const feedback = review.querySelector('[data-draxo-visibility-feedback]')
            button.disabled = true
            feedback.hidden = true

            $.getJSON(button.dataset.draxoVisibilityUrl)
                .done(response => {
                    if (response.success) {
                        refreshReceivedEvaluations(review.dataset.responseId)
                    } else {
                        showFeedback(feedback, response)
                    }
                })
                .fail(() => showFeedback(feedback, {
                    success: false, header: feedback.dataset.error, content: '',
                }))
                .always(() => { button.disabled = false })
        },

        dismissFeedback(button) {
            button.closest('[data-draxo-visibility-feedback]').hidden = true
        },

        selectUtilityGrade(event, option) {
            event.preventDefault()
            const form = option.closest('[data-draxo-utility-form]')
            form.querySelectorAll('[data-draxo-utility-grade]').forEach(candidate => {
                candidate.classList.toggle('active', candidate === option)
            })
            form.elements.utilityGrade.value = option.dataset.draxoUtilityGrade
            form.querySelector('[data-draxo-utility-submit]').hidden = false
            form.querySelector('[data-draxo-utility-feedback]').hidden = true
        },

        submitUtilityGrade(event, form) {
            event.preventDefault()
            const submit = form.querySelector('[data-draxo-utility-submit]')
            const button = submit.querySelector('button')
            const feedback = form.querySelector('[data-draxo-utility-feedback]')
            if (button.disabled || !form.elements.utilityGrade.value) return
            button.disabled = true
            button.classList.add('loading')
            const submittedGrade = form.elements.utilityGrade.value

            $.post(form.action, $(form).serialize())
                .done(response => {
                    submit.hidden = response.success && form.elements.utilityGrade.value === submittedGrade
                    showFeedback(feedback, response)
                    setTimeout(() => { feedback.hidden = true }, 5000)
                })
                .fail(() => showFeedback(feedback, {
                    success: false, header: feedback.dataset.error, content: '',
                }))
                .always(() => {
                    button.disabled = false
                    button.classList.remove('loading')
                })
        },

        openReport(event, button) {
            event.preventDefault()
            const modal = button.closest('[data-draxo-review]').querySelector('[data-draxo-report-modal]')
            updateReportForm(modal.querySelector('form'))
            $(modal).modal({ detachable: false }).modal('show')
        },

        updateReport(input) {
            updateReportForm(input.form)
        },

        requestReportSubmission(button) {
            button.closest('[data-draxo-report-modal]').querySelector('form').requestSubmit()
        },

        submitReport(event, form) {
            event.preventDefault()
            const modal = form.closest('[data-draxo-report-modal]')
            const button = modal.querySelector('[data-draxo-report-submit]')
            const feedback = modal.querySelector('[data-draxo-report-feedback]')
            if (button.disabled || !reportCanSubmit(form)) return
            const responseId = modal.closest('[data-draxo-review]').dataset.responseId
            button.classList.add('loading')
            button.disabled = true
            feedback.hidden = true

            $.post(form.action, $(form).serialize())
                .done(response => {
                    if (response.success) {
                        $(modal).modal('hide', () => refreshReceivedEvaluations(responseId))
                    } else {
                        feedback.textContent = response.header
                        feedback.hidden = false
                    }
                })
                .fail(() => {
                    feedback.textContent = feedback.dataset.error
                    feedback.hidden = false
                })
                .always(() => {
                    button.classList.remove('loading')
                    updateReportForm(form)
                })
        }
    }
})()
