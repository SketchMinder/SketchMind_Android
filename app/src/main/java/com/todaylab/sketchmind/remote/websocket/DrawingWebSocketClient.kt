package com.todaylab.sketchmind.remote.websocket

import android.util.Log
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

interface GameRoomListener {
    fun onClose()
    fun receiveMessage(message: String)
    fun receiveImage(image: ByteString)
}

@Singleton
class DrawingWebSocketClient @Inject constructor() {
    val client = OkHttpClient()
    private var webSocket: WebSocket? = null
    private var listener: GameRoomListener? = null

    private val incomingChannel = Channel<ByteArray>(Channel.BUFFERED)
    val incomingFlow: Flow<ByteArray> = incomingChannel.receiveAsFlow()

    fun setListener(listener: GameRoomListener) {
        this.listener = listener
    }

    fun connect(url: String) {
        val request = Request.Builder().url(url).build()
        webSocket = client.newWebSocket(request, DrawingWebSocketListener())
        Timber.tag("WebSocket").d("WebSocket is connected")
    }

    fun sendImage(data: ByteArray) { // 이미지 전송
        webSocket?.let {
            Timber.tag("WebSocket").d("Sending data: ${data.size} bytes")
            val byteStringData = it.send(ByteString.of(*data))
            Timber.tag("WebSocket").d("Sent data: $byteStringData")
        } ?: Timber.tag("WebSocket").d("WebSocket is not connected")

    }

    fun send(data: String) { // 게임 시작, 채팅
        webSocket?.let {
            val byteStringData = it.send(data)
            Timber.d("WebSocket send: $data")
            Timber.tag("WebSocket").d("Sent data: $byteStringData")
        } ?: Timber.tag("WebSocket").d("WebSocket is not connected")

    }

    fun close() {
        webSocket?.close(1000, "Closing")
        Timber.tag("WebSocket").d("WebSocket is closed")
    }

    private inner class DrawingWebSocketListener : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            super.onOpen(webSocket, response)
            Timber.tag("WebSocket opened").d("WebSocket opened")
        }

        override fun onMessage(webSocket: WebSocket, bytes: ByteString) { // 그림은 이쪽으로
            incomingChannel.trySend(bytes.toByteArray())
            Timber.d("WebSocket onMessage image: ${bytes.toByteArray()}")
            this@DrawingWebSocketClient.listener?.receiveImage(bytes)
        }

        override fun onMessage(webSocket: WebSocket, text: String) { // 그림이 아닌 건 다 이쪽으로. 여기서 내가 action을 파싱해서 쓰면 됨
            super.onMessage(webSocket, text)
            Timber.d("WebSocket onMessage text: $text")
            this@DrawingWebSocketClient.listener?.receiveMessage(text)
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            super.onClosed(webSocket, code, reason)
            Timber.tag("WebSocket Close").d(reason)
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: okhttp3.Response?) {
            super.onFailure(webSocket, t, response)
            Timber.tag("WebSocket Failure").d("$t")
            this@DrawingWebSocketClient.listener?.onClose()
        }
    }
}