package com.todaylab.sketchmind.remote.model.response

import kotlinx.serialization.Serializable

@Serializable
data class RoomListResponse(
    val content: List<RoomDto>,
    val page: Int,
    val size: Int,
    val totalElements: Int,
    val totalPages: Int,
    val number: Int,
    val first: Boolean,
    val last: Boolean,
    val empty: Boolean
)

@Serializable
data class RoomDto(
    val id: Int,
    val title: String,
    val hostId: Int,
    val isPlaying: Boolean,
    val participantsCount: Int,
    val maxParticipantsCount: Int
)
