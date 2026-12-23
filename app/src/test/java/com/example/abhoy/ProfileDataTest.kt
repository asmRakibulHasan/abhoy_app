package com.example.abhoy

import com.example.abhoy.data.Contact
import com.example.abhoy.data.Profile
import com.example.abhoy.data.ProfileStore
import com.example.abhoy.data.Vault
import com.example.abhoy.data.normalizePhone
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.GeneralSecurityException
import javax.crypto.spec.SecretKeySpec

class ProfileDataTest {
    @get:Rule
    val temporary = TemporaryFolder()

    private val key = SecretKeySpec(ByteArray(32) { it.toByte() }, "AES")
    private val vault by lazy { Vault(temporary.root) { key } }

    @Test
    fun acceptsBangladeshMobileNumbers() {
        listOf("01712345678", "+8801712345678", "8801712345678", "01712-345 678", "০১৭১২৩৪৫৬৭৮").forEach {
            assertEquals(it, "+8801712345678", normalizePhone(it))
        }
    }

    @Test
    fun rejectsOtherNumbers() {
        listOf("", "999", "0171234567", "017123456789", "01212345678", "0212345678", "+14155550123", "abc").forEach {
            assertNull(it, normalizePhone(it))
        }
    }

    @Test
    fun onlyStartedContactsNeedANumber() {
        assertFalse(Contact().hasPhoneError)
        assertTrue(Contact(name = "A").hasPhoneError)
        assertFalse(Contact(phone = "01712345678").hasPhoneError)
    }

    @Test
    fun profileSurvivesSaveAndIsNotReadableOnDisk() = runBlocking {
        val profile = Profile(fullName = "Test Person", allergies = "Penicillin")
        val store = ProfileStore(vault)
        assertNull(store.load())
        store.save(profile)
        assertEquals(profile, store.load())
        assertFalse("Penicillin" in File(temporary.root, "profile").readBytes().decodeToString())
    }

    @Test
    fun changedOrSwappedFilesAreRejected() {
        vault.write("a", "secret".toByteArray())
        val file = File(temporary.root, "a")
        file.copyTo(File(temporary.root, "b"))
        assertThrows(GeneralSecurityException::class.java) { vault.read("b") }

        file.writeBytes(file.readBytes().also { it[it.lastIndex] = (it.last() + 1).toByte() })
        assertThrows(GeneralSecurityException::class.java) { vault.read("a") }
    }
}
