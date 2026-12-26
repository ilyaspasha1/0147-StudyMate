package com.ilyas.studymate.domain.model

/**
 * Domain models corresponding to the 7 SRS entities.
 * Password hashes are intentionally excluded from the local User model.
 */
data class User(
    val id: Long = 0L,
    val serverId: Long? = null,
    val name: String,
    val email: String,
    val role: UserRole = UserRole.STUDENT,
    val accountStatus: AccountStatus = AccountStatus.ACTIVE,
    val createdAt: String? = null,
    val updatedAt: String? = null
)

data class Course(
    val id: Long = 0L,
    val serverId: Long? = null,
    val userId: Long,
    val courseName: String,
    val courseCode: String,
    val lecturer: String = "",
    val semester: String,
    val description: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val syncStatus: SyncStatus = SyncStatus.PENDING_CREATE,
    val pendingDelete: Boolean = false
)

data class Assignment(
    val id: Long = 0L,
    val serverId: Long? = null,
    val userId: Long,
    val courseId: Long,
    val title: String,
    val description: String? = null,
    val dueDate: String,
    val status: AssignmentStatus = AssignmentStatus.PLANNED,
    val attachmentRef: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val syncStatus: SyncStatus = SyncStatus.PENDING_CREATE,
    val pendingDelete: Boolean = false
)

data class Note(
    val id: Long = 0L,
    val serverId: Long? = null,
    val userId: Long,
    val courseId: Long? = null,
    val title: String,
    val content: String,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val syncStatus: SyncStatus = SyncStatus.PENDING_CREATE,
    val pendingDelete: Boolean = false
)

data class StudySchedule(
    val id: Long = 0L,
    val serverId: Long? = null,
    val userId: Long,
    val courseId: Long? = null,
    val title: String,
    val sessionDate: String,
    val startTime: String,
    val duration: Int,
    val status: ScheduleStatus = ScheduleStatus.PLANNED,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val syncStatus: SyncStatus = SyncStatus.PENDING_CREATE,
    val pendingDelete: Boolean = false
)

data class Resource(
    val id: Long = 0L,
    val serverId: Long? = null,
    val userId: Long,
    val courseId: Long? = null,
    val title: String,
    val description: String? = null,
    val fileName: String,
    val fileType: String,
    val localUri: String,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val syncStatus: SyncStatus = SyncStatus.PENDING_CREATE,
    val pendingDelete: Boolean = false
)

data class ActivityLog(
    val id: Long = 0L,
    val serverId: Long? = null,
    val actorUserId: Long,
    val actionType: String,
    val targetType: ActivityTargetType,
    val targetId: Long,
    val description: String,
    val createdAt: String
)
