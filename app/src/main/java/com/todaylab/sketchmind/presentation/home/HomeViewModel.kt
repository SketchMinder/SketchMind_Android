package com.todaylab.sketchmind.presentation.home

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.todaylab.sketchmind.core.DataResource
import com.todaylab.sketchmind.core.UserPreferenceManager
import com.todaylab.sketchmind.domain.usecase.GetBirthDateUseCase
import com.todaylab.sketchmind.domain.usecase.GetWeatherByLocationUseCase
import com.todaylab.sketchmind.domain.usecase.SaveBirthDateUseCase
import com.todaylab.sketchmind.presentation.BaseViewModel
import com.todaylab.sketchmind.presentation.model.BirthDateModel
import com.todaylab.sketchmind.presentation.model.HomeScreenModel
import com.todaylab.sketchmind.presentation.model.WeatherModel
import com.todaylab.sketchmind.remote.api.UserApiService
import com.todaylab.sketchmind.remote.model.request.CreateRoomRequest
import com.todaylab.sketchmind.remote.model.response.RoomDto
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class HomeViewModel
@Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getWeatherByLocation: GetWeatherByLocationUseCase,
    private val getBirthDate: GetBirthDateUseCase,
    private val saveBirthDate: SaveBirthDateUseCase,
    private val api: UserApiService,
    private val userPreferenceManager: UserPreferenceManager,
    @ApplicationContext private val context: Context,
) : BaseViewModel<HomeScreenModel>(savedStateHandle) {

    var title = ""
    private val _roomList = MutableStateFlow<List<RoomDto>>(emptyList())
    val roomList: StateFlow<List<RoomDto>> = _roomList

    private val _roomId = MutableStateFlow<Int?>(0)
    val roomId: StateFlow<Int?> = _roomId

    private val _successCreateRoom = MutableStateFlow<Boolean>(false)
    val successCreateRoom: StateFlow<Boolean> = _successCreateRoom
    private val _errorReason = MutableStateFlow<String>("")
    val errorReason: StateFlow<String> = _errorReason

    private val _weather = MutableStateFlow<DataResource<WeatherModel>>(DataResource.loading())
    private val _birthDate = MutableStateFlow<DataResource<BirthDateModel>>(DataResource.loading())

    // Directly combine flows to create the stateModel
    override val screenModel: StateFlow<HomeScreenModel> = combine(
        _weather,
        _birthDate
    ) { weather, birthDate ->
        HomeScreenModel(weather = weather, birthDate = birthDate)
    }.stateIn( // Use stateIn to convert the combined flow to a StateFlow
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeScreenModel()
    )

    init {
        viewModelScope.launch {
//            getRoomList()
        }
    }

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
                Timber.d("방 리스트 조회 성공: ${roomList.value}")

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
}