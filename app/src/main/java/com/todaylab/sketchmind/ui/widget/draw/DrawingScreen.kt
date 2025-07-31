package com.todaylab.sketchmind.ui.widget.draw

import android.graphics.BitmapFactory
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.todaylab.sketchmind.R
import com.todaylab.sketchmind.core.bitmapToByteArray
import com.todaylab.sketchmind.core.drawPathFromPoints
import com.todaylab.sketchmind.core.generateBitmapFromPaths
import com.todaylab.sketchmind.remote.websocket.WsParticipant
import com.todaylab.sketchmind.ui.model.GameState
import com.todaylab.sketchmind.ui.model.PathData
import com.todaylab.sketchmind.ui.theme.SketchTheme
import com.todaylab.sketchmind.ui.theme.colors
import com.todaylab.sketchmind.ui.theme.typo
import com.todaylab.sketchmind.ui.widget.DialogButton
import timber.log.Timber

@Composable
fun DrawingCanvas(
    globalIndex: Int? = 0,
    isPainter: Boolean,
    color: Color = Color.Black,
    strokeWidth: Float = 5f,
    keyword: String,
    gameState: GameState,
    chatList: List<Pair<String, String>>,
    receivedImageBytes: ByteArray?,
    isMyAnswerCorrect: Boolean,
    onSendClick: (String) -> Unit,
    onSendImage: (ByteArray) -> Unit,
    isGameStarted: Boolean = false,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val paths = remember { mutableStateListOf<PathData>() }
    var currentPath by remember { mutableStateOf<PathData?>(null) }

    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenWidth = with(density) { configuration.screenWidthDp.dp.toPx() }.toInt()
    val screenHeight = with(density) { configuration.screenHeightDp.dp.toPx() }.toInt()

    val receivedBitmap = remember(receivedImageBytes) {
        Timber.d("remember 그림받음!")
        receivedImageBytes?.let {
            BitmapFactory.decodeByteArray(it, 0, it.size)
        }
    }

    val listState = rememberLazyListState()

    LaunchedEffect(globalIndex) {
        Timber.d("안 지워지나?: $globalIndex")
        paths.clear()
        currentPath = null
    }

    LaunchedEffect(chatList.size) {
        listState.animateScrollToItem(chatList.lastIndex)
    }

    Column {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .background(Color.White)
                .then(
                    if (gameState == GameState.PLAYING && isPainter) {
                        Modifier.pointerInput(color, strokeWidth) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    // 드래그 시작: Path 초기화
                                    currentPath = PathData(
                                        points = mutableStateListOf(offset),
                                        color = color,
                                        strokeWidth = strokeWidth
                                    )
                                },
                                onDrag = { change, _ ->
                                    // 드래그 중: 포인트 추가
                                    currentPath?.points?.add(change.position)
                                },
                                onDragEnd = {
                                    // 드래그 종료: Path 저장 + 이미지 전송
                                    currentPath?.let { paths.add(it) }

                                    // 전체 Canvas를 Bitmap으로 생성
                                    val bitmap = generateBitmapFromPaths(
                                        paths = paths,
                                        width = screenWidth,
                                        height = screenHeight
                                    )
                                    val byteArray = bitmapToByteArray(bitmap)

                                    // 🔹 이미지 전송 콜백 호출
                                    onSendImage(byteArray)

                                    // 현재 Path 초기화
                                    currentPath = null
                                }
                            )
                        }
//                        Modifier.pointerInput(color, strokeWidth) {
//                            forEachGesture {
//                                awaitPointerEventScope {
//                                    val down = awaitFirstDown()
//                                    currentPath = PathData(
//                                        points = mutableStateListOf(down.position),
//                                        color = color,
//                                        strokeWidth = strokeWidth
//                                    )
//                                    while (true) {
//                                        val event = awaitPointerEvent()
//                                        val dragPosition =
//                                            event.changes.firstOrNull()?.position ?: break
//                                        currentPath = currentPath?.apply {
//                                            points.add(dragPosition)
//                                        }
//                                        if (event.changes.any { it.changedToUp() }) break
//                                    }
//
//                                    currentPath?.let { paths.add(it) }
//
//                                    val bitmap = generateBitmapFromPaths(
//                                        paths = paths,
//                                        width = screenWidth,
//                                        height = screenHeight
//                                    )
//                                    val byteArray = bitmapToByteArray(bitmap)
//                                    onSendImage(byteArray)
//                                    currentPath = null
//                                }
//                            }
//                        }
                    } else Modifier
                )
        ) {
            // 🖌️ 그림 그리기
            Canvas(modifier = Modifier.fillMaxSize()) {
                paths.forEach { pathData -> drawPathFromPoints(pathData) }
                currentPath?.let { drawPathFromPoints(it) }
            }

            // 🖼️ 받은 이미지 그리기 (뒤에 깔림)
            receivedBitmap?.let {
                Timber.d("그림받음!")
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = "복원된 그림",
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(1f)
                )
            }
        }
    }
}


