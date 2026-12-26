package com.ilyas.studymate.data.local

/**
 * Native SQLite schema contract for StudyMate (Room is strictly prohibited by project requirements).
 * Mirrors the 7 SRS entities and backend Sequelize schema, plus offline-first sync metadata on
 * the 5 student-owned CRUDS tables. Password hashes are never stored locally.
 */
object StudyMateDatabaseContract {
    const val DATABASE_NAME: String = "studymate.db"
    const val DATABASE_VERSION: Int = 1

    object Users {
        const val TABLE_NAME = "users"
        const val COL_ID = "id"
        const val COL_SERVER_ID = "server_id"
        const val COL_NAME = "name"
        const val COL_EMAIL = "email"
        const val COL_ROLE = "role"
        const val COL_ACCOUNT_STATUS = "account_status"
        const val COL_CREATED_AT = "created_at"
        const val COL_UPDATED_AT = "updated_at"

        val CREATE_TABLE = """
            CREATE TABLE $TABLE_NAME (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_SERVER_ID INTEGER UNIQUE,
                $COL_NAME TEXT NOT NULL,
                $COL_EMAIL TEXT NOT NULL UNIQUE COLLATE NOCASE,
                $COL_ROLE TEXT NOT NULL DEFAULT 'STUDENT' CHECK($COL_ROLE IN ('STUDENT', 'ADMIN')),
                $COL_ACCOUNT_STATUS TEXT NOT NULL DEFAULT 'ACTIVE' CHECK($COL_ACCOUNT_STATUS IN ('ACTIVE', 'INACTIVE')),
                $COL_CREATED_AT TEXT,
                $COL_UPDATED_AT TEXT
            )
        """.trimIndent()
    }

    object Courses {
        const val TABLE_NAME = "courses"
        const val COL_ID = "id"
        const val COL_SERVER_ID = "server_id"
        const val COL_USER_ID = "user_id"
        const val COL_COURSE_NAME = "course_name"
        const val COL_COURSE_CODE = "course_code"
        const val COL_LECTURER = "lecturer"
        const val COL_SEMESTER = "semester"
        const val COL_DESCRIPTION = "description"
        const val COL_CREATED_AT = "created_at"
        const val COL_UPDATED_AT = "updated_at"
        const val COL_SYNC_STATUS = "sync_status"
        const val COL_PENDING_DELETE = "pending_delete"

        val CREATE_TABLE = """
            CREATE TABLE $TABLE_NAME (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_SERVER_ID INTEGER UNIQUE,
                $COL_USER_ID INTEGER NOT NULL,
                $COL_COURSE_NAME TEXT NOT NULL,
                $COL_COURSE_CODE TEXT NOT NULL,
                $COL_LECTURER TEXT NOT NULL DEFAULT '',
                $COL_SEMESTER TEXT NOT NULL,
                $COL_DESCRIPTION TEXT,
                $COL_CREATED_AT TEXT,
                $COL_UPDATED_AT TEXT,
                $COL_SYNC_STATUS TEXT NOT NULL DEFAULT 'PENDING_CREATE' CHECK($COL_SYNC_STATUS IN ('SYNCED', 'PENDING_CREATE', 'PENDING_UPDATE', 'PENDING_DELETE')),
                $COL_PENDING_DELETE INTEGER NOT NULL DEFAULT 0 CHECK($COL_PENDING_DELETE IN (0, 1)),
                FOREIGN KEY($COL_USER_ID) REFERENCES ${Users.TABLE_NAME}(${Users.COL_ID}) ON DELETE CASCADE
            )
        """.trimIndent()
    }

    object Assignments {
        const val TABLE_NAME = "assignments"
        const val COL_ID = "id"
        const val COL_SERVER_ID = "server_id"
        const val COL_USER_ID = "user_id"
        const val COL_COURSE_ID = "course_id"
        const val COL_TITLE = "title"
        const val COL_DESCRIPTION = "description"
        const val COL_DUE_DATE = "due_date"
        const val COL_STATUS = "status"
        const val COL_ATTACHMENT_REF = "attachment_ref"
        const val COL_CREATED_AT = "created_at"
        const val COL_UPDATED_AT = "updated_at"
        const val COL_SYNC_STATUS = "sync_status"
        const val COL_PENDING_DELETE = "pending_delete"

