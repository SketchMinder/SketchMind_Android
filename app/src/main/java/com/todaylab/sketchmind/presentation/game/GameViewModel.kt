package com.todaylab.sketchmind.presentation.game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.todaylab.sketchmind.core.ConnectivityObserverImpl
import com.todaylab.sketchmind.core.DataResource
import com.todaylab.sketchmind.core.NetworkStatus
import com.todaylab.sketchmind.core.UserPreferenceManager
import com.todaylab.sketchmind.core.ext.toFormattedDateTime
import com.todaylab.sketchmind.presentation.BaseViewModel
import com.todaylab.sketchmind.presentation.game.GameViewModel.GameUiState
import com.todaylab.sketchmind.presentation.home.HomeViewModel.HomeUiState
import com.todaylab.sketchmind.remote.model.response.RoomDto
import com.todaylab.sketchmind.remote.websocket.ActionMessage
import com.todaylab.sketchmind.remote.websocket.DrawingWebSocketClient
import com.todaylab.sketchmind.remote.websocket.GameRoomListener
import com.todaylab.sketchmind.remote.websocket.RequestAction
import com.todaylab.sketchmind.remote.websocket.SendChatDto
import com.todaylab.sketchmind.remote.websocket.StartGameDto
import com.todaylab.sketchmind.remote.websocket.WsParticipant
import com.todaylab.sketchmind.ui.model.GameState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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
    private val connectivityObserver: ConnectivityObserverImpl,
) : BaseViewModel<GameUiState>(savedStateHandle) {

    val networkStatus: StateFlow<NetworkStatus> = connectivityObserver.status

    private var reconnectJob: Job? = null
    private var myRoomId = 0
    private var hasInitialConnection = false

    val drawingWebSocketClient = DrawingWebSocketClient()

    private val _status = MutableStateFlow(NetworkStatus.Unavailable)
//    val status: StateFlow<NetworkStatus> = _status
    private val _participantList = MutableStateFlow<List<WsParticipant>>(emptyList())
//    val participantList: StateFlow<List<WsParticipant>> = _participantList
    private val _chatList =
        MutableStateFlow<List<Pair<String, String>>>(emptyList()) // userName to message
//    val chatList: StateFlow<List<Pair<String, String>>> = _chatList
    private val _receivedImageBytes = MutableStateFlow<ByteArray?>(null)
//    val receivedImageBytes: StateFlow<ByteArray?> = _receivedImageBytes
    private val _keyword = MutableStateFlow<String>("")
//    val keyword: StateFlow<String> = _keyword
    private val _hostId = MutableStateFlow<Long>(0)
//    val hostId: StateFlow<Long> = _hostId
    var myUserId: Long = 0
    private val _currentTurnIndex = MutableStateFlow(0)
//    val currentTurnIndex: StateFlow<Int> = _currentTurnIndex
    private val _globalIndex = MutableStateFlow(0)
//    val globalIndex: StateFlow<Int> = _globalIndex
    private val _questionerId = MutableStateFlow<Long>(0)
//    val questionerId: StateFlow<Long> = _questionerId
    private val _isMyAnswerCorrect = MutableStateFlow<Boolean>(false)
//    val isMyAnswerCorrect: StateFlow<Boolean> = _isMyAnswerCorrect
    private val _isPainter = MutableStateFlow<Boolean>(false)
//    val isPainter: StateFlow<Boolean> = _isPainter
    private val _isTimeOut = MutableStateFlow<Boolean>(false)
//    val isTimeOut: StateFlow<Boolean> = _isTimeOut
    private val _gameState = MutableStateFlow(GameState.WAITING)
//    val gameState: StateFlow<GameState> = _gameState
    private val _errorReason = MutableStateFlow<String?>(null)
//    val errorReason: StateFlow<String?> = _errorReason
    private val _isPainterChanged = MutableStateFlow<Boolean>(false)
//    val isPainterChanged: StateFlow<Boolean> = _isPainterChanged
    private val _gameStartTime = MutableStateFlow<Long>(0)
//    val gameStartTime: StateFlow<Long> = _gameStartTime

    override val uiState: StateFlow<GameUiState> = combine(
        // Network
        combine(_status, _errorReason) { status, error ->
            GameUiState.NetworkState(status = status, errorReason = error)
        },
        // Players
        combine(
            _participantList, _hostId, _questionerId, _isPainter, _isPainterChanged
        ) { participants, hostId, questionerId, isPainter, isPainterChanged ->
            GameUiState.PlayerState(
                participantList = participants,
                hostId = hostId,
                questionerId = questionerId,
                isPainter = isPainter,
                isPainterChanged = isPainterChanged
            )
        },
        // Game state info
        combine(
            _currentTurnIndex, _globalIndex, _isMyAnswerCorrect, _gameState, _gameStartTime
        ) { turnIndex, globalIndex, correct, state, startTime ->
            GameUiState.GameStateInfo(
                currentTurnIndex = turnIndex,
                globalIndex = globalIndex,
                isMyAnswerCorrect = correct,
                state = state,
                gameStartTime = startTime
            )
        },
        // Drawing
        combine(_chatList, _receivedImageBytes, _keyword) { chats, image, keyword ->
            GameUiState.DrawingState(
                chatList = chats,
                receivedImageBytes = image,
                keyword = keyword
            )
        }
    ) { network, players, game, drawing ->
        GameUiState(network = network, players = players, game = game, drawing = drawing)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameUiState())

    init {
//        connectivityObserver.start()

        viewModelScope.launch {
            myUserId = userPreferenceManager.getUserId()

            connectivityObserver.status.collect { status ->
                Timber.d("status: $status")
                when (status) {
                    NetworkStatus.Lost -> {
                        Timber.tag("네트워크 상태 collect").d("Lost")
                        _status.value = NetworkStatus.Lost
                        drawingWebSocketClient.close() // 현재 연결 종료
//                        scheduleReconnect() // 자동 재연결 시작
                    }

                    NetworkStatus.Available -> {
                        _status.value = NetworkStatus.Available
                        Timber.tag("네트워크 상태 collect").d("Available")
                        if (hasInitialConnection) {
                            Timber.d("네트워크 복구됨: 재연결 시도")
                            reconnectWebSocketNow()
                        } else {
                            Timber.d("최초 입장: 재연결 안 함")
                            hasInitialConnection = true
                        }
                    }

                    else -> {}
                }
            }
        }

    }

    private fun scheduleReconnect() {
        // 이전 재연결 작업 취소
        reconnectJob?.cancel()

        reconnectJob = viewModelScope.launch {
            // 일정 시간 후 재연결 (exponential backoff 가능)
            delay(3000)
            reconnectWebSocketNow()
        }
    }

    private fun reconnectWebSocketNow() {
        reconnectJob?.cancel()
        drawingWebSocketClient.connect("ws://43.201.107.11:8080/ws?userId=$myUserId&roomId=$myRoomId") // WebSocket 다시 연결
        // restoreGameState() // 서버에서 게임방 상태를 다시 받아서 UI 복원
    }

    fun handleNetworkChange(status: NetworkStatus) {
        when (status) {
            NetworkStatus.Available -> {
                reconnectWebSocket()
            }

            NetworkStatus.Lost, NetworkStatus.Unavailable -> {
                // 네트워크 끊김 시 게임 일시 정지 상태 처리
                pauseGameState()
            }

            else -> {}
        }
    }

    fun reconnectWebSocket() {
        if (myRoomId <= 0 || myUserId <= 0) {
            Timber.e("❌ 재연결 불가: roomId/userId 없음")
            return
        }
        if (!drawingWebSocketClient.isConnected()) {
            drawingWebSocketClient.connect(
                "ws://43.201.107.11:8080/ws?userId=$myUserId&roomId=$myRoomId"
            )
//                            _status.value = NetworkStatus.Available
        } else {
            _status.value = NetworkStatus.Available
            reconnectWebSocketNow()
        }
    }

    private fun pauseGameState() {
        // 게임 로직 잠시 멈추는 처리
    }


    val listener = object : GameRoomListener {
        override fun onClose() {
            // 웹소켓 연결 끊겼을 떄
            Timber.tag("listener onClose").d("웹소켓 연결 끊김")
        }

        override fun receiveMessage(message: String) {
            // 이벤트 메세지 받았을 때
            Timber.d("listener 채팅: $message")
            parseActionMessage(message)
        }

        override fun receiveImage(image: ByteString) {
            // 이미지 받았을 때
            val byteArrayImage = image.toByteArray()
            _receivedImageBytes.value = byteArrayImage
            Timber.d("listener 이미지: ${_receivedImageBytes.value}")
        }

    }

    suspend fun joinRoom(roomId: Int) {
        val userId = userPreferenceManager.getUserId()
        drawingWebSocketClient.setListener(listener)
        myRoomId = roomId
        if (roomId > 0 && userId > 0) {
            drawingWebSocketClient.connect("ws://43.201.107.11:8080/ws?userId=$userId&roomId=$roomId")
            connectivityObserver.start()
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
//        connectivityObserver.stop()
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
    }


    private fun handleParticipants(dto: ActionMessage.Participants) {
        dto.currentGameStartTimestamp?.let {
            _gameStartTime.value = it
        }
        Timber.w("게임 시작 시간: ${_gameStartTime.value.toFormattedDateTime()}")
//        _participantList.update { it + dto.participantList }
        _participantList.value = dto.participantList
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

    data class GameUiState(
        val network: NetworkState = NetworkState(),
        val players: PlayerState = PlayerState(),
        val game: GameStateInfo = GameStateInfo(),
        val drawing: DrawingState = DrawingState()
    ) {
        data class NetworkState(
            val status: NetworkStatus = NetworkStatus.Unavailable,
            val errorReason: String? = null
        )

        data class PlayerState(
            val participantList: List<WsParticipant> = emptyList(),
            val hostId: Long = 0,
            val myUserId: Long = 0,
            val questionerId: Long = 0,
            val isPainter: Boolean = false,
            val isPainterChanged: Boolean = false
        )

        data class GameStateInfo(
            val currentTurnIndex: Int = 0,
            val globalIndex: Int = 0,
            val isMyAnswerCorrect: Boolean = false,
            val state: GameState = GameState.WAITING,
            val gameStartTime: Long = 0
        )

        data class DrawingState(
            val chatList: List<Pair<String, String>> = emptyList(), // userName to message
            val receivedImageBytes: ByteArray? = null,
            val keyword: String = ""
        )
    }


}