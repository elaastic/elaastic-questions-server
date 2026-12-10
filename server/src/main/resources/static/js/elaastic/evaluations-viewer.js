async function loadReceivedEvaluations(viewer) {
    const loading = viewer.querySelector('[data-evaluations-loading]')
    const error = viewer.querySelector('[data-evaluations-error]')
    const content = viewer.querySelector('[data-evaluations-content]')

    loading.hidden = false
    error.hidden = true

    try {
        const response = await fetch(viewer.dataset.evaluationsUrl, { redirect: 'error' })
        if (!response.ok) {
            throw new Error(`Evaluation request failed (${response.status})`)
        }
        // Use the same insertion mechanism as the DRAXO viewer to initialize its controls.
        $(content).html(await response.text())
        viewer.dataset.evaluationsLoaded = 'true'
    } catch {
        error.hidden = false
    } finally {
        loading.hidden = true
    }
}

document.addEventListener('toggle', event => {
    const viewer = event.target
    if (viewer.matches('[data-evaluations-url]') && viewer.open && !viewer.dataset.evaluationsLoaded &&
        viewer.querySelector('[data-evaluations-loading]').hidden) {
        loadReceivedEvaluations(viewer)
    }
}, true)