@Composable
fun ChatInputBar(
    text: String,
    onTextChange: (String) -> Unit,
    onSendClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(
                color = MaterialTheme.colors.primary2,
//                color = Color.Transparent,
            )
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextField(
            value = text,
            onValueChange = onTextChange,
            modifier = Modifier
                .weight(1f)
                .height(50.dp),
            placeholder = {
                Text(
                    text = "채팅입력",
                    color = MaterialTheme.colors.text1,
                    style = MaterialTheme.typo.labelMedium
                ) // 연한 파란색
            },
            shape = RoundedCornerShape(12.dp),
            textStyle = MaterialTheme.typo.labelMedium.copy(color = MaterialTheme.colors.text1),
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                errorIndicatorColor = Color.Transparent,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                disabledContainerColor = Color.White,
                errorContainerColor = Color.White,
                focusedTextColor = Color.Black,
                unfocusedTextColor = Color.Black,
                cursorColor = Color.Black
            ),
            singleLine = true,
        )

        Spacer(modifier = Modifier.width(12.dp))

        IconButton(
            onClick = onSendClick,
            modifier = Modifier
                .size(48.dp)
                .background(Color(0xFF2D5FFF), shape = CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Send,
                contentDescription = "Send",
                tint = Color.White
            )
        }
    }
}

@Composable
fun DrawingToolBar(
    selectedColor: Color = MaterialTheme.colors.white,
    selectedStrokeWidth: Float = 0.8f,
    modifier: Modifier = Modifier,
    onColorPaletteClick: () -> Unit = {},
    onStrokeWidthClick: () -> Unit = {},
    onSendClick: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .background(
                color = MaterialTheme.colors.gray7,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(45.dp)
                .background(Color(0xFF2D5FFF), shape = CircleShape)
                .clickable { onColorPaletteClick() },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.icon_palette),
                contentDescription = "Color Palette",
                colorFilter = ColorFilter.tint(selectedColor),
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .size(45.dp)
                .background(Color(0xFF2D5FFF), shape = CircleShape)
                .clickable { onStrokeWidthClick() },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.icon_stroke),
                contentDescription = "Stroke Width",
                modifier = Modifier.size((selectedStrokeWidth.toInt() + 5).dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp)) // 필요에 따라 줄여줌

        Box(
            modifier = Modifier
                .size(45.dp)
                .background(Color(0xFF2D5FFF), shape = CircleShape)
                .clickable { onSendClick() },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.icon_eraser),
                contentDescription = "Eraser",
                modifier = Modifier.size(20.dp)
            )
        }

    }
}

