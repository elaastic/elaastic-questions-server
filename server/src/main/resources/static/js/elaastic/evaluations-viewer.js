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
        content.innerHTML = await response.text()
    } catch {
        error.hidden = false
    } finally {
        loading.hidden = true
    }
}

document.querySelectorAll('[data-evaluations-url]').forEach(loadReceivedEvaluations)
