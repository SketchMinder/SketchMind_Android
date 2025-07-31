package com.todaylab.sketchmind.core

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.todaylab.sketchmind.local.datastore.UserKeys
import com.todaylab.sketchmind.local.datastore.usernameDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import timber.log.Timber
import javax.inject.Inject

class UserPreferenceManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.usernameDataStore

    suspend fun saveUserName(name: String) {
        dataStore.edit { prefs ->
            prefs[UserKeys.NAME] = name
        }
    }

    suspend fun getUserName(): String? {
        return try {
            dataStore.data.first()[UserKeys.NAME]
        } catch (e: Exception) {
            Timber.d("DataStore에서 닉네임 읽기 실패 - ${e.message}")
            null
        }
    }

    suspend fun saveUserId(id: Long) {
        dataStore.edit { prefs ->
            prefs[UserKeys.USERID] = id
        }
    }

    suspend fun getUserId(): Long {
        return try {
            dataStore.data.first()[UserKeys.USERID] ?: 0L // 기본값 0L
        } catch (e: Exception) {
            Timber.d("DataStore에서 userId 읽기 실패 - ${e.message}")
            0L // 또는 예외를 던지거나 앱에서 허용되는 기본값
        }
    }
}
