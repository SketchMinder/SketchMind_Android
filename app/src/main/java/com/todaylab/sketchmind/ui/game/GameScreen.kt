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
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import com.todaylab.sketchmind.core.NetworkStatus
import com.todaylab.sketchmind.presentation.game.GameViewModel
import com.todaylab.sketchmind.ui.model.GameDialogState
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
import com.todaylab.sketchmind.ui.widget.draw.NetworkErrorDialog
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
    val uiState by viewModel.uiState.collectAsState()
    val myUserId = viewModel.myUserId
    var role by remember { mutableStateOf(GameRole.HOST) }
    var hasJoinedRoom by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        Timber.d("hasJoinedRoom: $hasJoinedRoom")
        if (!hasJoinedRoom) {
            viewModel.joinRoom(roomId)
            hasJoinedRoom = true
        }
    }

    LaunchedEffect(uiState.players.hostId) {
        role = if (uiState.players.hostId == myUserId) GameRole.HOST else GameRole.PLAYER
        Timber.d("GameRole: $role")
    }


    GameRoomScreen(
        modifier = Modifier.fillMaxSize(),
        uiState = uiState,
        myUserId = myUserId,
        title = title,
        role = role,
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
        onRefreshClick = {
            viewModel.reconnectWebSocket()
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
    uiState: GameViewModel.GameUiState = GameViewModel.GameUiState(),
    myUserId: Long = 0,
    title: String? = null,
    role: GameRole,
    onSendClick: (String) -> Unit,
    onSendImage: (ByteArray) -> Unit,
    onGameStartClick: () -> Unit = {},
    onRefreshClick: () -> Unit = {},
    popBackStack: () -> Unit = {},
) {

    var dialogState by remember { mutableStateOf<GameDialogState>(GameDialogState.None) }

    var chat by remember { mutableStateOf("") }
    var isChatExpanded by remember { mutableStateOf(true) }
    var selectedColor by remember { mutableStateOf(Color.Black) }
    var selectedStrokeWidth by remember { mutableStateOf(8f) }
    val eraserColor = MaterialTheme.colors.white


    BackHandler(enabled = true) {
        Timber.d("게임룸스크린백핸들러")
        dialogState = GameDialogState.Exit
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
                onBackClick = { dialogState = GameDialogState.Exit },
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
                participantList = uiState.players.participantList,
                gameState = uiState.game.state,
                currentTurnIndex = uiState.game.currentTurnIndex,
                questionerId = uiState.players.questionerId,
            )

            // ✅ 게임 시작 상태에 따라 Canvas 보이기
            if (uiState.game.state == GameState.PLAYING || uiState.game.state == GameState.CORRECT_RESULT || uiState.game.state == GameState.TIME_OVER) {
                if (uiState.players.isPainter) {
                    KeywordBox(
                        keyword = uiState.drawing.keyword,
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
                    gameStartTime = uiState.game.gameStartTime
                )
                // ✅ 전체 게임 UI
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                ) {
                    LaunchedEffect(uiState.drawing.receivedImageBytes) {
                        Timber.d("receivedImageBytes 3: ${uiState.drawing.receivedImageBytes}")
                    }
                    DrawingCanvas(
                        globalIndex = uiState.game.globalIndex,
                        isPainter = uiState.players.isPainter,
                        color = selectedColor,
                        strokeWidth = selectedStrokeWidth,
                        keyword = uiState.drawing.keyword,
                        chatList = uiState.drawing.chatList,
                        gameState = uiState.game.state,
                        receivedImageBytes = uiState.drawing.receivedImageBytes,
                        isMyAnswerCorrect = uiState.game.isMyAnswerCorrect,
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
                    uiState.game.state == GameState.CORRECT_RESULT && uiState.game.isMyAnswerCorrect -> {
                        ShowResultDialog(
                            text = "정답을 맞혔습니다!!",
                            color = MaterialTheme.colors.correct,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    // 다른 사람이 정답을 맞혔을 경우
                    uiState.game.state == GameState.CORRECT_RESULT && !uiState.game.isMyAnswerCorrect -> {
                        val winnerName =
                            uiState.drawing.chatList.lastOrNull { it.second.startsWith("WINNER") }?.first
                        ShowResultDialog(
                            text = "${winnerName}님이\n정답을 맞혔습니다!!",
                            color = MaterialTheme.colors.correct,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    // TIME_OVER이고 내가 painter인데 정답자가 아닌 경우
                    uiState.game.state == GameState.TIME_OVER && uiState.players.isPainter -> {
                        ShowResultDialog(
                            text = "시간초과입니다.",
                            color = MaterialTheme.colors.error,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    // SHOWING_RESULT이고 painter가 아니거나 정답자가 아닌 경우
                    uiState.game.state == GameState.TIME_OVER && !uiState.players.isPainter -> {
                        ShowResultDialog(
                            text = "시간초과됐습니다.\n정답은 ${uiState.drawing.keyword}입니다.",
                            color = MaterialTheme.colors.error,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    uiState.players.isPainterChanged == true -> {
                        Timber.d("출제자 변경 다이얼로그: ${uiState.players.isPainterChanged}")
                        ShowResultDialog(
                            text = "출제자가 변경됐습니다",
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }

            ChatBox(
                chatList = uiState.drawing.chatList,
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

            if (uiState.game.state == GameState.WAITING) {
                if (uiState.players.participantList.size > 1 && role == GameRole.HOST) {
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
                } else if (uiState.players.participantList.size == 1) {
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


            if (uiState.game.state == GameState.PLAYING && uiState.players.isPainter) {
                DrawingToolBar(
                    selectedColor = selectedColor,
                    selectedStrokeWidth = selectedStrokeWidth,
                    onColorPaletteClick = { dialogState = GameDialogState.ColorPalette },
                    onStrokeWidthClick = { dialogState = GameDialogState.StrokeWidth },
                    onSendClick = { selectedColor = eraserColor },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 12.dp)
                )
            }

            GameDialogs(
                dialogState = dialogState,
                onDismiss = { dialogState = GameDialogState.None },
                onExit = { dialogState = GameDialogState.None },
                onRefresh = onRefreshClick,
                selectedColor = selectedColor,
                onColorSelected = { selectedColor = it },
                selectedStrokeWidth = selectedStrokeWidth,
                onStrokeWidthSelected = { selectedStrokeWidth = it },
                keyword = uiState.drawing.keyword,
                popBackStack = popBackStack
            )

            when (uiState.network.status) {
                NetworkStatus.Lost -> dialogState = GameDialogState.NetworkError
                NetworkStatus.Available -> Unit
                NetworkStatus.Unavailable -> Unit
                NetworkStatus.Losing -> Unit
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
            onSendImage = {},
            onSendClick = {},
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
            onSendImage = {},
            onSendClick = {},
        )
    }
}

@Composable
fun GameDialogs(
    dialogState: GameDialogState,
    onDismiss: () -> Unit,
    onExit: () -> Unit,
    onRefresh: () -> Unit,
    selectedColor: Color,
    onColorSelected: (Color) -> Unit,
    selectedStrokeWidth: Float,
    onStrokeWidthSelected: (Float) -> Unit,
    keyword: String,
    popBackStack: () -> Unit
) {
    when (dialogState) {
        GameDialogState.None -> Unit

        GameDialogState.Exit -> ExitRoomDialog(
            onRoomExit = {
                onExit()
                popBackStack()
            },
            onDismiss = onDismiss,
//            modifier = Modifier
//                .align(Alignment.TopCenter)
        )

        GameDialogState.ColorPalette -> ColorPaletteSetting(
            selectedColor = selectedColor,
            onColorSelected = {
                onColorSelected(it)
                onDismiss()
            }
        )

        GameDialogState.StrokeWidth -> StrokeWidthSetting(
            selectedStrokeWidth = selectedStrokeWidth,
            onWidthSelected = {
                onStrokeWidthSelected(it)
                onDismiss()
            }
        )

        GameDialogState.NotFoundRoom -> NotFoundRoomDialog(
            onRoomExit = {
                onExit()
                popBackStack()
            }
        )

        GameDialogState.NetworkError -> NetworkErrorDialog(
            onRefresh = onRefresh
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
            onSendImage = {},
            onSendClick = {},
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
            onSendImage = {},
            onSendClick = {},
        )
    }
}
