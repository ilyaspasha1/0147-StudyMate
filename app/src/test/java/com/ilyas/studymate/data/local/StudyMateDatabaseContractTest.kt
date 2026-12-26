package com.ilyas.studymate.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyMateDatabaseContractTest {
    @Test
    fun definesExactlySevenSrsTablesInForeignKeyOrder() {
        assertEquals(
            listOf(
                "users",
                "courses",
                "assignments",
                "notes",
                "study_schedules",
                "resources",
                "activity_logs"
            ),
            StudyMateDatabaseContract.ALL_TABLE_NAMES
        )
        assertEquals(7, StudyMateDatabaseContract.CREATE_TABLE_STATEMENTS.size)
        assertEquals(StudyMateDatabaseContract.DATABASE_NAME, "studymate.db")
        assertEquals(1, StudyMateDatabaseContract.DATABASE_VERSION)
    }

    @Test
    fun excludesPasswordHashFromLocalUsersTable() {
        assertFalse(StudyMateDatabaseContract.Users.CREATE_TABLE.contains("password", ignoreCase = true))
        assertTrue(StudyMateDatabaseContract.Users.CREATE_TABLE.contains("email TEXT NOT NULL UNIQUE"))
    }

    @Test
    fun enforcesExpectedForeignKeyAndCheckConstraints() {
        assertTrue(StudyMateDatabaseContract.Courses.CREATE_TABLE.contains("ON DELETE CASCADE"))
        assertTrue(StudyMateDatabaseContract.Assignments.CREATE_TABLE.contains("ON DELETE RESTRICT"))
        assertTrue(StudyMateDatabaseContract.Notes.CREATE_TABLE.contains("ON DELETE SET NULL"))
        assertTrue(StudyMateDatabaseContract.StudySchedules.CREATE_TABLE.contains("ON DELETE SET NULL"))
        assertTrue(StudyMateDatabaseContract.StudySchedules.CREATE_TABLE.contains("CHECK(duration > 0)"))
        assertTrue(StudyMateDatabaseContract.Resources.CREATE_TABLE.contains("ON DELETE SET NULL"))
        assertTrue(StudyMateDatabaseContract.ActivityLogs.CREATE_TABLE.contains("ON DELETE RESTRICT"))
    }

    @Test
    fun includesSyncMetadataOnlyOnFiveStudentCrudsTablesAndKeepsActivityLogImmutable() {
        val syncTables = listOf(
            StudyMateDatabaseContract.Courses.CREATE_TABLE,
            StudyMateDatabaseContract.Assignments.CREATE_TABLE,
            StudyMateDatabaseContract.Notes.CREATE_TABLE,
            StudyMateDatabaseContract.StudySchedules.CREATE_TABLE,
            StudyMateDatabaseContract.Resources.CREATE_TABLE
        )
        syncTables.forEach { ddl ->
            assertTrue(ddl.contains("sync_status TEXT NOT NULL"))
            assertTrue(ddl.contains("pending_delete INTEGER NOT NULL"))
        }

        assertFalse(StudyMateDatabaseContract.Users.CREATE_TABLE.contains("sync_status"))
        assertFalse(StudyMateDatabaseContract.ActivityLogs.CREATE_TABLE.contains("sync_status"))
        assertFalse(StudyMateDatabaseContract.ActivityLogs.CREATE_TABLE.contains("updated_at"))
        assertTrue(StudyMateDatabaseContract.CREATE_INDEX_STATEMENTS.isNotEmpty())
    }
}
