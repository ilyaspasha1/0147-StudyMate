package com.ilyas.studymate.domain.model

enum class UserRole(val wireValue: String) {
    STUDENT("STUDENT"),
    ADMIN("ADMIN");

    companion object {
        fun fromWireValue(value: String?): UserRole =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: STUDENT
    }
}

enum class AccountStatus(val wireValue: String) {
    ACTIVE("ACTIVE"),
    INACTIVE("INACTIVE");

    companion object {
        fun fromWireValue(value: String?): AccountStatus =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: ACTIVE
    }
}

enum class AssignmentStatus(val wireValue: String) {
    PLANNED("Planned"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed");

    companion object {
        fun fromWireValue(value: String?): AssignmentStatus =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: PLANNED
    }
}

enum class ScheduleStatus(val wireValue: String) {
    PLANNED("Planned"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromWireValue(value: String?): ScheduleStatus =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: PLANNED
    }
}

enum class ActivityTargetType(val wireValue: String) {
    USER("USER"),
    COURSE("COURSE"),
    ASSIGNMENT("ASSIGNMENT");

    companion object {
        fun fromWireValue(value: String?): ActivityTargetType =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: USER
    }
}

enum class SyncStatus(val wireValue: String) {
    SYNCED("SYNCED"),
    PENDING_CREATE("PENDING_CREATE"),
    PENDING_UPDATE("PENDING_UPDATE"),
    PENDING_DELETE("PENDING_DELETE");

    companion object {
        fun fromWireValue(value: String?): SyncStatus =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: PENDING_CREATE
    }
}
