package com.example.dnm_beacon.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import dev.jeziellago.compose.markdowntext.MarkdownText

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Black
) {
    MarkdownText(
        markdown = markdown,
        modifier = modifier.fillMaxWidth(),
        color = color,
        fontSize = 14.sp,
        style = MaterialTheme.typography.bodyMedium.copy(
            color = color,
            fontSize = 14.sp
        )
    )
} 