package com.incrio.app.domain

/**
 * Pure input validation rules shared across Create/Edit Tracker UI and Widget Configuration.
 */
object TrackerValidation {
    const val MAX_NAME_LENGTH = 16
    const val MAX_COUNT = 999_999_999

    fun validateName(raw: String): String? {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> "Enter a tracker name."
            trimmed.length > MAX_NAME_LENGTH -> "Use up to $MAX_NAME_LENGTH characters."
            else -> null
        }
    }

    fun parseManualCount(raw: String): Result<Int> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a count."))
        }
        val parsed = trimmed.toIntOrNull()
            ?: return Result.failure(IllegalArgumentException("Enter a whole number."))
        if (parsed < 0) {
            return Result.failure(IllegalArgumentException("Count cannot be negative."))
        }
        if (parsed > MAX_COUNT) {
            return Result.failure(IllegalArgumentException("Use a number up to $MAX_COUNT."))
        }
        return Result.success(parsed)
    }
}
