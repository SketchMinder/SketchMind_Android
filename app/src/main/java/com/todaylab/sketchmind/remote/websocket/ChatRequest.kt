package com.todaylab.sketchmind.remote.websocket

import kotlinx.serialization.Serializable

@Serializable
data class SendChatDto (
    val action: RequestAction,
    val text: String,
)

@Serializable
data class StartGameDto (
    val action: RequestAction // START_GAME
)

@Serializable
enum class RequestAction {
    SEND_CHAT,
    START_GAME,
    SCREEN_SHARE // 앱에서 보낼때 byte array와 메세지 구분 짓는지 확인
}