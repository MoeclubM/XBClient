package moe.telecom.xbclient

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PxBoardLoginRequestTest {
    private val url = "https://panel.example/user/authorize?request=abc123"

    @Test fun keepsRequestAndEncodesProvider() {
        val link = PxBoardLoginRequest("abc123", url, "a+b & c").url.toHttpUrl()
        assertEquals("abc123", link.queryParameter("request"))
        assertEquals("a+b & c", link.queryParameter("provider"))
        assertEquals("xbclient-android", link.queryParameter("client"))
        assertFalse("provider" in PxBoardLoginRequest("abc123", url, null).url.toHttpUrl().queryParameterNames)
    }

    @Test fun onlyExactReturnWakesTheOriginalRequest() {
        val request = PxBoardLoginRequest("abc123", url, null)
        val callback = "xbclient://authorize/complete?request=abc123"
        assertFalse(request.acceptReturn("xbclient://authorize/complete?request=old"))
        assertFalse(request.acceptReturn("xbclient://oauth/complete?request=abc123"))
        assertFalse(request.acceptReturn("$callback&token=ignored"))
        assertTrue(request.wake.tryReceive().isFailure)
        assertTrue(request.acceptReturn(callback))
        assertTrue(request.acceptReturn(callback))
        assertTrue(request.wake.tryReceive().isSuccess)
        assertTrue(request.wake.tryReceive().isFailure)
    }

    @Test(expected = IllegalArgumentException::class)
    fun mismatchedAuthorizationUrlIsRejected() {
        PxBoardLoginRequest("other", url, "github")
    }
}
