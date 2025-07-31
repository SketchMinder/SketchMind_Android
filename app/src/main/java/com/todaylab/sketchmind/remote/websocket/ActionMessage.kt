package com.todaylab.sketchmind.remote.websocket

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator

@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("action")
sealed class ActionMessage {

    @Serializable
    @SerialName("PARTICIPANTS")
    data class Participants(
        val participantList: List<WsParticipant>,
        val currentGameStartTimestamp: Long?
    ) : ActionMessage()

    @Serializable
    @SerialName("JOIN") // 확인 완료
    data class Join(
        val userId: Long,
        val userName: String
    ) : ActionMessage()

    @Serializable
    @SerialName("LEAVE") // 확인 완료
    data class Leave(
        val userId: Long,
        val userName: String
    ) : ActionMessage()

    @Serializable
    @SerialName("CHAT") // 확인 완료
    data class Chat(
        val text: String,
        val senderId: Long,
        val senderName: String
    ) : ActionMessage()

    @Serializable
    @SerialName("TIME_OVER")
    data class TimeOver(val keyWord: String) : ActionMessage()

    @Serializable
    @SerialName("START_GAME") // 확인 완료
    data class StartGame(
        val painterName: String,
        val painterId: Long,
        val keyWord: String,
        val currentGameStartTimestamp: Long
    ) : ActionMessage()

    @Serializable
    @SerialName("END_GAME") // 확인 완료
    data class EndGame(
        val winnerId: Long,
        val winnerName: String,
        val keyWord: String
    ) :
        ActionMessage()

    @Serializable
    @SerialName("CHANGE_HOST") // 확인 완료
    data class ChangeHost(
        val newHostId: Long,
        val newHostName: String
    ) : ActionMessage()

    @Serializable
    @SerialName("LEAVE_PAINTER") // 확인 완료
    data class LeavePainter(val reason: String? = null) : ActionMessage()

    @Serializable
    @SerialName("GAME_OVER") // 확인 완료
    data class GameOver(val reason: String? = null) : ActionMessage()
}
