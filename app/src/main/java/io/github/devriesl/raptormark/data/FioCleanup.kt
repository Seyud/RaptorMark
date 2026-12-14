package io.github.devriesl.raptormark.data

// Preserve the primary failure, while attempting both cleanup operations.
internal fun <T> withFioCleanup(
    unregister: () -> Unit,
    deleteFile: () -> Unit,
    block: () -> T
): T {
    var failure: Throwable? = null
    try {
        return block()
    } catch (t: Throwable) {
        failure = t
        throw t
    } finally {
        var cleanupFailure: Throwable? = null
        for (cleanup in listOf<() -> Unit>({ unregister() }, { deleteFile() })) {
            try {
                cleanup()
            } catch (t: Throwable) {
                val primary = failure ?: cleanupFailure
                if (primary == null) cleanupFailure = t
                else if (primary !== t) primary.addSuppressed(t)
            }
        }
        cleanupFailure?.let { throw it }
    }
}
