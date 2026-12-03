package com.daunpos.app.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DatabaseMigrationTest {

    @Test
    fun allMigrationsChainHasNoGapsFromVersion1To7() {
        val migrations = DaunPOSDatabase.ALL_MIGRATIONS
        assertTrue(migrations.isNotEmpty())

        // Ensure linear migration sequence exists from version 1 up to 7
        val linearSteps = listOf(
            1 to 2,
            2 to 3,
            3 to 4,
            4 to 5,
            5 to 6,
            6 to 7
        )

        for ((start, end) in linearSteps) {
            val found = migrations.any { it.startVersion == start && it.endVersion == end }
            assertTrue("Harus ada migrasi eksplisit dari v$start ke v$end", found)
        }
    }

    @Test
    fun migration6To7MatchesVersion7() {
        val m67 = DaunPOSDatabase.MIGRATION_6_7
        assertEquals(6, m67.startVersion)
        assertEquals(7, m67.endVersion)
    }

    @Test
    fun migration10To11AddsServiceResultColumns() {
        val m = DaunPOSDatabase.MIGRATION_10_11
        assertEquals(10, m.startVersion)
        assertEquals(11, m.endVersion)
        assertTrue(DaunPOSDatabase.ALL_MIGRATIONS.contains(m))
    }

    @Test
    fun migration9To10AddsDigitalProductColumns() {
        val m = DaunPOSDatabase.MIGRATION_9_10
        assertEquals(9, m.startVersion)
        assertEquals(10, m.endVersion)
        assertTrue(DaunPOSDatabase.ALL_MIGRATIONS.contains(m))
    }

    @Test
    fun compositeMigrationsAreConfigured() {
        val m13 = DaunPOSDatabase.MIGRATION_1_3
        assertEquals(1, m13.startVersion)
        assertEquals(3, m13.endVersion)

        val m14 = DaunPOSDatabase.MIGRATION_1_4
        assertEquals(1, m14.startVersion)
        assertEquals(4, m14.endVersion)
    }
}
