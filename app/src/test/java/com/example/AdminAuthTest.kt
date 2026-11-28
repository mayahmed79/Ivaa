package com.example

import com.example.data.AdminAuthManager
import com.example.data.AdminAuthResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminAuthTest {
    @Test
    fun pbkdf2HmacSha256MatchesRfcVector() {
        // Standard PBKDF2-HMAC-SHA256 test vector: password="password", salt="salt", c=2, dkLen=32
        val expectedHex = "ae4d0c95af6b46d32d0adff928f06dd02a303f8ef3c251dfd6e2d85a95474c43"
        val actual = AdminAuthManager.pbkdf2HmacSha256(
            password = "password".toCharArray(),
            salt = "salt".toByteArray(Charsets.UTF_8),
            iterations = 2
        )
        assertArrayEquals(AdminAuthManager.hexToBytes(expectedHex), actual)
    }

    @Test
    fun unknownAdminAndWrongPasswordAreRejected() = runTest {
        val unknown = AdminAuthManager.authenticate("Unknown Admin", "wrong")
        assertTrue(unknown is AdminAuthResult.InvalidCredentials)

        val wrongPass = AdminAuthManager.authenticate("Ahmed Ali", "wrong_pass")
        assertTrue(wrongPass is AdminAuthResult.InvalidCredentials)
    }
}
