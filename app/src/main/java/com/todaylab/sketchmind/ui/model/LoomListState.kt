package com.todaylab.sketchmind.ui.model

import kotlinx.serialization.Serializable

@Serializable
data class RoomState(
    val id: Int,
    val title: String,
    val totalCount: Int,       // 최대 인원 수
    val currentCount: Int,
    val isPlaying: Boolean,
)