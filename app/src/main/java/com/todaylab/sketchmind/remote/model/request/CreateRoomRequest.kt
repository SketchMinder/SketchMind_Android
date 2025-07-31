package com.todaylab.sketchmind.remote.model.request

import kotlinx.serialization.Serializable

@Serializable
data class CreateRoomRequest(
    val title: String,
    val userId: Long,
)