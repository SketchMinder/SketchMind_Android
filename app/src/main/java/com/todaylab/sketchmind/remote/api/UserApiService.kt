package com.todaylab.sketchmind.remote.api

import com.todaylab.sketchmind.remote.model.request.CreateRoomRequest
import com.todaylab.sketchmind.remote.model.response.RoomDto
import com.todaylab.sketchmind.remote.model.response.RoomListResponse
import com.todaylab.sketchmind.remote.model.response.UserResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface UserApiService {
    @POST("/users")
    suspend fun getUserInfo(): Response<UserResponse>

    @POST("/rooms")
    suspend fun createRoom(
        @Body createRoomRequest: CreateRoomRequest,
    ): Response<RoomDto>

    @GET("/rooms")
    suspend fun getRoomList(
        @Query("page") page: Int
    ): Response<RoomListResponse>
}
