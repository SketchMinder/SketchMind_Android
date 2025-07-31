package com.todaylab.sketchmind.presentation.game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.todaylab.sketchmind.core.DataResource
import com.todaylab.sketchmind.core.UserPreferenceManager
import com.todaylab.sketchmind.core.toFormattedDateTime
import com.todaylab.sketchmind.presentation.BaseViewModel
import com.todaylab.sketchmind.remote.websocket.ActionMessage
import com.todaylab.sketchmind.remote.websocket.DrawingWebSocketClient
import com.todaylab.sketchmind.remote.websocket.GameRoomListener
import com.todaylab.sketchmind.remote.websocket.RequestAction
import com.todaylab.sketchmind.remote.websocket.SendChatDto
import com.todaylab.sketchmind.remote.websocket.StartGameDto
import com.todaylab.sketchmind.remote.websocket.WsParticipant
import com.todaylab.sketchmind.ui.model.GameState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okio.ByteString
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class GameViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val userPreferenceManager: UserPreferenceManager,
) : BaseViewModel<DataResource<GameViewModel>>(savedStateHandle) {

    private val _game: MutableStateFlow<DataResource<GameViewModel>> =
        MutableStateFlow(DataResource.loading())
    override val screenModel = _game.asStateFlow()

    val drawingWebSocketClient = DrawingWebSocketClient()

    private val _participantList = MutableStateFlow<List<WsParticipant>>(emptyList())
    val participantList: StateFlow<List<WsParticipant>> = _participantList
    private val _chatList =
        MutableStateFlow<List<Pair<String, String>>>(emptyList()) // userName to message
    val chatList: StateFlow<List<Pair<String, String>>> = _chatList
    private val _receivedImageBytes = MutableStateFlow<ByteArray?>(null)
    val receivedImageBytes: StateFlow<ByteArray?> = _receivedImageBytes
    private val _keyword = MutableStateFlow<String>("")
    val keyword: StateFlow<String> = _keyword
    private val _hostId = MutableStateFlow<Long>(0)
    val hostId: StateFlow<Long> = _hostId
    var myUserId: Long = 0
    private val _currentTurnIndex = MutableStateFlow(0)
    val currentTurnIndex: StateFlow<Int> = _currentTurnIndex
    private val _globalIndex = MutableStateFlow(0)
    val globalIndex: StateFlow<Int> = _globalIndex
    private val _questionerId = MutableStateFlow<Long>(0)
    val questionerId: StateFlow<Long> = _questionerId
    private val _isMyAnswerCorrect = MutableStateFlow<Boolean>(false)
    val isMyAnswerCorrect: StateFlow<Boolean> = _isMyAnswerCorrect
    private val _isPainter = MutableStateFlow<Boolean>(false)
    val isPainter: StateFlow<Boolean> = _isPainter
    private val _isTimeOut = MutableStateFlow<Boolean>(false)
    val isTimeOut: StateFlow<Boolean> = _isTimeOut
    private val _gameState = MutableStateFlow(GameState.WAITING)
    val gameState: StateFlow<GameState> = _gameState
    private val _errorReason = MutableStateFlow<String?>(null)
    val errorReason: StateFlow<String?> = _errorReason
    private val _isPainterChanged = MutableStateFlow<Boolean>(false)
    val isPainterChanged: StateFlow<Boolean> = _isPainterChanged
    private val _gameStartTime = MutableStateFlow<Long>(0)
    val gameStartTime: StateFlow<Long> = _gameStartTime

    init {
        viewModelScope.launch {
            myUserId = userPreferenceManager.getUserId()
            Timber.d("내 이름은: $myUserId")
        }
    }

    val listener = object : GameRoomListener {
        override fun onClose() {
            // 웹소켓 연결 끊겼을 떄
        }

        override fun receiveMessage(message: String) {
            // 이벤트 메세지 받았을 때
            Timber.d("채팅 메세지 리스너: $message")
            parseActionMessage(message)
        }

        override fun receiveImage(image: ByteString) {
            // 이미지 받았을 때
            val byteArrayImage = image.toByteArray()
            _receivedImageBytes.value = byteArrayImage
            Timber.d("receivedImageBytes 1: ${_receivedImageBytes.value}")
        }

    }

    suspend fun joinRoom(roomId: Int) {
        val userId = userPreferenceManager.getUserId()
        drawingWebSocketClient.setListener(listener)

        if (roomId > 0 && userId > 0) {
            Timber.d("roomId: $roomId, userId: $userId")
            drawingWebSocketClient.connect("ws://43.201.107.11:8080/ws?userId=$userId&roomId=$roomId")
        }
    }

    suspend fun sendImage(image: ByteArray) {
        drawingWebSocketClient.sendImage(image)
    }

    suspend fun startGame() {
        val data = Json.encodeToString(StartGameDto(RequestAction.START_GAME))
        drawingWebSocketClient.send(data)
    }

    suspend fun sendChat(chat: String) {
        val data = Json.encodeToString(SendChatDto(RequestAction.SEND_CHAT, chat))
        drawingWebSocketClient.send(data)
    }

    fun closeWebsocket() {
        drawingWebSocketClient.close()
    }

    private fun parseActionMessage(message: String) {
        try {
            val actionMessage = Json.decodeFromString<ActionMessage>(message)
            when (actionMessage) {
                is ActionMessage.Participants -> handleParticipants(actionMessage)
                is ActionMessage.Join -> handleJoin(actionMessage)
                is ActionMessage.Leave -> handleLeave(actionMessage)
                is ActionMessage.Chat -> handleChat(actionMessage)
                is ActionMessage.StartGame -> handleStartGame(actionMessage)
                is ActionMessage.EndGame -> handleEndGame(actionMessage)
                is ActionMessage.ChangeHost -> handleChangeHost(actionMessage)
                is ActionMessage.TimeOver -> handleTimeOver(actionMessage)
                is ActionMessage.LeavePainter -> handleLeavePainter(actionMessage)
                is ActionMessage.GameOver -> handleGameOver(actionMessage)
            }
        } catch (e: SerializationException) {
            val jsonObject = Json.parseToJsonElement(message).jsonObject
            val actionString = jsonObject["action"]?.jsonPrimitive?.content

            if (actionString == null) {
                Timber.w("⚠️ action이 없음, reason: ${jsonObject["reason"]}")
            } else {
                Timber.w("⚠️ 알 수 없는 action 값: $actionString, error: $e")
            }

            val reason = jsonObject["reason"]?.jsonPrimitive?.content
            reason?.let { handleErrorReason(it) }
        } catch (e: Exception) {
            Timber.d("❌ 메시지 파싱 실패: ${e.message}")
        }


//            val eventAction = try {
//                EventAction.valueOf(actionString)
//            } catch (e: IllegalArgumentException) {
//                Timber.w("알 수 없는 action 문자열: $actionString, error: $e")
//                return
//            }
//            when (eventAction) {
//                EventAction.PARTICIPANTS -> {
//                    val dto = Json.decodeFromString<WsPartiEventMessageDto>(message)
//                    handleParticipants(dto)
//                }
//
//                EventAction.JOIN -> {
//                    val dto = Json.decodeFromString<WsJoinEventMessageDto>(message)
//                    handleJoin(dto)
//                }
//
//                EventAction.LEAVE -> {
//                    val dto = Json.decodeFromString<WsLeaveEventMessageDto>(message)
//                    handleLeave(dto)
//                }
//
//                EventAction.CHAT -> {
//                    val dto = Json.decodeFromString<WsChatEventMessageDto>(message)
//                    handleChat(dto)
//                }
//
//                EventAction.START_GAME -> {
//                    val dto = Json.decodeFromString<WsStartGameEventMessageDto>(message)
//                    handleStartGame(dto)
//                }
//
//                EventAction.END_GAME -> {
//                    val dto = Json.decodeFromString<WsEndGameEventMessageDto>(message)
//                    handleEndGame(dto)
//                }
//
//                EventAction.CHANGE_HOST -> {
//                    val dto = Json.decodeFromString<WsChangeHostMessageDto>(message)
//                    handleChangeHost(dto)
//                }
//
//                EventAction.TIME_OVER -> {
//                    val dto = Json.decodeFromString<WsTimeOverMessageDto>(message)
//                    handleTimeOver(dto)
//                }
//
//                EventAction.LEAVE_PAINTER -> {
//                    val dto = Json.decodeFromString<WsExitMessageDto>(message)
//                    handleLeavePainter(dto)
//                }
//
//                EventAction.GAME_OVER -> {
//                    val dto = Json.decodeFromString<WsExitMessageDto>(message)
//                    handleGameOver(dto)
//                }
//            }
//        } catch (e: Exception) {
//            Timber.d("❌ 메시지 파싱 실패: ${e.message}")
//        }
    }


    private fun handleParticipants(dto: ActionMessage.Participants) {
        dto.currentGameStartTimestamp?.let {
            _gameStartTime.value = it
        }
        Timber.w("게임 시작 시간: ${_gameStartTime.value.toFormattedDateTime()}")
        _participantList.update { it + dto.participantList }
        val host = dto.participantList.find { it.isHost }
        _hostId.value = host?.userId ?: 0
    }

    private fun handleJoin(dto: ActionMessage.Join) {

        val newParticipant = WsParticipant(
            userId = dto.userId,
            userName = dto.userName,
            isHost = false,
            isPainter = false
        )

        _participantList.update { list ->
            if (dto.userId != myUserId)
                list + newParticipant else list
        }
        _chatList.update { it + (dto.userName to "JOIN") }

    }

    private fun handleLeave(dto: ActionMessage.Leave) {

        _participantList.update { list -> list.filterNot { it.userId == dto.userId } }
        _chatList.update { it + (dto.userName to "LEAVE") }

    }

    private fun handleChat(dto: ActionMessage.Chat) {
        _chatList.update { it + (dto.senderName to dto.text) }
    }

    private fun handleStartGame(dto: ActionMessage.StartGame) {
        Timber.d("START_GAME 메시지 수신")
        _gameState.value = GameState.PLAYING
        _gameStartTime.value = dto.currentGameStartTimestamp
        _isMyAnswerCorrect.value = false
        _receivedImageBytes.value = null
        _keyword.value = ""
        _isPainter.value = false

        if (myUserId == dto.painterId) {
            dto.keyWord.let {
                _keyword.value = it
            }
            _isPainter.value = true
        }

        _questionerId.value = dto.painterId
        _globalIndex.value += 1
    }


    private fun handleEndGame(dto: ActionMessage.EndGame) { // 정답자가 있을 때만 옴
        Timber.d("END_GAME 메시지 수신")

        _gameState.value = GameState.CORRECT_RESULT
        _isMyAnswerCorrect.value = (dto.winnerId == myUserId)
        _chatList.update { it + (dto.winnerName to "WINNER:${dto.keyWord}") }
        _keyword.value = ""

//        viewModelScope.launch {
//            delay(3000) // 3초간 결과 표시
//            _isMyAnswerCorrect.value = false
//        }
    }

    private fun handleChangeHost(dto: ActionMessage.ChangeHost) {
        _hostId.value = dto.newHostId
        _participantList.update { oldList ->
            oldList.map { participant ->
                participant.copy(isHost = participant.userId == dto.newHostId)
            }
        }
        _chatList.update { it + (dto.newHostName to "CHANGE_HOST") }

    }

    private fun handleTimeOver(dto: ActionMessage.TimeOver) {
        _gameState.value = GameState.TIME_OVER
        _keyword.value = dto.keyWord
        _isMyAnswerCorrect.value = false

    }

    private fun handleLeavePainter(dto: ActionMessage.LeavePainter) {
        viewModelScope.launch {
            _isPainterChanged.value = true
            delay(2000)
            _isPainterChanged.value = false
        }
    }

    private fun handleGameOver(dto: ActionMessage.GameOver) {
        _gameState.value = GameState.WAITING
    }

    private fun handleErrorReason(reason: String) {
        when (reason) {
            "NOT_FOUND_ROOM" -> {
                _errorReason.value = "NOT_FOUND_ROOM"
            }
        }
    }

    fun resetGameState() {
        myUserId = 0
        _participantList.value = emptyList()
        _chatList.value = emptyList()
        _receivedImageBytes.value = null
        _keyword.value = ""
        _hostId.value = 0
        _currentTurnIndex.value = 0
        _isMyAnswerCorrect.value = false
        _isPainter.value = false
        _isTimeOut.value = false
        _gameState.value = GameState.WAITING
        _errorReason.value = null
        _isPainterChanged.value = false
    }

}