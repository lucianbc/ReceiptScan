package com.lucianbc.receiptscan.infrastructure.dao

import androidx.room.RoomDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class AppDatabaseMigrationsTest {

    @Test
    fun `AppDatabase migrations form contiguous path from versions 1 through 5 to 6`() {
        val container = RoomDatabase.MigrationContainer().apply {
            addMigrations(*AppDatabase.ALL_MIGRATIONS)
        }
        for (startVersion in 1..5) {
            val path = container.findMigrationPath(startVersion, 6)
            assertNotNull("Expected migration path from $startVersion to 6", path)
            assertEquals(6 - startVersion, path!!.size)
        }
    }
}
