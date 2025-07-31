package com.todaylab.sketchmind.ui.game

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import com.todaylab.sketchmind.presentation.game.GameViewModel
import com.todaylab.sketchmind.presentation.home.HomeViewModel
import com.todaylab.sketchmind.remote.websocket.WsParticipant
import com.todaylab.sketchmind.ui.model.GameState
import com.todaylab.sketchmind.ui.theme.SketchTheme
import com.todaylab.sketchmind.ui.theme.colors
import com.todaylab.sketchmind.ui.theme.typo
import com.todaylab.sketchmind.ui.widget.MediumTopButton
import com.todaylab.sketchmind.ui.widget.draw.AvatarLayoutGrid
import com.todaylab.sketchmind.ui.widget.draw.ChatBox
import com.todaylab.sketchmind.ui.widget.draw.ChatInputBar
import com.todaylab.sketchmind.ui.widget.draw.ColorPaletteSetting
import com.todaylab.sketchmind.ui.widget.draw.DrawingCanvas
import com.todaylab.sketchmind.ui.widget.draw.DrawingToolBar
import com.todaylab.sketchmind.ui.widget.draw.ExitRoomDialog
import com.todaylab.sketchmind.ui.widget.draw.KeywordBox
import com.todaylab.sketchmind.ui.widget.draw.NotFoundRoomDialog
import com.todaylab.sketchmind.ui.widget.draw.ShowResultDialog
import com.todaylab.sketchmind.ui.widget.draw.StrokeWidthSetting
import com.todaylab.sketchmind.ui.widget.topappbar.CommonTopAppBar
import com.todaylab.sketchmind.ui.widget.topappbar.TimedProgressBar
import kotlinx.coroutines.launch
import timber.log.Timber

enum class GameRole {
    HOST, // 방장
    PLAYER      // 참여자
}


