package com.todaylab.sketchmind

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import com.todaylab.sketchmind.core.DataResource
import com.todaylab.sketchmind.core.UserPreferenceManager
import com.todaylab.sketchmind.domain.impl.GetUserInfoUseCaseImpl
import com.todaylab.sketchmind.presentation.BaseViewModel
import com.todaylab.sketchmind.remote.api.UserApiService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber
import javax.inject.Inject


@HiltViewModel
class MainViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val api: UserApiService,
    @ApplicationContext private val context: Context,
    private val getUserInfoUseCaseImpl: GetUserInfoUseCaseImpl,
    private val userPreferenceManager: UserPreferenceManager,
) : BaseViewModel<DataResource<MainViewModel>>(savedStateHandle) {

    private val _game: MutableStateFlow<DataResource<MainViewModel>> =
        MutableStateFlow(DataResource.loading())
    override val screenModel = _game.asStateFlow()

    init {
//        viewModelScopeEH.launch {
//            Timber.d("MainViewModel의 invoke")
//            val userInfo = getUserInfoUseCaseImpl.invoke()
//            Timber.d("userInfo: $userInfo")
//        }
    }

    suspend fun getUserNickName(): String {
        val userName = userPreferenceManager.getUserName()

        if (!userName.isNullOrBlank()) {
            Timber.d("✅ 저장된 닉네임 사용: $userName")
            return userName
        }
        val response = api.getUserInfo()
        if (response.isSuccessful) {
            val body = response.body() ?: throw Exception("응답 본문이 비어 있습니다.")
            try {
                userPreferenceManager.saveUserName(body.username)
                userPreferenceManager.saveUserId(body.id)
                Timber.d("✅ DataStore에 저장 완료, 닉네임 : ${body.username}, userId : ${body.id}")
            } catch (e: Exception) {
                Timber.d("❌ 저장 중 오류 발생: ${e.message}")
            }
            return body.username
        } else {
            throw Exception("❌ API 오류: ${response.code()} - ${response.message()}")
        }
    }

}