@Composable
fun ColorPaletteSetting(
    selectedColor: Color = Color.Black,
    onColorSelected: (Color) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = listOf(
        Color(0xFFFF0000), Color(0xFFFFA500), Color(0xFFFFFF00), Color(0xFF00FF00),
        Color(0xFF0000FF), Color(0xFFFF00FF), Color.White, Color.Black,
        Color(0xFFFFC0CB), Color(0xFFFFE4B5), Color(0xFFFFFF99), Color(0xFF006400),
        Color(0xFFADD8E6), Color(0xFF800080), Color(0xFFA52A2A), Color(0xFF808080)
    )

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(16.dp)
                .background(
                    color = MaterialTheme.colors.primary2,
                    shape = RoundedCornerShape(12.dp)
                ),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(8),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .padding(16.dp)
            ) {
                items(colors) { color ->
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (color == selectedColor) 2.dp else 0.dp,
                                color = if (color == selectedColor) Color.White else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { onColorSelected(color) }
                    )
                }
            }
        }
    }
}

@Composable
fun StrokeWidthSetting(
    selectedStrokeWidth: Float = 5f,
    onWidthSelected: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .background(
                color = MaterialTheme.colors.primary2,
                shape = RoundedCornerShape(12.dp)
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 30.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(5) { index ->
                val width = (20 + index).toFloat()
                Box(
                    modifier = Modifier
                        .size((5 * (index + 1)).dp)
                        .clip(CircleShape)
                        .background(
                            color = MaterialTheme.colors.white
                        )
                        .border(
                            width = if (width == selectedStrokeWidth) 2.dp else 0.dp,
                            color = if (width == selectedStrokeWidth) MaterialTheme.colors.primary else Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable { onWidthSelected(width) },
                )
            }
        }
    }
}

@Composable
fun Avatar(
    isMyAvatar: Boolean,
    alias: String,
    isHost: Boolean = false,
    isPainter: Boolean = false,
) {
    Column(
        modifier = Modifier.width(60.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 🔸 아바타와 아이콘 오버레이 박스
        Box(
            modifier = Modifier
                .size(50.dp),
            contentAlignment = Alignment.Center
        ) {
            // 왕관 아이콘 (위쪽 중앙, 살짝 겹치게 offset)
            if (isHost) {
                Image(
                    painter = painterResource(id = R.drawable.icon_crown),
                    contentDescription = "방장 아이콘",
                    modifier = Modifier
                        .size(24.dp)
                        .align(Alignment.TopCenter)
                        .offset(y = (-12).dp) // 🔸 위로 살짝 이동해서 겹치게 함
                        .zIndex(1f)
                )
            }

            // 연필 아이콘 (출제자 표시)
            if (isPainter) {
                Image(
                    painter = painterResource(id = R.drawable.icon_pencil),
                    contentDescription = "출제자 아이콘",
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.TopEnd)
                        .offset(y = (30).dp)
                        .zIndex(1f)
                )
            }

            // 아바타 원
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        color = MaterialTheme.colors.primary2,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = alias.firstOrNull()?.toString().orEmpty(),
                    style = MaterialTheme.typo.labelLarge,
                    color = MaterialTheme.colors.text1,
                    textAlign = TextAlign.Center
                )
            }
        }

        Row() {
            // 🔸 사용자 이름
            if (isMyAvatar) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
//                        .offset(x = (-2).dp)
                        .background(
                            color = MaterialTheme.colors.notification,
                            shape = RoundedCornerShape(4.dp)
                        )
                        .padding(2.dp)
                ) {
                    Text(
                        text = "나",
                        style = MaterialTheme.typo.badgeSmall,
                        color = MaterialTheme.colors.white
                    )
                }
            }
            Text(
                text = alias,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typo.labelSmall,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
fun CreateRoomDialog(
    text: String = "",
    onTextChange: (String) -> Unit = {},
    onRoomCreate: (String) -> Unit = {},
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val imePadding = WindowInsets.ime.asPaddingValues()

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(imePadding)
            .background(Color.Black.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = modifier
                .padding(16.dp)
                .background(
                    color = MaterialTheme.colors.primary2,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(vertical = 24.dp, horizontal = 16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "방 제목",
                style = MaterialTheme.typo.titleSmall
            )
            Spacer(modifier = Modifier.height(20.dp))
            TextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                value = text,
                onValueChange = onTextChange,
                placeholder = {
                    Text(
                        text = "방 제목을 입력하세요",
                        color = MaterialTheme.colors.text1,
                        style = MaterialTheme.typo.labelMedium
                    )
                },
                shape = RoundedCornerShape(12.dp),
                textStyle = MaterialTheme.typo.labelMedium.copy(color = MaterialTheme.colors.text1),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    errorIndicatorColor = Color.Transparent,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    disabledContainerColor = Color.White,
                    errorContainerColor = Color.White,
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black,
                    cursorColor = Color.Black
                ),
                singleLine = true,
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row() {
                DialogButton(
                    text = "취소",
                    onClick = { onDismiss() },
                    containerColor = MaterialTheme.colors.primary3,
                    contentColor = MaterialTheme.colors.text2
                )
                Spacer(modifier = Modifier.width(30.dp))
                DialogButton(
                    text = "만들기",
                    onClick = { onRoomCreate(text) },
                    containerColor = MaterialTheme.colors.primary,
                    contentColor = MaterialTheme.colors.white
                )
            }
        }
    }
}