@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun GameRoomRoute(
    title: String,
    roomId: Int,
    viewModel: GameViewModel = hiltViewModel(),
    popBackStack: () -> Unit = {},
) {
    val coroutineScope = rememberCoroutineScope()
    val participantList by viewModel.participantList.collectAsState()
    val chatList by viewModel.chatList.collectAsState()
    val receivedImageBytes by viewModel.receivedImageBytes.collectAsState()
    val keyword by viewModel.keyword.collectAsState()
    val hostId by viewModel.hostId.collectAsState()
    val myUserId = viewModel.myUserId
    val questionerId by viewModel.questionerId.collectAsState()
    var role by remember { mutableStateOf(GameRole.HOST) }
    val currentTurnIndex by viewModel.currentTurnIndex.collectAsState()
    val isPainter by viewModel.isPainter.collectAsState()
    val isMyAnswerCorrect by viewModel.isMyAnswerCorrect.collectAsState()
    var hasJoinedRoom by rememberSaveable { mutableStateOf(false) }
    val isTimeOut by viewModel.isTimeOut.collectAsState()
    val globalIndex by viewModel.globalIndex.collectAsState()
    val gameState by viewModel.gameState.collectAsState()
    val errorReason by viewModel.errorReason.collectAsState()
    val isPainterChanged by viewModel.isPainterChanged.collectAsState()
    val gameStartTime by viewModel.gameStartTime.collectAsState()

    LaunchedEffect(gameState) {
        Timber.d("gameState!!: $gameState")
    }

//    DisposableEffect(Unit) {
//        onDispose {
//            viewModel.closeWebsocket()
//            viewModel.resetGameState()
//        }
//    }

    LaunchedEffect(isPainterChanged) {
        Timber.d("1isPainterChanged: $isPainterChanged")
    }

    LaunchedEffect(Unit) {
        Timber.d("hasJoinedRoom: $hasJoinedRoom")
        if (!hasJoinedRoom) {
            viewModel.joinRoom(roomId)
            hasJoinedRoom = true
        }
    }

    LaunchedEffect(hostId) {
        role = if (hostId == myUserId) GameRole.HOST else GameRole.PLAYER
        Timber.d("GameRole: $role")
    }

    LaunchedEffect(participantList) {
        Timber.d("스크린 participantList: $participantList")
    }

    LaunchedEffect(receivedImageBytes) {
        Timber.d("receivedImageBytes 2: $receivedImageBytes")
    }

    GameRoomScreen(
        modifier = Modifier.fillMaxSize(),
        myUserId = myUserId,
        title = title,
        role = role,
        participantList = participantList,
        currentTurnIndex = currentTurnIndex,
        globalIndex = globalIndex,
        isPainter = isPainter,
        questionerId = questionerId,
        keyword = keyword,
        isTimeOut = isTimeOut,
        chatList = chatList,
        receivedImageBytes = receivedImageBytes,
        isMyAnswerCorrect = isMyAnswerCorrect,
        gameState = gameState,
        gameStartTime = gameStartTime,
        errorReason = errorReason,
        isPainterChanged = isPainterChanged,
        onSendClick = { chat ->
            coroutineScope.launch {
                viewModel.sendChat(chat)
            }
        },
        onSendImage = { image ->
            coroutineScope.launch {
                viewModel.sendImage(image)
            }
        },
        onGameStartClick = {
            coroutineScope.launch {
                viewModel.startGame()
            }
        },
        popBackStack = {
            popBackStack()
            viewModel.closeWebsocket()
            viewModel.resetGameState()
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameRoomScreen(
    modifier: Modifier = Modifier,
    myUserId: Long = 0,
    title: String? = null,
    role: GameRole,
    participantList: List<WsParticipant> = emptyList(),
    currentTurnIndex: Int = 0,
    globalIndex: Int = 0,
    isPainter: Boolean = false,
    questionerId: Long,
    keyword: String = "",
    isTimeOut: Boolean = false,
    gameState: GameState,
    chatList: List<Pair<String, String>> = emptyList(),
    isMyAnswerCorrect: Boolean,
    receivedImageBytes: ByteArray? = null,
    errorReason: String? = null,
    gameStartTime: Long = 0,
    isPainterChanged: Boolean = false,
    onSendClick: (String) -> Unit,
    onSendImage: (ByteArray) -> Unit,
    onGameStartClick: () -> Unit = {},
    popBackStack: () -> Unit = {},
) {

    Timber.d("errorReason: $errorReason")
    var showExitDialog by remember { mutableStateOf(false) }
    var showColorPaletteSetting by remember { mutableStateOf(false) }
    var showStrokeWidthSetting by remember { mutableStateOf(false) }
    var showNotFoundDialog by remember { mutableStateOf(false) }
    var chat by remember { mutableStateOf("") }
    var isChatExpanded by remember { mutableStateOf(true) }
    var selectedColor by remember { mutableStateOf(Color.Black) }
    var selectedStrokeWidth by remember { mutableStateOf(8f) }
    val eraserColor = MaterialTheme.colors.white

    Timber.d("isPainterChanged: $isPainterChanged")

    BackHandler(enabled = true) {
        Timber.d("게임룸스크린백핸들러")
        showExitDialog = true
    }

    LaunchedEffect(selectedColor) {
        Timber.d("selectedColor: $selectedColor")
    }

    Scaffold(
        modifier = modifier.background(color = MaterialTheme.colors.white),
        topBar = {
            CommonTopAppBar(
                title = title,
                style = MaterialTheme.typo.titleSmall,
                onBackClick = { showExitDialog = true },
                onActionClick = {},
            )
        },
    ) { innerPadding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .background(MaterialTheme.colors.white)
        ) {
            // ✅ 상단 프로필 그리드
            AvatarLayoutGrid(
                myUserId = myUserId,
                participantList = participantList,
                gameState = gameState,
                currentTurnIndex = currentTurnIndex,
                questionerId = questionerId,
            )

            // ✅ 게임 시작 상태에 따라 Canvas 보이기
            if (gameState == GameState.PLAYING || gameState == GameState.CORRECT_RESULT || gameState == GameState.TIME_OVER) {
                if (isPainter) {
                    KeywordBox(
                        keyword = keyword,
                        modifier = Modifier
                            .zIndex(2f)
                            .align(Alignment.TopCenter)
                            .padding(top = 20.dp)
                    )
                }

                TimedProgressBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(2f)
                        .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                    color = Color(0xFF2D5FFF),
                    gameStartTime = gameStartTime
                )
                // ✅ 전체 게임 UI
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                ) {
                    LaunchedEffect(receivedImageBytes) {
                        Timber.d("receivedImageBytes 3: $receivedImageBytes")
                    }
                    DrawingCanvas(
                        globalIndex = globalIndex,
                        isPainter = isPainter,
                        color = selectedColor,
                        strokeWidth = selectedStrokeWidth,
                        keyword = keyword,
                        chatList = chatList,
                        gameState = gameState,
                        receivedImageBytes = receivedImageBytes,
                        isMyAnswerCorrect = isMyAnswerCorrect,
                        onSendClick = { sendMessage ->
                            onSendClick(sendMessage)
                            chat = ""
                        },
                        onSendImage = { image ->
                            onSendImage(image)
                        },
                        onToggleExpand = { isChatExpanded = !isChatExpanded }
                    )
                }

                when {
                    // 내가 정답자인 경우
                    gameState == GameState.CORRECT_RESULT && isMyAnswerCorrect -> {
                        ShowResultDialog(
                            text = "정답을 맞혔습니다!!",
                            color = MaterialTheme.colors.correct,
                            modifier = Modifier.align(Alignment.Center)
                        )
//                        Text(
//                            text = "정답을 맞혔습니다!!",
//                            style = MaterialTheme.typo.titleSmall,
//                            color = Color.Green,
//                            modifier = Modifier
//                                .align(Alignment.Center)
//                                .padding(16.dp)
//                                .zIndex(2f)
//                        )
                    }

                    // 다른 사람이 정답을 맞혔을 경우
                    gameState == GameState.CORRECT_RESULT && !isMyAnswerCorrect -> {
                        val winnerName = chatList.lastOrNull { it.second.startsWith("WINNER") }?.first
                        ShowResultDialog(
                            text = "${winnerName}님이\n정답을 맞혔습니다!!",
                            color = MaterialTheme.colors.correct,
                            modifier = Modifier.align(Alignment.Center)
                        )
//                        Text(
//                            text = "${winnerName}님이\n정답을 맞혔습니다!!",
//                            textAlign = TextAlign.Center,
//                            style = MaterialTheme.typo.titleSmall,
//                            color = Color.Green,
//                            modifier = Modifier
//                                .align(Alignment.Center)
//                                .padding(16.dp)
//                                .zIndex(2f)
//                        )
                    }

                    // TIME_OVER이고 내가 painter인데 정답자가 아닌 경우
                    gameState == GameState.TIME_OVER && isPainter -> {
                        ShowResultDialog(
                            text = "시간초과입니다.",
                            color = MaterialTheme.colors.error,
                            modifier = Modifier.align(Alignment.Center)
                        )
//                        Text(
//                            text = "시간초과입니다.",
//                            style = MaterialTheme.typo.titleSmall,
//                            color = Color.Red,
//                            modifier = Modifier
//                                .align(Alignment.Center)
//                                .padding(16.dp)
//                                .zIndex(2f)
//                        )
                    }

                    // SHOWING_RESULT이고 painter가 아니거나 정답자가 아닌 경우
                    gameState == GameState.TIME_OVER && !isPainter -> {
                        ShowResultDialog(
                            text = "시간초과됐습니다.\n정답은 ${keyword}입니다.",
                            color = MaterialTheme.colors.error,
                            modifier = Modifier.align(Alignment.Center)
                        )
//                        Text(
//                            text = "시간초과됐습니다.\n정답은 ${keyword}입니다.",
//                            style = MaterialTheme.typo.titleSmall,
//                            color = Color.Red,
//                            modifier = Modifier
//                                .align(Alignment.Center)
//                                .padding(16.dp)
//                                .zIndex(2f)
//                        )
                    }

                    isPainterChanged == true -> {
                        Timber.d("출제자 변경 다이얼로그: $isPainterChanged")
                        ShowResultDialog(
                            text = "출제자가 변경됐습니다",
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }

            ChatBox(
                chatList = chatList,
                isExpanded = isChatExpanded,
                onToggleExpand = { isChatExpanded = !isChatExpanded },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(bottom = 70.dp)
            )

            // ✅ 채팅 입력창 (하단 중앙 정렬)
            ChatInputBar(
                text = chat,
                onTextChange = { chat = it },
                onSendClick = {
                    onSendClick(chat)
                    chat = ""
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            )

            if (gameState == GameState.WAITING) {
                if (participantList.size > 1 && role == GameRole.HOST) {
                    MediumTopButton(
                        text = "게임 시작",
                        onClick = onGameStartClick,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colors.primary,
                            contentColor = MaterialTheme.colors.white
                        )
                    )
                } else if (participantList.size == 1) {
                    Text(
                        text = "참가자를 기다리는 중입니다...",
                        style = MaterialTheme.typo.labelMedium,
                        color = Color.Gray,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp)
                    )
                }
            }


            if (gameState == GameState.PLAYING && isPainter) {
                DrawingToolBar(
                    selectedColor = selectedColor,
                    selectedStrokeWidth = selectedStrokeWidth,
                    onColorPaletteClick = { showColorPaletteSetting = true },
                    onStrokeWidthClick = { showStrokeWidthSetting = true },
                    onSendClick = { selectedColor = eraserColor },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 12.dp)
                )
            }

            if (showColorPaletteSetting) {
                ColorPaletteSetting(
                    selectedColor = selectedColor,
                    onColorSelected = {
                        selectedColor = it
                        showColorPaletteSetting = false
                    },
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            if (showStrokeWidthSetting) {
                StrokeWidthSetting(
                    selectedStrokeWidth = selectedStrokeWidth,
                    onWidthSelected = {
                        selectedStrokeWidth = it
                        showStrokeWidthSetting = false
                    },
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            if (showExitDialog) {
                ExitRoomDialog(
                    onRoomExit = {
                        showExitDialog = false
                        popBackStack()
                    },
                    onDismiss = {
                        showExitDialog = false
                    },
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            when(errorReason) {
               "NOT_FOUND_ROOM" -> {
                   NotFoundRoomDialog(
                       onRoomExit = {
                           showNotFoundDialog = false
                           popBackStack()
                       },
                       modifier = Modifier.align(Alignment.Center)
                   )
               }
            }
        }
    }
}

@Composable
@Preview(name = "출제자 대기 중")
fun PreviewHostWaiting() {
    SketchTheme {
        GameRoomScreen(
            title = "방 제목",
            role = GameRole.HOST,
            isMyAnswerCorrect = true,
            gameState = GameState.WAITING,
            onSendImage = {},
            onSendClick = {},
            questionerId = 0,
        )
    }
}

@Composable
@Preview(name = "출제자 게임 중")
fun PreviewHostGaming() {
    SketchTheme {
        GameRoomScreen(
            title = "방 제목",
            role = GameRole.HOST,
            isMyAnswerCorrect = true,
            gameState = GameState.PLAYING,
            onSendImage = {},
            onSendClick = {},
            questionerId = 0,
        )
    }
}

@Composable
@Preview(name = "참여자 대기 중")
fun PreviewGuestWaiting() {
    SketchTheme {
        GameRoomScreen(
            title = "방 제목",
            role = GameRole.HOST,
            isMyAnswerCorrect = false,
            gameState = GameState.WAITING,
            onSendImage = {},
            onSendClick = {},
            questionerId = 0,
        )
    }
}

@Composable
@Preview(name = "참여자 게임 중")
fun PreviewGuestGaming() {
    SketchTheme {
        GameRoomScreen(
            title = "방 제목",
            role = GameRole.HOST,
            isMyAnswerCorrect = true,
            gameState = GameState.PLAYING,
            onSendImage = {},
            onSendClick = {},
            questionerId = 0,
        )
    }
}
