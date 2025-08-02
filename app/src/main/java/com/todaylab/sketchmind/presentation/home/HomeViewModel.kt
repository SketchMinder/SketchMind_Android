package com.todaylab.sketchmind.presentation.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.todaylab.sketchmind.core.UserPreferenceManager
import com.todaylab.sketchmind.presentation.BaseViewModel
import com.todaylab.sketchmind.presentation.home.HomeViewModel.HomeUiState
import com.todaylab.sketchmind.remote.api.UserApiService
import com.todaylab.sketchmind.remote.model.request.CreateRoomRequest
import com.todaylab.sketchmind.remote.model.response.RoomDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class HomeViewModel
@Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val api: UserApiService,
    private val userPreferenceManager: UserPreferenceManager,
) : BaseViewModel<HomeUiState>(savedStateHandle) {

    var title = ""
    private val _roomList = MutableStateFlow<List<RoomDto>>(emptyList())
    private val _roomId = MutableStateFlow<Int?>(-1)
    private val _successCreateRoom = MutableStateFlow<Boolean>(false)

    override val uiState: StateFlow<HomeUiState> = combine(
        _roomList,
        _roomId,
        _successCreateRoom
    ) { roomList, roomId, successCreateRoom ->
        HomeUiState(
            roomList = roomList,
            roomId = roomId,
            successCreateRoom = successCreateRoom
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    // 방 생성하고 방 입장할 때 roomId가 필요한데 생성 응답으로 roomId가 필요하기 때문에
    // response의 roomId를 stateFlow로 만듦
    suspend fun createRoom(title: String) {
        Timber.d("방생성됨")
        val id = userPreferenceManager.getUserId()
        Timber.d("userId, title: $id, $title")

        val response = api.createRoom(
            CreateRoomRequest(userId = id, title = title)
        )

        if (response.isSuccessful) {
            val room = response.body()
            val roomId = room?.id ?: -1
            _roomId.value = roomId

            Timber.d("확인: ${response.body()}")
            Timber.d("확인: ${response.body()?.id}")
            Timber.d("확인1: ${roomId}")

            this.title = title
            _successCreateRoom.value = true

        } else {
            Timber.d("방 생성 실패: ${response.body().toString()}")
        }
    }

    suspend fun getRoomList() {
        val response = api.getRoomList(page = 0)
        if (response.isSuccessful) {
            try {
                _roomList.value = response.body()?.content ?: emptyList()

            } catch (e: Exception) {
                Timber.d("❌ 방 리스트 조회 오류 발생: ${e.message}")
            }
        } else {
            throw Exception("❌ 방 리스트 API 오류: ${response.code()} - ${response.message()}")
        }
    }

    fun setRoomStateFalse() {
        _successCreateRoom.value = false
    }

    fun resetHomeState() {
        _roomList.value = emptyList()
        _roomId.value = 0
        _successCreateRoom.value = false
    }

    data class HomeUiState(
        val roomList: List<RoomDto> = emptyList(),
        val roomId: Int? = null,
        val successCreateRoom: Boolean = false
    )
}
