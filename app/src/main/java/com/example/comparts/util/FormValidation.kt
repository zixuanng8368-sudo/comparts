package com.example.comparts.util

private val emailPattern = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

/** Only validates input format; Supabase remains responsible for authentication. */
fun loginValidationError(email: String, password: String): String? = when {
    email.isBlank() && password.isBlank() -> "Email and password are required."
    email.isBlank() -> "Email is required."
    password.isBlank() -> "Password is required."
    !emailPattern.matches(email.trim()) -> "Please enter a valid email address."
    password.length < 6 -> "Password must be at least 6 characters."
    else -> null
}

fun signupValidationError(email: String, password: String, username: String): String? {
    val missing = listOfNotNull(
        "Username".takeIf { username.isBlank() },
        "Email".takeIf { email.isBlank() },
        "Password".takeIf { password.isBlank() }
    )
    if (missing.isNotEmpty()) {
        return missing.joinToString(", ") + if (missing.size == 1) " is required." else " are required."
    }
    return loginValidationError(email, password)
}

fun passwordValidationError(current: String, new: String, confirmation: String): String? = when {
    current.isBlank() -> "Current password is required."
    new.isBlank() -> "New password is required."
    new.length < 6 -> "New password must be at least 6 characters."
    new == current -> "New password must be different from your current password."
    new != confirmation -> "New password and confirmation do not match."
    else -> null
}

sealed class InventoryInput {
    data class Valid(val price: Double, val stock: Int, val threshold: Int) : InventoryInput()
    data class Invalid(val message: String) : InventoryInput()
}

/** A blank optional threshold defaults to zero for new items or the existing value for edits. */
fun validateInventoryNumbers(
    price: String,
    stock: String,
    threshold: String,
    defaultThreshold: Int = 0
): InventoryInput {
    val parsedPrice = price.trim().toDoubleOrNull()
    if (parsedPrice == null || !parsedPrice.isFinite() || parsedPrice < 0) {
        return InventoryInput.Invalid("Unit price must be a valid non-negative number.")
    }
    val parsedStock = stock.trim().toIntOrNull()
    if (parsedStock == null || parsedStock < 0) {
        return InventoryInput.Invalid("Current stock must be a non-negative whole number.")
    }
    val parsedThreshold = if (threshold.isBlank()) defaultThreshold else threshold.trim().toIntOrNull()
    if (parsedThreshold == null || parsedThreshold < 0) {
        return InventoryInput.Invalid("Minimum stock level must be a non-negative whole number.")
    }
    return InventoryInput.Valid(parsedPrice, parsedStock, parsedThreshold)
}
