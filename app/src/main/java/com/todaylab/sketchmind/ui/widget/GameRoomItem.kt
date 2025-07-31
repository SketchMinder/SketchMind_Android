package com.todaylab.sketchmind.ui.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.todaylab.sketchmind.ui.theme.SketchTheme
import com.todaylab.sketchmind.ui.theme.typo

@Composable
fun RoomListItem(
    title: String,
    currentCount: Int,
    maxCount: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFFE5EDFF)) // 연보라색 배경
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 인원 표시
        Box(
            modifier = Modifier
                .background(Color.White, shape = RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = "$currentCount/$maxCount",
                style = MaterialTheme.typo.labelSmall,
                color = Color(0xFF407BFF),
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.width(12.dp))


        // 제목
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White, shape = RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typo.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = Color(0xFF407BFF),
            )
        }
    }
}

@Composable
@Preview(showBackground = true)
fun PreviewRoomListItem() {
    SketchTheme {
        RoomListItem(
            title = "우리집",
            currentCount = 2,
            maxCount = 4
        )
    }
}