        val CREATE_TABLE = """
            CREATE TABLE $TABLE_NAME (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_SERVER_ID INTEGER UNIQUE,
                $COL_USER_ID INTEGER NOT NULL,
                $COL_COURSE_ID INTEGER NOT NULL,
                $COL_TITLE TEXT NOT NULL,
                $COL_DESCRIPTION TEXT,
                $COL_DUE_DATE TEXT NOT NULL,
                $COL_STATUS TEXT NOT NULL DEFAULT 'Planned' CHECK($COL_STATUS IN ('Planned', 'In Progress', 'Completed')),
                $COL_ATTACHMENT_REF TEXT,
                $COL_CREATED_AT TEXT,
                $COL_UPDATED_AT TEXT,
                $COL_SYNC_STATUS TEXT NOT NULL DEFAULT 'PENDING_CREATE' CHECK($COL_SYNC_STATUS IN ('SYNCED', 'PENDING_CREATE', 'PENDING_UPDATE', 'PENDING_DELETE')),
                $COL_PENDING_DELETE INTEGER NOT NULL DEFAULT 0 CHECK($COL_PENDING_DELETE IN (0, 1)),
                FOREIGN KEY($COL_USER_ID) REFERENCES ${Users.TABLE_NAME}(${Users.COL_ID}) ON DELETE CASCADE,
                FOREIGN KEY($COL_COURSE_ID) REFERENCES ${Courses.TABLE_NAME}(${Courses.COL_ID}) ON DELETE RESTRICT
            )
        """.trimIndent()
    }

    object Notes {
        const val TABLE_NAME = "notes"
        const val COL_ID = "id"
        const val COL_SERVER_ID = "server_id"
        const val COL_USER_ID = "user_id"
        const val COL_COURSE_ID = "course_id"
        const val COL_TITLE = "title"
        const val COL_CONTENT = "content"
        const val COL_CREATED_AT = "created_at"
        const val COL_UPDATED_AT = "updated_at"
        const val COL_SYNC_STATUS = "sync_status"
        const val COL_PENDING_DELETE = "pending_delete"

        val CREATE_TABLE = """
            CREATE TABLE $TABLE_NAME (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_SERVER_ID INTEGER UNIQUE,
                $COL_USER_ID INTEGER NOT NULL,
                $COL_COURSE_ID INTEGER,
                $COL_TITLE TEXT NOT NULL,
                $COL_CONTENT TEXT NOT NULL,
                $COL_CREATED_AT TEXT,
                $COL_UPDATED_AT TEXT,
                $COL_SYNC_STATUS TEXT NOT NULL DEFAULT 'PENDING_CREATE' CHECK($COL_SYNC_STATUS IN ('SYNCED', 'PENDING_CREATE', 'PENDING_UPDATE', 'PENDING_DELETE')),
                $COL_PENDING_DELETE INTEGER NOT NULL DEFAULT 0 CHECK($COL_PENDING_DELETE IN (0, 1)),
                FOREIGN KEY($COL_USER_ID) REFERENCES ${Users.TABLE_NAME}(${Users.COL_ID}) ON DELETE CASCADE,
                FOREIGN KEY($COL_COURSE_ID) REFERENCES ${Courses.TABLE_NAME}(${Courses.COL_ID}) ON DELETE SET NULL
            )
        """.trimIndent()
    }

    object StudySchedules {
        const val TABLE_NAME = "study_schedules"
        const val COL_ID = "id"
        const val COL_SERVER_ID = "server_id"
        const val COL_USER_ID = "user_id"
        const val COL_COURSE_ID = "course_id"
        const val COL_TITLE = "title"
        const val COL_SESSION_DATE = "session_date"
        const val COL_START_TIME = "start_time"
        const val COL_DURATION = "duration"
        const val COL_STATUS = "status"
        const val COL_CREATED_AT = "created_at"
        const val COL_UPDATED_AT = "updated_at"
        const val COL_SYNC_STATUS = "sync_status"
        const val COL_PENDING_DELETE = "pending_delete"

