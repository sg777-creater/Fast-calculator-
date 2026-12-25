package com.example.vault

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {

    @Test
    fun verifyCorrectAndIncorrectPins() {
        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hashPin("2580", salt)

        assertTrue(PinHasher.verify("2580", hash, salt))
        assertFalse(PinHasher.verify("2581", hash, salt))
        assertFalse(PinHasher.verify("258", hash, salt))
        assertFalse(PinHasher.verify("25800", hash, salt))
        assertFalse(PinHasher.verify("abcd", hash, salt))
    }

    @Test
    fun differentSaltsProduceDifferentHashes() {
        val salt1 = PinHasher.generateSalt()
        val salt2 = PinHasher.generateSalt()
        val hash1 = PinHasher.hashPin("1234", salt1)
        val hash2 = PinHasher.hashPin("1234", salt2)

        assertFalse(hash1.contentEquals(hash2))
        assertTrue(PinHasher.verify("1234", hash1, salt1))
        assertTrue(PinHasher.verify("1234", hash2, salt2))
        assertFalse(PinHasher.verify("1234", hash1, salt2))
    }
}
