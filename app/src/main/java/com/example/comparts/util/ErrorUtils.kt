package com.example.comparts.util

/**
 * Maps common Supabase and network errors to user-friendly messages.
 */
fun mapThrowableToMessage(throwable: Throwable): String {
    val message = throwable.message ?: "An unexpected error occurred."

    return when {
        // Authentication Errors
        message.contains("Invalid login credentials", ignoreCase = true) ->
            "Incorrect email or password. Please try again."

        message.contains("User not found", ignoreCase = true) ->
            "No account found with this email."

        message.contains("Email already registered", ignoreCase = true) ||
                message.contains("already exists", ignoreCase = true) ->
            "This email is already in use. Try logging in or use another email."

        message.contains("Password should be at least", ignoreCase = true) ->
            "Password is too short. It must be at least 6 characters."

        message.contains("Email not confirmed", ignoreCase = true) ->
            "Please confirm your email address before logging in."

        // Database / Postgrest Errors
        message.contains("23505", ignoreCase = true) ->
            "This item (or SKU) already exists in the database."

        message.contains("42501", ignoreCase = true) ->
            "You don't have permission to perform this action."

        // Network Errors
        message.contains("Unable to resolve host", ignoreCase = true) ||
                message.contains("timeout", ignoreCase = true) ->
            "Network connection error. Please check your internet and try again."

        // Password and form validation errors (CR-02)
        message.contains("AUTH_SESSION_REQUIRED", ignoreCase = true) ->
            "Your session has expired. Please log in again."

        message.contains("PROFILE_SYNC_FAILED", ignoreCase = true) ->
            "Account username was updated, but the profile could not be synchronized. Please retry."

        message.contains("missing email or phone", ignoreCase = true) ->
            "Email is required. Please enter your email address."

        message.contains("missing password", ignoreCase = true) ||
        message.contains("requires a valid password", ignoreCase = true) ->
            "Password is required. Please enter a valid password."

        message.contains("same_password", ignoreCase = true) ||
        message.contains("New password should be different", ignoreCase = true) ->
            "New password must be different from your current password."

        message.contains("current_password", ignoreCase = true) ||
        message.contains("current password", ignoreCase = true) ->
            "Could not verify your current password. Please check it and try again."

        message.contains("reauthentication", ignoreCase = true) ||
        message.contains("reauthenticate", ignoreCase = true) ||
        message.contains("nonce", ignoreCase = true) ->
            "For security, please sign in again before changing your password."

        message.contains("validation_failed", ignoreCase = true) ->
            "Please check the required fields and try again."
        // Inventory & Stock Integrity Errors (CR-01)
        message.contains("INSUFFICIENT_STOCK", ignoreCase = true) ->
            "Insufficient stock available to complete this transaction."

        // Generic fallback
        else -> message
    }
}

/** Do not expose unrecognized raw server errors in authentication screens. */
fun mapAuthThrowableToMessage(throwable: Throwable): String {
    val mapped = mapThrowableToMessage(throwable)
    return if (mapped == throwable.message) {
        "The account operation could not be completed. Please try again."
    } else {
        mapped
    }
}
