package com.todaylab.sketchmind.ui.model

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

data class PathData(
    val points: SnapshotStateList<Offset> = mutableStateListOf(),
    val color: Color,
    val strokeWidth: Float
)