@Composable
fun ExitRoomDialog(
    onRoomExit: () -> Unit = {},
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val imePadding = WindowInsets.ime.asPaddingValues()

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(imePadding)
            .background(Color.Black.copy(alpha = 0.4f))
            .zIndex(2f),
    ) {
        Column(
            modifier = modifier
                .padding(16.dp)
                .background(
                    color = MaterialTheme.colors.primary2,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(vertical = 24.dp, horizontal = 16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "방을 나가시겠어요?",
                style = MaterialTheme.typo.titleSmall
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row() {
                DialogButton(
                    text = "아니요",
                    onClick = { onDismiss() },
                    containerColor = MaterialTheme.colors.primary3,
                    contentColor = MaterialTheme.colors.text2
                )
                Spacer(modifier = Modifier.width(30.dp))
                DialogButton(
                    text = "네",
                    onClick = { onRoomExit() },
                    containerColor = MaterialTheme.colors.primary,
                    contentColor = MaterialTheme.colors.white
                )
            }
        }
    }
}


@Composable
fun NotFoundRoomDialog(
    onRoomExit: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val imePadding = WindowInsets.ime.asPaddingValues()

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(imePadding)
            .background(Color.Black.copy(alpha = 0.4f))
            .zIndex(2f),
    ) {
        Column(
            modifier = modifier
                .padding(16.dp)
                .background(
                    color = MaterialTheme.colors.primary2,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(vertical = 24.dp, horizontal = 16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "찾을 수 없는 방입니다.",
                style = MaterialTheme.typo.titleSmall
            )
            Spacer(modifier = Modifier.height(20.dp))
            DialogButton(
                text = "확인",
                onClick = { onRoomExit() },
                containerColor = MaterialTheme.colors.primary,
                contentColor = MaterialTheme.colors.white
            )
        }
    }
}

@Composable
fun ShowResultDialog(
    text: String,
    color: Color = MaterialTheme.colors.error,
    modifier: Modifier = Modifier
) {
    val imePadding = WindowInsets.ime.asPaddingValues()

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(imePadding)
            .background(Color.Black.copy(alpha = 0.4f))
            .zIndex(2f),
    ) {
        Column(
            modifier = modifier
                .padding(16.dp)
                .background(
                    color = MaterialTheme.colors.primary2,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(vertical = 24.dp, horizontal = 16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = text,
                color = color,
                style = MaterialTheme.typo.titleSmall
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun AvatarLayoutGrid(
    myUserId: Long,
    participantList: List<WsParticipant>,
    gameState: GameState,
    currentTurnIndex: Int,
    questionerId: Long,
) {
    val rows = participantList.chunked(2)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.4f)
            .zIndex(1f)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        var indexOffset = 0
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.forEachIndexed { i, user ->

                    if (user.isHost) {
                        Timber.e("방장: ${user.userId}, ${user.userName}")
                    }
                    val globalIndex = indexOffset + i
                    val isPainter = user.userId == questionerId
                    Avatar(
                        isMyAvatar = myUserId == user.userId,
//                        isGameStarted = (gameState == GameState.PLAYING || gameState == GameState.CORRECT_RESULT || gameState == GameState.TIME_OVER),
                        alias = user.userName,
                        isHost = user.isHost,
                        isPainter = isPainter
                    )
                }

                // 홀수 개일 때 오른쪽 공간 확보
                if (row.size == 1) {
                    Spacer(modifier = Modifier.width(60.dp))
                }
            }
            indexOffset += row.size // ✅ 반드시 row 끝나고 offset 증가
        }

        repeat(3 - rows.size) {
            Spacer(modifier = Modifier.height(60.dp))
        }
    }
}

@Composable
fun ChatBox(
    chatList: List<Pair<String, String>>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    // ✅ chatList 변경 시 맨 아래로 스크롤
    LaunchedEffect(chatList.size) {
        if (chatList.isNotEmpty()) {
            listState.animateScrollToItem(chatList.lastIndex)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
    ) {
        if (isExpanded) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .background(MaterialTheme.colors.gray3.copy(alpha = 0.3f))
                    .fillMaxWidth()
                    .height(100.dp)
                    .padding(start = 12.dp, end = 34.dp, top = 10.dp, bottom = 10.dp)
                    .animateContentSize()// 버튼 공간 확보
            ) {
                items(chatList) { (userName, message) ->
                    when {
                        message == "JOIN" -> Text(
                            text = "[입장]:${userName}님이 입장하셨습니다.",
                            style = MaterialTheme.typo.labelMedium,
                            color = MaterialTheme.colors.notification,
                            softWrap = true,
                            overflow = TextOverflow.Clip
                        )

                        message == "LEAVE" -> Text(
                            text = "[퇴장]:${userName}님이 퇴장하셨습니다.",
                            style = MaterialTheme.typo.labelMedium,
                            color = MaterialTheme.colors.error,
                            softWrap = true,
                            overflow = TextOverflow.Clip
                        )

                        message.startsWith("WINNER:") -> {
                            val answer = message.removePrefix("WINNER:")

                            Text(
                                text = "[정답]:${userName}님이 '${answer}'을(를) 맞혔습니다.",
                                style = MaterialTheme.typo.labelMedium,
                                color = MaterialTheme.colors.correct,
                                softWrap = true,
                                overflow = TextOverflow.Clip
                            )
                        }

                        message == "CHANGE_HOST" -> Text(
                            text = "[방장변경]:${userName}님이 방장이 되었습니다.",
                            style = MaterialTheme.typo.labelMedium,
                            color = MaterialTheme.colors.notification,
                            softWrap = true,
                            overflow = TextOverflow.Clip
                        )

                        else -> Text(
                            text = "$userName: $message",
                            style = MaterialTheme.typo.labelMedium,
                            softWrap = true,
                            overflow = TextOverflow.Clip
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                }
            }
        }

        IconButton(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 8.dp, bottom = 8.dp)
                .background(
                    color = if (isExpanded) Color.Transparent else MaterialTheme.colors.gray9,
                    shape = RoundedCornerShape(50.dp)
                ),
            onClick = onToggleExpand
        ) {
            Icon(
                imageVector = if (isExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                tint = if (isExpanded) MaterialTheme.colors.white else MaterialTheme.colors.text2,
                contentDescription = "채팅 접기"
            )
        }
    }
}

@Composable
fun KeywordBox(
    keyword: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        keyword.forEach { char ->
            Card(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(6.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colors.textBox,
                ),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        text = char.toString(),
                        style = MaterialTheme.typo.labelLarge
                    )
                }
            }

        }
    }
}


