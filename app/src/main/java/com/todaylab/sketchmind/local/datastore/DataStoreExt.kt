package com.todaylab.sketchmind.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

val Context.usernameDataStore: DataStore<Preferences> by preferencesDataStore(name = "nickname_prefs")
