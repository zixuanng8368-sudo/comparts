package com.example.comparts.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormValidationTest {
    @Test
    fun loginRejectsAllThreeBlankFieldCombinations() {
        for (mask in 1..3) {
            val email = if ((mask and 1) != 0) "  " else "operator@example.com"
            val password = if ((mask and 2) != 0) "" else "testpass123"
            assertNotNull("Blank login combination $mask", loginValidationError(email, password))
        }
    }

    @Test
    fun signupRejectsAllSevenBlankFieldCombinations() {
        for (mask in 1..7) {
            val username = if ((mask and 1) != 0) "  " else "Operator"
            val email = if ((mask and 2) != 0) "" else "operator@example.com"
            val password = if ((mask and 4) != 0) "" else "testpass123"
            assertNotNull("Blank signup combination $mask", signupValidationError(email, password, username))
        }
    }

    @Test
    fun loginAndSignupRejectInvalidEmailAndShortPassword() {
        for (email in listOf("bad", "a@", "a@b", "a@@b.com", "a b@example.com")) {
            assertNotNull(loginValidationError(email, "testpass123"))
            assertNotNull(signupValidationError(email, "testpass123", "Operator"))
        }
        assertNotNull(loginValidationError("operator@example.com", "12345"))
        assertNotNull(signupValidationError("operator@example.com", "12345", "Operator"))
    }

    @Test
    fun validCredentialsAcceptedWithTrimmedEmail() {
        assertNull(loginValidationError(" operator@example.com ", "123456"))
        assertNull(signupValidationError("operator@example.com", "123456", "Operator"))
    }

    @Test
    fun numericInputsRejectInvalidOrNegativeValues() {
        for (price in listOf("", "-0.01", "NaN", "Infinity", "1e999", "abc")) {
            assertTrue(validateInventoryNumbers(price, "1", "1") is InventoryInput.Invalid)
        }
        for (quantity in listOf("", "-1", "1.5", "abc", "2147483648")) {
            assertTrue(validateInventoryNumbers("1.50", quantity, "1") is InventoryInput.Invalid)
        }
        for (threshold in listOf("-1", "1.5", "abc", "2147483648")) {
            assertTrue(validateInventoryNumbers("1.50", "1", threshold) is InventoryInput.Invalid)
        }
        assertTrue(validateInventoryNumbers("1.50", "1", "", -1) is InventoryInput.Invalid)
    }

    @Test
    fun numericInputsAcceptZeroAndOptionalThresholdDefaults() {
        assertEquals(InventoryInput.Valid(0.0, 0, 0), validateInventoryNumbers("0", "0", "0"))
        assertEquals(InventoryInput.Valid(12.50, 3, 0), validateInventoryNumbers(" 12.50 ", "3", ""))
        assertEquals(InventoryInput.Valid(12.50, 3, 2), validateInventoryNumbers("12.50", "3", "", 2))
    }

    @Test
    fun passwordChangeRequiresCurrentNewDifferentAndMatchingPassword() {
        assertNotNull(passwordValidationError("", "newpass123", "newpass123"))
        assertNotNull(passwordValidationError("oldpass123", " ", " "))
        assertNotNull(passwordValidationError("oldpass123", "12345", "12345"))
        assertNotNull(passwordValidationError("oldpass123", "oldpass123", "oldpass123"))
        assertNotNull(passwordValidationError("oldpass123", "newpass123", "wrong"))
        assertNull(passwordValidationError("oldpass123", "newpass123", "newpass123"))
    }

    @Test
    fun accountErrorsAreUserFriendlyAndUnknownErrorsAreNotExposed() {
        assertEquals(
            "Password is required. Please enter a valid password.",
            mapAuthThrowableToMessage(IllegalStateException("missing password"))
        )
        assertEquals(
            "New password must be different from your current password.",
            mapAuthThrowableToMessage(IllegalStateException("same_password"))
        )
        assertTrue(mapAuthThrowableToMessage(IllegalStateException("PROFILE_SYNC_FAILED")).contains("synchronized"))
        assertEquals(
            "The account operation could not be completed. Please try again.",
            mapAuthThrowableToMessage(IllegalStateException("internal unexpected detail"))
        )
    }
}
