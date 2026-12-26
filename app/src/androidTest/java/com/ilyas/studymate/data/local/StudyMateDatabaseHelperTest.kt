package com.ilyas.studymate.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteConstraintException
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StudyMateDatabaseHelperTest {
    private val testDbName = "studymate_schema_test.db"
    private lateinit var helper: StudyMateDatabaseHelper

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(testDbName)
        helper = StudyMateDatabaseHelper(context, testDbName)
    }

    @After
    fun tearDown() {
        helper.close()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(testDbName)
    }

    @Test
    fun enablesForeignKeysAndCreatesAllSevenTables() {
        val db = helper.readableDatabase
        db.rawQuery("PRAGMA foreign_keys", null).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }

        val tables = mutableSetOf<String>()
        db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' AND name != 'android_metadata'",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                tables.add(cursor.getString(0))
            }
        }
        assertEquals(StudyMateDatabaseContract.ALL_TABLE_NAMES.toSet(), tables)
    }

    @Test(expected = SQLiteConstraintException::class)
    fun rejectsAssignmentWithUnknownCourseForeignKey() {
        val db = helper.writableDatabase
        val userId = db.insertOrThrow(
            StudyMateDatabaseContract.Users.TABLE_NAME,
            null,
            ContentValues().apply {
                put(StudyMateDatabaseContract.Users.COL_NAME, "Test Student")
                put(StudyMateDatabaseContract.Users.COL_EMAIL, "student@example.com")
            }
        )
        db.insertOrThrow(
            StudyMateDatabaseContract.Assignments.TABLE_NAME,
            null,
            ContentValues().apply {
                put(StudyMateDatabaseContract.Assignments.COL_USER_ID, userId)
                put(StudyMateDatabaseContract.Assignments.COL_COURSE_ID, 9999L)
                put(StudyMateDatabaseContract.Assignments.COL_TITLE, "Orphan Assignment")
                put(StudyMateDatabaseContract.Assignments.COL_DUE_DATE, "2027-01-15T23:59:00Z")
            }
        )
    }

    @Test(expected = SQLiteConstraintException::class)
    fun rejectsStudyScheduleWithNonPositiveDuration() {
        val db = helper.writableDatabase
        val userId = db.insertOrThrow(
            StudyMateDatabaseContract.Users.TABLE_NAME,
            null,
            ContentValues().apply {
                put(StudyMateDatabaseContract.Users.COL_NAME, "Test Student")
                put(StudyMateDatabaseContract.Users.COL_EMAIL, "schedule@example.com")
            }
        )
        db.insertOrThrow(
            StudyMateDatabaseContract.StudySchedules.TABLE_NAME,
            null,
            ContentValues().apply {
                put(StudyMateDatabaseContract.StudySchedules.COL_USER_ID, userId)
                put(StudyMateDatabaseContract.StudySchedules.COL_TITLE, "Zero Duration Session")
                put(StudyMateDatabaseContract.StudySchedules.COL_SESSION_DATE, "2027-01-10")
                put(StudyMateDatabaseContract.StudySchedules.COL_START_TIME, "09:00")
                put(StudyMateDatabaseContract.StudySchedules.COL_DURATION, 0)
            }
        )
    }
}