        val CREATE_TABLE = """
            CREATE TABLE $TABLE_NAME (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_SERVER_ID INTEGER UNIQUE,
                $COL_USER_ID INTEGER NOT NULL,
                $COL_COURSE_ID INTEGER,
                $COL_TITLE TEXT NOT NULL,
                $COL_SESSION_DATE TEXT NOT NULL,
                $COL_START_TIME TEXT NOT NULL,
                $COL_DURATION INTEGER NOT NULL CHECK($COL_DURATION > 0),
                $COL_STATUS TEXT NOT NULL DEFAULT 'Planned' CHECK($COL_STATUS IN ('Planned', 'Completed', 'Cancelled')),
                $COL_CREATED_AT TEXT,
                $COL_UPDATED_AT TEXT,
                $COL_SYNC_STATUS TEXT NOT NULL DEFAULT 'PENDING_CREATE' CHECK($COL_SYNC_STATUS IN ('SYNCED', 'PENDING_CREATE', 'PENDING_UPDATE', 'PENDING_DELETE')),
                $COL_PENDING_DELETE INTEGER NOT NULL DEFAULT 0 CHECK($COL_PENDING_DELETE IN (0, 1)),
                FOREIGN KEY($COL_USER_ID) REFERENCES ${Users.TABLE_NAME}(${Users.COL_ID}) ON DELETE CASCADE,
                FOREIGN KEY($COL_COURSE_ID) REFERENCES ${Courses.TABLE_NAME}(${Courses.COL_ID}) ON DELETE SET NULL
            )
        """.trimIndent()
    }

    object Resources {
        const val TABLE_NAME = "resources"
        const val COL_ID = "id"
        const val COL_SERVER_ID = "server_id"
        const val COL_USER_ID = "user_id"
        const val COL_COURSE_ID = "course_id"
        const val COL_TITLE = "title"
        const val COL_DESCRIPTION = "description"
        const val COL_FILE_NAME = "file_name"
        const val COL_FILE_TYPE = "file_type"
        const val COL_LOCAL_URI = "local_uri"
        const val COL_CREATED_AT = "created_at"
        const val COL_UPDATED_AT = "updated_at"
        const val COL_SYNC_STATUS = "sync_status"
        const val COL_PENDING_DELETE = "pending_delete"

        val CREATE_TABLE = """
            CREATE TABLE $TABLE_NAME (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_SERVER_ID INTEGER UNIQUE,
                $COL_USER_ID INTEGER NOT NULL,
                $COL_COURSE_ID INTEGER,
                $COL_TITLE TEXT NOT NULL,
                $COL_DESCRIPTION TEXT,
                $COL_FILE_NAME TEXT NOT NULL,
                $COL_FILE_TYPE TEXT NOT NULL,
                $COL_LOCAL_URI TEXT NOT NULL,
                $COL_CREATED_AT TEXT,
                $COL_UPDATED_AT TEXT,
                $COL_SYNC_STATUS TEXT NOT NULL DEFAULT 'PENDING_CREATE' CHECK($COL_SYNC_STATUS IN ('SYNCED', 'PENDING_CREATE', 'PENDING_UPDATE', 'PENDING_DELETE')),
                $COL_PENDING_DELETE INTEGER NOT NULL DEFAULT 0 CHECK($COL_PENDING_DELETE IN (0, 1)),
                FOREIGN KEY($COL_USER_ID) REFERENCES ${Users.TABLE_NAME}(${Users.COL_ID}) ON DELETE CASCADE,
                FOREIGN KEY($COL_COURSE_ID) REFERENCES ${Courses.TABLE_NAME}(${Courses.COL_ID}) ON DELETE SET NULL
            )
        """.trimIndent()
    }

    object ActivityLogs {
        const val TABLE_NAME = "activity_logs"
        const val COL_ID = "id"
        const val COL_SERVER_ID = "server_id"
        const val COL_ACTOR_USER_ID = "actor_user_id"
        const val COL_ACTION_TYPE = "action_type"
        const val COL_TARGET_TYPE = "target_type"
        const val COL_TARGET_ID = "target_id"
        const val COL_DESCRIPTION = "description"
        const val COL_CREATED_AT = "created_at"

