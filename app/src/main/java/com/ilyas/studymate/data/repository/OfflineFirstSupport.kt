package com.ilyas.studymate.data.repository

import com.ilyas.studymate.domain.model.SyncStatus
import java.time.Instant
import java.time.format.DateTimeParseException

enum class ConflictResolution {
    USE_LOCAL,
    USE_REMOTE
}

/**
 * Latest-valid ISO-8601 timestamp wins; ties and unparseable values default to remote (SRS 2.7 / 3.9).
 */
fun resolveTimestampConflict(
    localUpdatedAt: String?,
    remoteUpdatedAt: String?
): ConflictResolution {
    val localInstant = parseInstantOrNull(localUpdatedAt)
    val remoteInstant = parseInstantOrNull(remoteUpdatedAt)
    if (localInstant == null || remoteInstant == null) {
        return ConflictResolution.USE_REMOTE
    }
    return if (localInstant.isAfter(remoteInstant)) {
        ConflictResolution.USE_LOCAL
    } else {
        ConflictResolution.USE_REMOTE
    }
}

private fun parseInstantOrNull(value: String?): Instant? {
    if (value.isNullOrBlank()) return null
    return try {
        Instant.parse(value.trim())
    } catch (_: DateTimeParseException) {
        null
    }
}

/**
 * Reusable offline-first coordination helper for future module repositories.
 */
class OfflineFirstRecordHelper(
    private val connectivityChecker: ConnectivityChecker
) {
    fun canAttemptRemoteSync(): Boolean = connectivityChecker.isOnline()

    fun pendingMutationStatus(hasServerId: Boolean): SyncStatus =
        if (hasServerId) SyncStatus.PENDING_UPDATE else SyncStatus.PENDING_CREATE

    fun resolveConflict(localUpdatedAt: String?, remoteUpdatedAt: String?): ConflictResolution =
        resolveTimestampConflict(localUpdatedAt, remoteUpdatedAt)
}
