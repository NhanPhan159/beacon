package com.example.dnm_beacon.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dnm_beacon.R
import com.example.dnm_beacon.assistant.models.MessageEntity
import com.example.dnm_beacon.assistant.models.MessageRole
import coil.compose.AsyncImage
import com.example.dnm_beacon.ui.components.MarkdownText

@Composable
fun AssistantMessageItem(
    message: MessageEntity,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        if (message.role == MessageRole.ASSISTANT) {
            // Bot message on the left with bot avatar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                Image(
                    painter = painterResource(id = R.drawable.chatbot_icon),
                    contentDescription = "Bot Avatar",
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 4.dp,
                        topEnd = 20.dp,
                        bottomStart = 20.dp,
                        bottomEnd = 20.dp
                    ),
                    color = Color(0xFFF5F5F5),
                    modifier = Modifier.widthIn(max = 280.dp)
                ) {
                    MarkdownText(
                        markdown = message.content,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                        color = Color.Black
                    )
                }
            }
            
            // Display images outside of chat box if available
            if (message.imagePaths.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                MessageImages(images = message.imagePaths)
            }
        } else {
            // User message on the right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 4.dp,
                        bottomStart = 20.dp,
                        bottomEnd = 20.dp
                    ),
                    color = Color(0xFFE47E19),
                    modifier = Modifier.widthIn(max = 280.dp)
                ) {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageImages(
    images: List<String>,
    modifier: Modifier = Modifier
) {
    if (images.isEmpty()) return
    
    LazyRow(
        modifier = modifier.padding(horizontal = 40.dp, vertical = 8.dp), // Align with bot avatar
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(images) { imageUrl ->
            AsyncImage(
                model = imageUrl,
                contentDescription = "Message image",
                modifier = Modifier
                    .size(120.dp)
                    .clip(RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Crop,
                error = painterResource(id = R.drawable.flag_placeholder)
            )
        }
    }
} 