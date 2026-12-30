package com.focusguard.app.domain

/**
 * Validates responsibility task entries per SRS FR-34 (1 to 100 characters).
 */
object TaskValidator {
    const val MIN_LENGTH = 1
    const val MAX_LENGTH = 100

    val QUICK_EXAMPLES = listOf(
        "Complete homework",
        "Help your mother",
        "Clean my room",
        "Finish project slides"
    )

    sealed class ValidationResult {
        data class Valid(val cleanedTitle: String) : ValidationResult()
        data class Invalid(val message: String) : ValidationResult()
    }

    fun validate(rawInput: String): ValidationResult {
        val trimmed = rawInput.trim()
        return when {
            trimmed.length < MIN_LENGTH -> ValidationResult.Invalid("Please enter a short task first.")
            trimmed.length > MAX_LENGTH -> ValidationResult.Invalid("Keep your task within 100 characters.")
            else -> ValidationResult.Valid(trimmed)
        }
    }
}
