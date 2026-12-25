package com.smartgiftcalendar.app.data

import com.smartgiftcalendar.app.data.local.dao.AuditLogDao
import com.smartgiftcalendar.app.data.local.dao.PermissionDao
import com.smartgiftcalendar.app.data.local.dao.RoleDao
import com.smartgiftcalendar.app.data.local.dao.RolePermissionDao
import com.smartgiftcalendar.app.data.local.dao.UserDao
import com.smartgiftcalendar.app.data.local.dao.UserRoleDao
import com.smartgiftcalendar.app.data.local.entity.AuditLog
import com.smartgiftcalendar.app.data.local.entity.Permission
import com.smartgiftcalendar.app.data.local.entity.Role
import com.smartgiftcalendar.app.data.local.entity.User
import com.smartgiftcalendar.app.data.local.PasswordHasher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Repository-layer RBAC operations. Permission checks live here, not only in the UI. */
class RbacRepository(
    private val userDao: UserDao,
    private val roleDao: RoleDao,
    private val permissionDao: PermissionDao,
    private val userRoleDao: UserRoleDao,
    private val rolePermissionDao: RolePermissionDao,
    private val auditLogDao: AuditLogDao
) {
    fun users(): Flow<List<User>> = userDao.observeAll()

    fun roles(): Flow<List<Role>> = roleDao.observeAll()

    fun permissions(): Flow<List<Permission>> = permissionDao.observeAll()

    fun auditLogs(limit: Int = 100): Flow<List<AuditLog>> = auditLogDao.observeRecent(limit)

    suspend fun rolesForUser(userId: Long): List<Role> =
        userRoleDao.roleIdsForUser(userId).mapNotNull { roleDao.getById(it) }

    suspend fun hasPermission(userId: Long, permissionCode: String): Boolean =
        rolePermissionDao.hasPermission(userId, permissionCode) > 0

    suspend fun requirePermission(userId: Long, permissionCode: String): Boolean =
        hasPermission(userId, permissionCode)

    suspend fun addUser(
        actorUserId: Long?,
        name: String,
        email: String,
        password: String,
        roleName: String,
        isActive: Boolean = true
    ): Long {
        if (actorUserId != null && !hasPermission(actorUserId, com.smartgiftcalendar.app.data.local.RbacPermissions.USERS_MANAGE)) return -1L
        val hashed = PasswordHasher.hash(password)
        val user = User(
            name = name.trim(),
            email = email.trim().lowercase(),
            passwordHash = hashed.hash,
            salt = hashed.salt,
            role = roleName,
            isActive = isActive,
            createdAt = System.currentTimeMillis()
        )
        val userId = userDao.insert(user)
        if (userId > 0) {
            roleDao.getByName(roleName)?.let { role ->
                userRoleDao.insert(
                    com.smartgiftcalendar.app.data.local.entity.UserRoleEntity(
                        userId = userId,
                        roleId = role.id
                    )
                )
            }
            audit(actorUserId, "user.add", "user", userId.toString(), "role=$roleName")
        }
        return userId
    }

    suspend fun assignRole(actorUserId: Long?, userId: Long, roleId: Long) {
        if (actorUserId != null && !hasPermission(actorUserId, com.smartgiftcalendar.app.data.local.RbacPermissions.USERS_MANAGE)) return
        userRoleDao.insert(
            com.smartgiftcalendar.app.data.local.entity.UserRoleEntity(userId = userId, roleId = roleId)
        )
        audit(actorUserId, "role.assign", "user", userId.toString(), "roleId=$roleId")
    }

    suspend fun removeRole(actorUserId: Long?, userId: Long, roleId: Long) {
        if (actorUserId != null && !hasPermission(actorUserId, com.smartgiftcalendar.app.data.local.RbacPermissions.USERS_MANAGE)) return
        if (roleDao.getById(roleId)?.name == "admin" && !canDeactivateOrRemoveAdmin(userId)) return
        userRoleDao.delete(userId, roleId)
        audit(actorUserId, "role.remove", "user", userId.toString(), "roleId=$roleId")
    }

    suspend fun createRole(
        actorUserId: Long?,
        name: String,
        permissionCodes: List<String>
    ): Long {
        if (actorUserId != null && !hasPermission(actorUserId, com.smartgiftcalendar.app.data.local.RbacPermissions.ROLES_MANAGE)) return -1L
        val roleId = roleDao.insert(
            Role(name = name.trim(), description = "", createdAt = System.currentTimeMillis())
        )
        if (roleId > 0) {
            permissionCodes.forEach { code ->
                permissionDao.getByCode(code)?.let { permission ->
                    rolePermissionDao.insert(
                        com.smartgiftcalendar.app.data.local.entity.RolePermissionEntity(
                            roleId = roleId,
                            permissionId = permission.id
                        )
                    )
                }
            }
            audit(actorUserId, "role.create", "role", roleId.toString(), "permissions=${permissionCodes.joinToString(",")}")
        }
        return roleId
    }

    suspend fun setActive(actorUserId: Long?, userId: Long, active: Boolean) {
        if (actorUserId != null && !hasPermission(actorUserId, com.smartgiftcalendar.app.data.local.RbacPermissions.USERS_MANAGE)) return
        if (!active && !canDeactivateOrRemoveAdmin(userId)) return
        userDao.getById(userId)?.let { user ->
            userDao.update(user.copy(isActive = active))
            audit(actorUserId, "user.setActive", "user", userId.toString(), "active=$active")
        }
    }

    suspend fun canDeactivateOrRemoveAdmin(userId: Long): Boolean {
        val adminRole = roleDao.getByName("admin") ?: return true
        val activeAdminCount = userDao.getAll().count { user ->
            user.isActive && userRoleDao.hasLink(user.id, adminRole.id) > 0
        }
        val isAdmin = userRoleDao.hasLink(userId, adminRole.id) > 0 ||
            userDao.getById(userId)?.role == "admin"
        if (!isAdmin) return true
        return activeAdminCount > 1
    }

    private suspend fun audit(
        actorUserId: Long?,
        action: String,
        targetType: String,
        targetId: String,
        details: String
    ) {
        try {
            auditLogDao.insert(
                AuditLog(
                    actorUserId = actorUserId,
                    action = action,
                    targetType = targetType,
                    targetId = targetId,
                    details = details,
                    createdAt = System.currentTimeMillis()
                )
            )
        } catch (_: Exception) {
            // Audit logging must not break the management operation.
        }
    }
}

