package moe.telecom.xbclient

import kotlinx.coroutines.channels.Channel
import okhttp3.HttpUrl.Companion.toHttpUrl

internal const val PX_AUTH_SCHEME = "xbclient"

/** One browser request. Only the original polling coroutine ever exchanges the proof. */
internal class PxBoardLoginRequest(
    val id: String,
    authorizationUrl: String,
    providerId: String?,
) {
    private val endpoint = authorizationUrl.toHttpUrl()
    init {
        require(id.isNotBlank() && endpoint.queryParameter("request") == id) { "授权申请编号不匹配" }
    }

    val url = endpoint.newBuilder()
        .setQueryParameter("client", "xbclient-android")
        .apply { if (providerId != null) setQueryParameter("provider", providerId) }
        .build().toString()

    val wake = Channel<Unit>(Channel.CONFLATED)

    fun acceptReturn(uri: String): Boolean {
        // A deep link only wakes the active poll. It cannot supply a token or replace the request.
        if (uri != "$PX_AUTH_SCHEME://authorize/complete?request=$id") return false
        return wake.trySend(Unit).isSuccess
    }
}
