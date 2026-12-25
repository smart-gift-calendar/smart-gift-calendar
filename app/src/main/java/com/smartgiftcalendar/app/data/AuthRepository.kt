package com.smartgiftcalendar.app.data

import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.data.local.PasswordHasher
import com.smartgiftcalendar.app.data.model.ROLE_SELLER
import com.smartgiftcalendar.app.data.local.dao.UserDao
import com.smartgiftcalendar.app.data.local.entity.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Roles stored in the users table. The app has three main panels: USER, ADMIN and COMPANY.
 * SELLER is kept as a real internal role for compatibility; it uses the USER panel shell while
 * retaining its own role and repository permissions.
 */
enum class UserRole(
    val labelRes: Int,
    val panelTitleRes: Int,
    val panelSubtitleRes: Int
) {
    USER(
        labelRes = R.string.role_user,
        panelTitleRes = R.string.panel_user_title,
        panelSubtitleRes = R.string.panel_user_subtitle
    ),
    ADMIN(
        labelRes = R.string.role_admin,
        panelTitleRes = R.string.panel_admin_title,
        panelSubtitleRes = R.string.panel_admin_subtitle
    ),
    COMPANY(
        labelRes = R.string.role_company,
        panelTitleRes = R.string.panel_company_title,
        panelSubtitleRes = R.string.panel_company_subtitle
    ),
    SELLER(
        labelRes = R.string.role_seller,
        // SELLER keeps its real role and permissions but uses the USER panel shell.
        panelTitleRes = R.string.panel_user_title,
        panelSubtitleRes = R.string.panel_user_subtitle
    );

    fun canAccessAdminPanel(): Boolean = this == ADMIN

    fun canAccessCompanyPanel(): Boolean = this == COMPANY

    /** Every signed-in account can use the shared seller service from its account menu. */
    fun canUseSellerService(): Boolean = true
}

/** The signed-in account, resolved from the saved session and the users table. */
data class SessionUser(
    val id: Long,
    val name: String,
    val role: UserRole,
    val roles: Set<UserRole> = setOf(role)
)

/** Why a login attempt failed. */
enum class LoginError { WRONG_CREDENTIALS }

/** Why a sign-up attempt failed. */
enum class SignUpError {
    SHORT_PASSWORD,
    DUPLICATE_EMAIL
}

sealed interface LoginResult {
    data object Success : LoginResult
    data class Failure(val error: LoginError) : LoginResult
}

sealed interface SignUpResult {
    data object Success : SignUpResult
    data class Failure(val error: SignUpError) : SignUpResult
}

/**
 * Local authentication backed by [UserDao] and salted password hashes.
 *
 * A successful login or registration writes the account id and role to [SessionStore], so the
 * session is restored when the app starts again.
 */
class AuthRepository(
    private val userDao: UserDao,
    private val sessionStore: SessionStore,
    private val roleDao: com.smartgiftcalendar.app.data.local.dao.RoleDao? = null,
    private val userRoleDao: com.smartgiftcalendar.app.data.local.dao.UserRoleDao? = null
) {

    /** The saved session, or null when nobody is signed in or the account no longer exists. */
    val session: Flow<SessionUser?> = sessionStore.session.map { stored ->
        if (stored == null) {
            null
        } else {
            userDao.getById(stored.userId)?.let { user ->
                val roles = if (roleDao != null && userRoleDao != null) {
                    userRoleDao.roleIdsForUser(user.id)
                        .mapNotNull { roleId -> roleDao.getById(roleId)?.name?.toUserRole() }
                        .toSet()
                        .ifEmpty { setOf(stored.role.toUserRole()) }
                } else {
                    setOf(stored.role.toUserRole())
                }
                SessionUser(
                    id = user.id,
                    name = user.name,
                    role = stored.role.toUserRole(),
                    roles = roles
                )
            }
        }
    }

    /** Verifies [password] against the salted hash stored for [email]. */
    suspend fun login(email: String, password: String): LoginResult {
        val user = userDao.getByEmail(email.trim().lowercase())
        if (user == null || !user.isActive || !PasswordHasher.verify(password, user.salt, user.passwordHash)) {
            return LoginResult.Failure(LoginError.WRONG_CREDENTIALS)
        }
        startSession(user.id, user.role)
        return LoginResult.Success
    }

    /** Creates a normal user account, rejecting duplicate emails and short passwords. */
    suspend fun register(name: String, email: String, password: String): SignUpResult {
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
        startSession(userId, ROLE_USER)
        return SignUpResult.Success
    }

    /** Clears the saved session; the next app start shows the login screen. */
    suspend fun logout() {
        sessionStore.clear()
    }

    private suspend fun startSession(userId: Long, role: String) {
        sessionStore.save(userId, role)
    }

    private fun String.toUserRole(): UserRole = when (lowercase()) {
        ROLE_ADMIN -> UserRole.ADMIN
        ROLE_COMPANY -> UserRole.COMPANY
        ROLE_SELLER -> UserRole.SELLER
        else -> UserRole.USER
    }

    private companion object {
        const val ROLE_USER = "user"
        const val ROLE_ADMIN = "admin"
        const val ROLE_COMPANY = "company"
    }
}
