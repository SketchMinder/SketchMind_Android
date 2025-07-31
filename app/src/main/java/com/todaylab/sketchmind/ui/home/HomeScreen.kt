package com.todaylab.sketchmind.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewModelScope
import com.todaylab.sketchmind.R
import com.todaylab.sketchmind.presentation.home.HomeViewModel
import com.todaylab.sketchmind.ui.mapper.toUi
import com.todaylab.sketchmind.ui.model.RoomState
import com.todaylab.sketchmind.ui.theme.SketchTheme
import com.todaylab.sketchmind.ui.theme.colors
import com.todaylab.sketchmind.ui.theme.typo
import com.todaylab.sketchmind.ui.toUi
import com.todaylab.sketchmind.ui.widget.RoomListItem
import com.todaylab.sketchmind.ui.widget.SmallTopButton
import com.todaylab.sketchmind.ui.widget.draw.CreateRoomDialog
import kotlinx.coroutines.launch
import timber.log.Timber

@Composable
fun HomeRoute(
    navToGameRoom: (String, Int) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val homeModel by viewModel.screenModel.collectAsState()
    val homeState = remember(homeModel) { homeModel.toUi() }
    val roomList by viewModel.roomList.collectAsState()
    val roomStateList = remember(roomList) { roomList.map { it.toUi() } }
    val roomId by viewModel.roomId.collectAsState()
    val successCreateRoom by viewModel.successCreateRoom.collectAsState()

    DisposableEffect(Unit) {
        onDispose {
            Timber.d("HomeRoute onDispose")
            viewModel.setRoomStateFalse()
            viewModel.resetHomeState()
        }
    }

    LaunchedEffect(Unit) {
        Timber.d("HomeRoute LaunchedEffect")
        viewModel.getRoomList()
    }

    LaunchedEffect(roomList) {
        Timber.d("HomeRoute 방 리스트: ${roomList}")
    }

    LaunchedEffect(successCreateRoom) {
        Timber.d("successCreateRoom: $successCreateRoom")
        if (successCreateRoom) {
            navToGameRoom(viewModel.title, roomId ?: -1)
        }
    }

    HomeScreen(
        roomList = roomStateList,
        navToGameRoom = { title, roomId ->
            navToGameRoom(title, roomId)
        },
        onRoomCreate = { title ->
            viewModel.viewModelScope.launch {
                viewModel.createRoom(title)
            }
            if (successCreateRoom) {
                navToGameRoom(title, roomId ?: -1)
            }
        },
        onRefresh = {
            viewModel.viewModelScope.launch {
                viewModel.getRoomList()
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    roomList: List<RoomState>,
    navToGameRoom: (String, Int) -> Unit = { _, _ -> },
    onRoomCreate: (String) -> Unit = {},
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showCreateRoomDialog by remember { mutableStateOf(false) }
    var roomTitle by remember { mutableStateOf("") }

    Scaffold(
        modifier = modifier.background(color = MaterialTheme.colors.white),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colors.white
                ),
                title = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(id = R.string.waiting_room_list),
                            style = MaterialTheme.typo.titleLarge,
                            color = MaterialTheme.colors.text1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.align(Alignment.Center)
                        )
                        SmallTopButton(
                            text = "방 만들기",
                            onClick = {
                                showCreateRoomDialog = true
                            },
                            modifier = Modifier
                                .height(32.dp)
                                .align(Alignment.CenterEnd)
                                .padding(end = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colors.primary,
                                contentColor = MaterialTheme.colors.white
                            )
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colors.white)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize(),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                items(roomList) { room ->
                    val title = room.title
                    RoomListItem(
                        title = title,
                        currentCount = room.currentCount,
                        maxCount = room.totalCount,
                        onClick = { navToGameRoom(title, room.id) }
                    )
                }
            }
            IconButton(
                onClick = { onRefresh() },
                modifier = Modifier
                    .align(Alignment.BottomEnd)   // ✅ 오른쪽 하단에 정렬
                    .padding(16.dp)
                    .size(48.dp)
                    .background(Color(0xFF2D5FFF), shape = CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    tint = Color.White
                )
            }
            if (showCreateRoomDialog) {
                CreateRoomDialog(
                    text = roomTitle,
                    onTextChange = { roomTitle = it },
                    onRoomCreate = { title ->
                        Timber.d("입력된 title: $title")
                        onRoomCreate(title)
                        showCreateRoomDialog = false
                        roomTitle = "" // 초기화
                    },
                    onDismiss = {
                        showCreateRoomDialog = false // ✅ 취소 시 다이얼로그 닫기
                        roomTitle = ""
                    },
                    modifier = Modifier
                        .align(Alignment.Center)
                )
            }
        }
    }
}


@Preview(showBackground = true)
@Composable
private fun PreviewMainScreen() {
    SketchTheme {
        HomeScreen(
            roomList = emptyList(),
            navToGameRoom = { _, _ -> },
            onRoomCreate = {}
        )
    }
}