        val CREATE_TABLE = """
            CREATE TABLE $TABLE_NAME (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_SERVER_ID INTEGER UNIQUE,
                $COL_ACTOR_USER_ID INTEGER NOT NULL,
                $COL_ACTION_TYPE TEXT NOT NULL,
                $COL_TARGET_TYPE TEXT NOT NULL CHECK($COL_TARGET_TYPE IN ('USER', 'COURSE', 'ASSIGNMENT')),
                $COL_TARGET_ID INTEGER NOT NULL,
                $COL_DESCRIPTION TEXT NOT NULL,
                $COL_CREATED_AT TEXT NOT NULL,
                FOREIGN KEY($COL_ACTOR_USER_ID) REFERENCES ${Users.TABLE_NAME}(${Users.COL_ID}) ON DELETE RESTRICT
            )
        """.trimIndent()
    }

    val ALL_TABLE_NAMES: List<String> = listOf(
        Users.TABLE_NAME,
        Courses.TABLE_NAME,
        Assignments.TABLE_NAME,
        Notes.TABLE_NAME,
        StudySchedules.TABLE_NAME,
        Resources.TABLE_NAME,
        ActivityLogs.TABLE_NAME
    )

    val CREATE_TABLE_STATEMENTS: List<String> = listOf(
        Users.CREATE_TABLE,
        Courses.CREATE_TABLE,
        Assignments.CREATE_TABLE,
        Notes.CREATE_TABLE,
        StudySchedules.CREATE_TABLE,
        Resources.CREATE_TABLE,
        ActivityLogs.CREATE_TABLE
    )

    val CREATE_INDEX_STATEMENTS: List<String> = listOf(
        "CREATE INDEX idx_courses_user_id ON ${Courses.TABLE_NAME}(${Courses.COL_USER_ID})",
        "CREATE INDEX idx_courses_sync_status ON ${Courses.TABLE_NAME}(${Courses.COL_SYNC_STATUS})",
        "CREATE INDEX idx_assignments_user_id ON ${Assignments.TABLE_NAME}(${Assignments.COL_USER_ID})",
        "CREATE INDEX idx_assignments_course_id ON ${Assignments.TABLE_NAME}(${Assignments.COL_COURSE_ID})",
        "CREATE INDEX idx_assignments_due_date ON ${Assignments.TABLE_NAME}(${Assignments.COL_DUE_DATE})",
        "CREATE INDEX idx_assignments_sync_status ON ${Assignments.TABLE_NAME}(${Assignments.COL_SYNC_STATUS})",
        "CREATE INDEX idx_notes_user_id ON ${Notes.TABLE_NAME}(${Notes.COL_USER_ID})",
        "CREATE INDEX idx_notes_course_id ON ${Notes.TABLE_NAME}(${Notes.COL_COURSE_ID})",
        "CREATE INDEX idx_notes_sync_status ON ${Notes.TABLE_NAME}(${Notes.COL_SYNC_STATUS})",
        "CREATE INDEX idx_study_schedules_user_id ON ${StudySchedules.TABLE_NAME}(${StudySchedules.COL_USER_ID})",
        "CREATE INDEX idx_study_schedules_course_id ON ${StudySchedules.TABLE_NAME}(${StudySchedules.COL_COURSE_ID})",
        "CREATE INDEX idx_study_schedules_session_date ON ${StudySchedules.TABLE_NAME}(${StudySchedules.COL_SESSION_DATE})",
        "CREATE INDEX idx_study_schedules_sync_status ON ${StudySchedules.TABLE_NAME}(${StudySchedules.COL_SYNC_STATUS})",
        "CREATE INDEX idx_resources_user_id ON ${Resources.TABLE_NAME}(${Resources.COL_USER_ID})",
        "CREATE INDEX idx_resources_course_id ON ${Resources.TABLE_NAME}(${Resources.COL_COURSE_ID})",
        "CREATE INDEX idx_resources_sync_status ON ${Resources.TABLE_NAME}(${Resources.COL_SYNC_STATUS})",
        "CREATE INDEX idx_activity_logs_actor_user_id ON ${ActivityLogs.TABLE_NAME}(${ActivityLogs.COL_ACTOR_USER_ID})",
        "CREATE INDEX idx_activity_logs_target ON ${ActivityLogs.TABLE_NAME}(${ActivityLogs.COL_TARGET_TYPE}, ${ActivityLogs.COL_TARGET_ID})",
        "CREATE INDEX idx_activity_logs_created_at ON ${ActivityLogs.TABLE_NAME}(${ActivityLogs.COL_CREATED_AT})"
    )
}
