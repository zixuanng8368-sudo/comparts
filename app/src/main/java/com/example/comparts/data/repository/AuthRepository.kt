package com.example.comparts.data.repository

import com.example.comparts.data.remote.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class AuthRepository {
    suspend fun signUp(email: String, password: String, username: String) {
        SupabaseClient.client.auth.signUpWith(Email) {
            this.email = email
            this.password = password
            // Stores the username safely in Supabase Auth metadata
            this.data = buildJsonObject {
                put("username", username)
            }
        }
    }

    suspend fun signIn(email: String, password: String) {
        SupabaseClient.client.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }

    suspend fun signOut() {
        SupabaseClient.client.auth.signOut()
    }

    suspend fun retrieveUser() = SupabaseClient.client.auth.retrieveUserForCurrentSession(updateSession = true)

    fun getCurrentUser() = SupabaseClient.client.auth.currentUserOrNull()

    suspend fun updateUsername(username: String) {
        val userId = getCurrentUser()?.id ?: error("AUTH_SESSION_REQUIRED")
        SupabaseClient.client.auth.updateUser {
            data = buildJsonObject {
                put("username", username)
            }
        }

        // Transaction audit names use public.profiles; restrict the update to this user.
        // Auth and PostgREST are separate requests, so a failed sync must not report success.
        try {
            val profile = SupabaseClient.client.from("profiles").update(mapOf("username" to username)) {
                filter { eq("id", userId) }
                select()
            }.decodeSingleOrNull<JsonObject>()
            check(profile?.get("username")?.jsonPrimitive?.contentOrNull == username)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw IllegalStateException("PROFILE_SYNC_FAILED", e)
        }
    }

    suspend fun updatePassword(oldPassword: String, newPassword: String) {
        check(getCurrentUser() != null) { "AUTH_SESSION_REQUIRED" }
        SupabaseClient.client.auth.updateUser {
            currentPassword = oldPassword
            password = newPassword
        }
    }
}
