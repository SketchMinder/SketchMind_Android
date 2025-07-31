package com.todaylab.sketchmind.remote.model.response

import kotlinx.serialization.Serializable

@Serializable
data class UserResponse(
    val id: Long,
    val username: String,
    val createdAt: String,
    val modifiedAt: String,
    val deletedAt: String? = null
)