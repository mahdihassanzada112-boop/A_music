package com.amusic.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class BackupKeyTest {
    @Test
    fun ignoresCaseSpacesAndMilliseconds() {
        assertEquals(backupKey("Song ", "Artist", 200_100), backupKey("song", " ARTIST", 199_800))
    }

    @Test
    fun differentLengthIsADifferentSong() {
        assertNotEquals(backupKey("Song", "A", 200_000), backupKey("Song", "A", 230_000))
    }
}