@Composable
@Preview(showBackground = true)
fun PreviewCreateRoomDialog() {
    SketchTheme {
        CreateRoomDialog(
            text = "제목을 입력해주세요",
            onTextChange = {},
        )
    }
}

@Composable
@Preview(showBackground = true)
fun PreviewExitRoomDialog() {
    SketchTheme {
        ExitRoomDialog(
        )
    }
}

@Composable
@Preview(showBackground = true)
fun PreviewAvatar() {
    SketchTheme {
        Column {
            Avatar(isMyAvatar = true, alias = "활기찬운전사")
            Spacer(modifier = Modifier.height(10.dp))
            Avatar(isMyAvatar = false, alias = "활기찬운전사", isHost = true)
            Spacer(modifier = Modifier.height(10.dp))
            Avatar(isMyAvatar = false, alias = "활기찬운전사", isPainter = true)
            Spacer(modifier = Modifier.height(10.dp))
            Avatar(isMyAvatar = true, alias = "활기찬운전사", isHost = true, isPainter = true)
        }

//        Column(
//            modifier = Modifier
//                .fillMaxWidth()
//                .height(400.dp)
//        ) {
//            val playerList = listOf("깊은문어347", "관대한햄스터329")
//            AvatarLayoutGrid(participantList = playerList)
//        }
    }
}

