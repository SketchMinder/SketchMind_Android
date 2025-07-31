package com.todaylab.sketchmind.ui.model

enum class GameState {
    WAITING,         // 게임 시작 전
    PLAYING,         // 실제 플레이 중
    CORRECT_RESULT,  // 정답 맞춤
    TIME_OVER,        // 시간 초과
    GAME_OVER        // 게임 완전 종료
}