package com.maxrave.simpmusic

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Supabase Realtime: calls [changed] whenever one of this account's rows changes on the server. */
internal object RvxRealtime {
    private const val TOPIC = "realtime:rvx-sync"
    private val client by lazy { OkHttpClient.Builder().pingInterval(20, TimeUnit.SECONDS).build() }

    /** Stays connected until the coroutine is cancelled, reconnecting when the line drops. */
    suspend fun listen(
        context: Context,
        changed: () -> Unit,
    ) {
        var wait = 2_000L
        while (true) {
            var socket: WebSocket? = null
            try {
                var token = RvxSync.accessToken(context)
                val user = RvxSync.userId(token)
                val closed = Channel<Unit>(Channel.CONFLATED)
                val request = Request.Builder().url("${RvxSync.BASE}/realtime/v1/websocket?apikey=${RvxSync.KEY}&vsn=1.0.0").build()
                socket =
                    client.newWebSocket(
                        request,
                        object : WebSocketListener() {
                            override fun onOpen(
                                webSocket: WebSocket,
                                response: Response,
                            ) {
                                webSocket.send(join(user, token))
                            }

                            override fun onMessage(
                                webSocket: WebSocket,
                                text: String,
                            ) {
                                val message = runCatching { JSONObject(text) }.getOrNull() ?: return
                                when (message.optString("event")) {
                                    "postgres_changes" -> changed()
                                    // Subscribed: catch up on whatever happened while not connected.
                                    "system" ->
                                        if (message.optJSONObject("payload")?.optString("status") == "ok") {
                                            wait = 2_000L
                                            changed()
                                        } else {
                                            Log.w("RvxRealtime", text)
                                        }
                                    "phx_close", "phx_error" -> closed.trySend(Unit)
                                }
                            }

                            override fun onClosing(
                                webSocket: WebSocket,
                                code: Int,
                                reason: String,
                            ) {
                                closed.trySend(Unit)
                            }

                            override fun onFailure(
                                webSocket: WebSocket,
                                t: Throwable,
                                response: Response?,
                            ) {
                                closed.trySend(Unit)
                            }
                        },
                    )
                var ref = 1
                // Heartbeat until the line closes; the server drops a silent client.
                while (withTimeoutOrNull(25_000) { closed.receive() } == null) {
                    socket.send(message("phoenix", "heartbeat", JSONObject(), ++ref))
                    val fresh = RvxSync.accessToken(context)
                    if (fresh != token) {
                        token = fresh
                        socket.send(message(TOPIC, "access_token", JSONObject().put("access_token", token), ++ref))
                    }
                }
            } catch (e: CancellationException) {
                socket?.cancel()
                throw e
            } catch (e: Exception) {
                Log.w("RvxRealtime", "offline: ${e.message}")
            }
            socket?.cancel()
            delay(wait)
            wait = (wait * 2).coerceAtMost(60_000L)
        }
    }

    private fun message(
        topic: String,
        event: String,
        payload: JSONObject,
        ref: Int,
    ) = JSONObject()
        .put("topic", topic)
        .put("event", event)
        .put("payload", payload)
        .put("ref", ref.toString())
        .put("join_ref", "1")
        .toString()

    private fun join(
        user: String,
        token: String,
    ): String {
        fun table(
            name: String,
            column: String,
        ) = JSONObject().put("event", "*").put("schema", "public").put("table", name).put("filter", "$column=eq.$user")
        val config = JSONObject().put("postgres_changes", JSONArray().put(table("rvx_playlists", "user_id")).put(table("user_data", "id")))
        return message(TOPIC, "phx_join", JSONObject().put("config", config).put("access_token", token), 1)
    }
}