@Composable
@Preview(showBackground = true)
fun PreviewStrokeWidthSetting() {
    SketchTheme {
        StrokeWidthSetting(
            selectedStrokeWidth = 8f,
            onWidthSelected = {}
        )
    }
}

@Composable
@Preview(showBackground = true)
fun PreviewColorPalette() {
    SketchTheme {
        ColorPaletteSetting(
            selectedColor = Color.Black,
            onColorSelected = {}
        )
    }
}

@Composable
@Preview(name = "Chat Input Preview v2")
fun PreviewDrawingToolBar() {
    SketchTheme {
        DrawingToolBar(
            selectedColor = Color.Black,
            selectedStrokeWidth = 8f,
            onColorPaletteClick = {},
            onStrokeWidthClick = {},
            onSendClick = {}
        )
    }
}

@Composable
@Preview(showBackground = true)
fun PreviewChatInputBar() {
    SketchTheme {
        ChatInputBar(
            text = "채팅 입력",
            onTextChange = {},
            onSendClick = {}
        )
    }
}

@Composable
@Preview(showBackground = true)
fun PreviewChatBox() {
    SketchTheme {
        Column() {
            ChatBox(
                isExpanded = true,
                onToggleExpand = {},
                chatList = listOf(
                    "user1" to "안녕하세요",
                    "user2" to "반갑습니다",
                    "user3" to "반갑습니다3",
                    "user4" to "반갑습니다4",
                    "user5" to "반갑습니다5",
                    "user6" to "반갑습니다6",
                    "user7" to "반갑습니다7",
                )
            )
            Spacer(modifier = Modifier.height(20.dp))
            ChatBox(
                isExpanded = false,
                onToggleExpand = {},
                chatList = listOf(
                    "user1" to "안녕하세요",
                    "user2" to "반갑습니다",
                    "user3" to "반갑습니다3",
                    "user4" to "반갑습니다4",
                    "user5" to "반갑습니다5",
                    "user6" to "반갑습니다6",
                    "user7" to "반갑습니다7",
                )
            )
        }
    }
}

@Composable
@Preview(showBackground = true)
fun PreviewKeyworkdBox() {
    SketchTheme {
        Column(
            modifier = Modifier.padding(10.dp)
        ) {
            KeywordBox("성장")
            Spacer(modifier = Modifier.height(50.dp))
            KeywordBox("키보드")
        }
    }
}