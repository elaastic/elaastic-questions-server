async function loadReceivedEvaluations(viewer) {
    const loading = viewer.querySelector('[data-evaluations-loading]')
    const error = viewer.querySelector('[data-evaluations-error]')
    const content = viewer.querySelector('[data-evaluations-content]')

    loading.hidden = false
    error.hidden = true

    try {
        const url = new URL(viewer.dataset.evaluationsUrl, location.href)
        if (new URLSearchParams(location.search).get('hideName')) {
            url.searchParams.set('hideName', 'true')
        }
        const response = await fetch(url, { redirect: 'error' })
        if (!response.ok) {
            throw new Error(`Evaluation request failed (${response.status})`)
        }
        content.innerHTML = await response.text()
        updateReviewerLabels(content)
        if (content.clientWidth < 900) {
            content.querySelectorAll('.ui.mini.steps').forEach(steps => steps.classList.add('vertical'))
        }
        viewer.dataset.evaluationsLoaded = 'true'
    } catch {
        error.hidden = false
    } finally {
        loading.hidden = true
    }
}

function refreshReceivedEvaluations(responseId) {
    document.querySelectorAll('[data-evaluation-response-id]').forEach(viewer => {
        if (viewer.dataset.evaluationResponseId === String(responseId)) {
            delete viewer.dataset.evaluationsLoaded
            if (viewer.open) {
                loadReceivedEvaluations(viewer)
            }
        }
    })
}

$(document).on('click', '[data-evaluations-retry]', function () {
    loadReceivedEvaluations(this.closest('[data-evaluations-url]'))
})

document.addEventListener('toggle', event => {
    const viewer = event.target
    if (viewer.matches('[data-evaluations-url]') && viewer.open && !viewer.dataset.evaluationsLoaded &&
        viewer.querySelector('[data-evaluations-loading]').hidden) {
        loadReceivedEvaluations(viewer)
    }
}, true)

const checkedEvaluationViewers = new WeakSet()

async function checkReceivedEvaluations(viewer) {
    if (checkedEvaluationViewers.has(viewer)) return
    checkedEvaluationViewers.add(viewer)

    try {
        const response = await fetch(viewer.dataset.evaluationsUrl, { method: 'HEAD', redirect: 'error' })
        viewer.hidden = response.status !== 200
    } catch {
        checkedEvaluationViewers.delete(viewer)
    }
}

const evaluationViewers = '[data-evaluations-url]'
document.querySelectorAll(evaluationViewers).forEach(checkReceivedEvaluations)
new MutationObserver(records => {
    for (const record of records) {
        for (const node of record.addedNodes) {
            if (node instanceof Element) {
                if (node.matches(evaluationViewers)) checkReceivedEvaluations(node)
                node.querySelectorAll(evaluationViewers).forEach(checkReceivedEvaluations)
            }
        }
    }
}).observe(document, { childList: true, subtree: true })

function updateReviewerLabels(container) {
    const hideName = new URLSearchParams(location.search).get('hideName') === 'true'
    container.querySelectorAll('[data-reviewer-number]').forEach(label => {
        const { reviewerName, reviewerNumber } = label.dataset
        label.textContent = hideName ? reviewerNumber : (reviewerName ?? reviewerNumber)
    })
}

$(window).on('hideNamesToggle', () => updateReviewerLabels(document))
