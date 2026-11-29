package com.smartgiftcalendar.app.data.repository

import com.smartgiftcalendar.app.data.local.PasswordHasher
import com.smartgiftcalendar.app.data.local.SessionStore
import com.smartgiftcalendar.app.data.local.dao.UserDao
import com.smartgiftcalendar.app.data.local.entity.User
import com.smartgiftcalendar.app.domain.AuthRules
import com.smartgiftcalendar.app.domain.models.LoginError
import com.smartgiftcalendar.app.domain.models.LoginResult
import com.smartgiftcalendar.app.domain.models.SessionUser
import com.smartgiftcalendar.app.domain.models.SignUpError
import com.smartgiftcalendar.app.domain.models.SignUpResult
import com.smartgiftcalendar.app.domain.models.UserRole
import com.smartgiftcalendar.app.domain.repository_interfaces.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Local authentication backed by [UserDao] and salted password hashes.
 *
 * A successful login or registration writes the account id and role to [SessionStore], so the
 * session is restored when the app starts again.
 */
@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val userDao: UserDao,
    private val sessionStore: SessionStore
) : AuthRepository {

    override val session: Flow<SessionUser?> = sessionStore.session.map { stored ->
        if (stored == null) {
            null
        } else {
            userDao.getById(stored.userId)?.let { user ->
                SessionUser(id = user.id, name = user.name, role = stored.role.toUserRole())
            }
        }
    }

    override suspend fun login(email: String, password: String): LoginResult {
        val user = userDao.getByEmail(email.trim().lowercase())
        if (user == null || !PasswordHasher.verify(password, user.salt, user.passwordHash)) {
            return LoginResult.Failure(LoginError.WRONG_CREDENTIALS)
        }
        startSession(user.id, user.role, user.name)
        return LoginResult.Success
    }

    override suspend fun register(name: String, email: String, password: String): SignUpResult {
        if (password.length < AuthRules.MIN_PASSWORD_LENGTH) {
            return SignUpResult.Failure(SignUpError.SHORT_PASSWORD)
        }

        val normalizedEmail = email.trim().lowercase()
        if (userDao.getByEmail(normalizedEmail) != null) {
            return SignUpResult.Failure(SignUpError.DUPLICATE_EMAIL)
        }

        val hashed = PasswordHasher.hash(password)
        val newUser = User(
            name = name.trim(),
            email = normalizedEmail,
            passwordHash = hashed.hash,
            salt = hashed.salt,
            role = ROLE_USER,
            createdAt = System.currentTimeMillis()
        )
        val userId = userDao.insert(newUser)
        if (userId <= 0) {
            return SignUpResult.Failure(SignUpError.DUPLICATE_EMAIL)
        }
        startSession(userId, ROLE_USER, newUser.name)
        return SignUpResult.Success
    }

    override suspend fun logout() {
        sessionStore.clear()
    }

    private suspend fun startSession(userId: Long, role: String, name: String) {
        sessionStore.save(userId, role)
        // Keep the demo profile in sync so the shop greets the signed-in user.
        FakeRepository.currentUser.value = FakeRepository.currentUser.value.copy(name = name)
    }

    private fun String.toUserRole(): UserRole = when (lowercase()) {
        ROLE_ADMIN -> UserRole.ADMIN
        ROLE_COMPANY -> UserRole.COMPANY
        else -> UserRole.USER
    }

    private companion object {
        const val ROLE_USER = "user"
        const val ROLE_ADMIN = "admin"
        const val ROLE_COMPANY = "company"
    }
}
