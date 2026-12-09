package app.fieldwatch.data

import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateInstallTest {
    @Test
    fun anArchiveAlsoAsksForTheSignatureAndroid10Fills() {
        val flags = packageInfoFlags(archive = true)
        assertTrue(flags and PackageManager.GET_SIGNING_CERTIFICATES.toLong() != 0L)
        @Suppress("DEPRECATION")
        assertTrue(flags and PackageManager.GET_SIGNATURES.toLong() != 0L)
    }

    @Test
    fun anInstalledCopyAsksOnlyForTheCurrentCertificates() {
        assertEquals(
            PackageManager.GET_SIGNING_CERTIFICATES.toLong(),
            packageInfoFlags(archive = false),
        )
    }

    @Test
    fun anEmptySigningListUsesTheOlderSignatures() {
        val older = byteArrayOf(1, 2, 3)
        assertEquals(
            setOf(older.asList()),
            certificateBytes(signing = emptyList(), legacy = listOf(older)),
        )
        assertEquals(
            setOf(older.asList()),
            certificateBytes(signing = null, legacy = listOf(older)),
        )
    }

    @Test
    fun currentCertificatesWinOverTheOlderList() {
        val current = byteArrayOf(9)
        val older = byteArrayOf(1, 2, 3)
        assertEquals(
            setOf(current.asList()),
            certificateBytes(signing = listOf(current), legacy = listOf(older)),
        )
    }

    @Test
    fun noCertificatesStayUnknown() {
        assertNull(certificateBytes(signing = null, legacy = null))
        assertNull(certificateBytes(signing = emptyList(), legacy = emptyList()))
    }
}
