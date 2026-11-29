package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class AdminAccount(
    val userId: String,
    val displayName: String,
    val email: String,
    val phone: String,
    private val saltHex: String,
    private val hashHex: String
) {
    internal fun saltBytes(): ByteArray = AdminAuthManager.hexToBytes(saltHex)
    internal fun hashBytes(): ByteArray = AdminAuthManager.hexToBytes(hashHex)
}

sealed interface AdminAuthResult {
    data class Success(val session: LocalSession) : AdminAuthResult
    data class InvalidCredentials(val remainingAttempts: Int) : AdminAuthResult
    data class LockedOut(val secondsRemaining: Long) : AdminAuthResult
}

object AdminAuthManager {
    private const val PBKDF2_ITERATIONS = 100_000
    private const val MAX_FAILED_ATTEMPTS = 5
    private const val LOCKOUT_DURATION_MS = 30_000L

    private var failedAttempts = 0
    private var lockoutUntilMs = 0L

    // Stored strictly as per-account salted PBKDF2-HMAC-SHA256 digests (never plaintext)
    private val adminAccounts = listOf(
        AdminAccount(
            userId = "local_admin_ahmed",
            displayName = "Ahmed Ali",
            email = "mayahmed79@gmail.com",
            phone = "+91 93447 88139",
            saltHex = "1be8de0ba59681bd046b2dce90bbe257",
            hashHex = "658acc6082451eca8b62c28087fee586896b4c811e183a9422e2b0336f7f6978"
        ),
        AdminAccount(
            userId = "local_admin_imaya",
            displayName = "Imaya",
            email = "imaya@ivaa.in",
            phone = "+91 98400 10002",
            saltHex = "76ccfc00bc57db398cbbaf8596c7bdab",
            hashHex = "9d089880166e56f7d0d1c43156d11176ff16a676a82b23735d819496eba91752"
        )
    )

    val allAdminUserIds: List<String> = adminAccounts.map { it.userId }

    fun defaultAdminRecords(): List<AdminAccountRecord> = adminAccounts.mapIndexed { idx, acct ->
        AdminAccountRecord(
            id = acct.userId,
            adminId = acct.userId,
            displayName = acct.displayName,
            email = acct.email,
            phone = acct.phone,
            linkedAuthUid = "",
            active = true,
            isPrimary = idx == 0
        )
    }

    suspend fun authenticate(nameInput: String, passwordInput: String): AdminAuthResult =
        withContext(Dispatchers.Default) {
            val now = System.currentTimeMillis()
            if (now < lockoutUntilMs) {
                val secs = ((lockoutUntilMs - now) / 1000L).coerceAtLeast(1L)
                return@withContext AdminAuthResult.LockedOut(secs)
            }

            val normalizedName = nameInput.trim().replace(Regex("\\s+"), " ")
            val matchedAccount = adminAccounts.firstOrNull {
                it.displayName.equals(normalizedName, ignoreCase = true)
            }

            // Always run PBKDF2 even when the name is unknown to avoid timing side-channels
            val targetAccount = matchedAccount ?: adminAccounts.first()
            val computed = pbkdf2HmacSha256(
                password = passwordInput.toCharArray(),
                salt = targetAccount.saltBytes(),
                iterations = PBKDF2_ITERATIONS
            )
            val digestMatches = MessageDigest.isEqual(computed, targetAccount.hashBytes())
            computed.fill(0)

            if (matchedAccount != null && digestMatches) {
                failedAttempts = 0
                lockoutUntilMs = 0L
                AdminAuthResult.Success(
                    LocalSession(
                        userId = matchedAccount.userId,
                        role = UserRole.ADMIN,
                        displayName = matchedAccount.displayName,
                        email = matchedAccount.email,
                        phone = matchedAccount.phone
                    )
                )
            } else {
                failedAttempts += 1
                if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
                    lockoutUntilMs = System.currentTimeMillis() + LOCKOUT_DURATION_MS
                    failedAttempts = 0
                    AdminAuthResult.LockedOut(LOCKOUT_DURATION_MS / 1000L)
                } else {
                    AdminAuthResult.InvalidCredentials(MAX_FAILED_ATTEMPTS - failedAttempts)
                }
            }
        }

    internal fun pbkdf2HmacSha256(
        password: CharArray,
        salt: ByteArray,
        iterations: Int
    ): ByteArray {
        val keyBytes = String(password).toByteArray(Charsets.UTF_8)
        password.fill('\u0000')
        return try {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(keyBytes, "HmacSHA256"))
            val saltBlock = ByteArray(salt.size + 4)
            System.arraycopy(salt, 0, saltBlock, 0, salt.size)
            saltBlock[salt.size + 3] = 1
            var u = mac.doFinal(saltBlock)
            val result = u.copyOf()
            for (i in 1 until iterations) {
                u = mac.doFinal(u)
                for (j in result.indices) {
                    result[j] = (result[j].toInt() xor u[j].toInt()).toByte()
                }
            }
            result
        } finally {
            keyBytes.fill(0)
        }
    }

    internal fun hexToBytes(hex: String): ByteArray {
        val len = hex.length
        val data = ByteArray(len / 2)
        var i = 0
        while (i < len) {
            data[i / 2] = ((Character.digit(hex[i], 16) shl 4) + Character.digit(hex[i + 1], 16)).toByte()
            i += 2
        }
        return data
    }
}
