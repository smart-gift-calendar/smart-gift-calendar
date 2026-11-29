package com.smartgiftcalendar.app.domain.repository_interfaces

import com.smartgiftcalendar.app.domain.models.LoginResult
import com.smartgiftcalendar.app.domain.models.SessionUser
import com.smartgiftcalendar.app.domain.models.SignUpResult
import kotlinx.coroutines.flow.Flow

/**
 * Authentication and session contract.
 *
 * The domain and presentation layers depend only on this interface; the data layer supplies the
 * implementation through Hilt.
 */
interface AuthRepository {

    /** The saved session, or null when nobody is signed in or the account no longer exists. */
    val session: Flow<SessionUser?>

    /** Verifies the credentials and starts a session on success. */
    suspend fun login(email: String, password: String): LoginResult

    /** Creates a normal user account and signs it in. */
    suspend fun register(name: String, email: String, password: String): SignUpResult

    /** Clears the saved session. */
    suspend fun logout()
}
