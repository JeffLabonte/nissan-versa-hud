package com.jefflabonte.versa_hud.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomSchemaTest {

    @get:Rule
    val migrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    @Test
    fun currentSchemaCanBeCreated() {
        migrationTestHelper.createDatabase(DATABASE_NAME, 1).use { database: SupportSQLiteDatabase ->
            database.query("SELECT COUNT(*) FROM trips").use { cursor ->
                check(cursor.moveToFirst())
            }
        }
    }

    private companion object {
        const val DATABASE_NAME = "versahud_db"
    }
}
