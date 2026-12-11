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
        // Use the same insertion mechanism as the DRAXO viewer to initialize its controls.
        $(content).html(await response.text())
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

document.addEventListener('toggle', event => {
    const viewer = event.target
    if (viewer.matches('[data-evaluations-url]') && viewer.open && !viewer.dataset.evaluationsLoaded &&
        viewer.querySelector('[data-evaluations-loading]').hidden) {
        loadReceivedEvaluations(viewer)
    }
}, true)
