package com.amusic.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultCodeTest {
    @Test
    fun pinsMustBeDigitsOfTheRightLength() {
        assertTrue(VaultCode.validPin("1234"))
        assertTrue(VaultCode.validPin("12345678"))
        assertFalse(VaultCode.validPin("123"))
        assertFalse(VaultCode.validPin("123456789"))
        assertFalse(VaultCode.validPin("12a4"))
        assertFalse(VaultCode.validPin("۱۲۳۴"))
    }

    @Test
    fun patternsNeedFourDistinctDots() {
        assertTrue(VaultCode.validPattern(listOf(0, 1, 2, 5)))
        assertFalse(VaultCode.validPattern(listOf(0, 1, 2)))
        assertFalse(VaultCode.validPattern(listOf(0, 1, 1, 2)))
        assertFalse(VaultCode.validPattern(listOf(0, 1, 2, 9)))
        assertEquals("0125", VaultCode.encodePattern(listOf(0, 1, 2, 5)))
    }

    @Test
    fun storedHashChecksTheSecretAndDependsOnTheSalt() {
        val salt = VaultCode.newSalt()
        val stored = VaultCode.hash("4821", salt)
        assertTrue(VaultCode.matches("4821", salt, stored))
        assertFalse(VaultCode.matches("4822", salt, stored))
        assertNotEquals(stored, VaultCode.hash("4821", VaultCode.newSalt()))
        assertFalse(stored.contains("4821"))
    }

    @Test
    fun waitingGrowsAfterFiveFailures() {
        assertEquals(0, VaultCode.lockoutMs(4))
        assertEquals(30_000, VaultCode.lockoutMs(5))
        assertEquals(60_000, VaultCode.lockoutMs(6))
        assertEquals(15 * 60_000L, VaultCode.lockoutMs(50))
    }
}
