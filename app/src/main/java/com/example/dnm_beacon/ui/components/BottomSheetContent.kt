package com.example.dnm_beacon.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dnm_beacon.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.tooling.preview.Preview
import com.example.dnm_beacon.assistant.viewmodel.AssistantViewModel
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheetContent(
    onClose: () -> Unit = {},
    assistantViewModel: AssistantViewModel? = null
) {
    val context = LocalContext.current

    // Initialize assistant view model if not provided
    val viewModel = assistantViewModel ?: remember { AssistantViewModel(context) }

    // Collect state from view model
    val messages by viewModel.messages.collectAsState()
    val recommendations by viewModel.recommendations.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isGettingResponse by viewModel.isGettingResponse.collectAsState()
    val error by viewModel.error.collectAsState()

    var messageText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Initialize assistant UI on first composition
    // Note: Client ID is already initialized globally in MainActivity
    // Suggestions are fetched when beacon is detected in MainNavScreen
    LaunchedEffect(Unit) {
        viewModel.initialize()
    }

    // Scroll to top when new message is added
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(0)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // Header
        ChatHeader(onClose = onClose)

        Divider(color = Color.Gray.copy(alpha = 0.2f))

        // Chat messages area or empty state
        if (messages.isEmpty() && !isLoading) {
            // Empty state - show suggestions as squares or blank if no suggestions
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (recommendations.isNotEmpty()) {
                    Column(
                    ) {
                        Spacer(modifier = Modifier.height(40.dp))
                        RecommendationChips(
                            recommendations = recommendations,
                            onRecommendationClick = { recommendation ->
                                viewModel.sendRecommendation(recommendation)
                            },
                            isLoading = false,
                            style = RecommendationStyle.SQUARES,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                // If no recommendations, show blank (empty Box)
            }
        } else {
            // Messages exist - show regular chat
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                contentPadding = PaddingValues(vertical = 16.dp),
                reverseLayout = true
            ) {
                items(messages) { message ->
                    AssistantMessageItem(message = message)
                }
            }

            // Show loading indicator at the bottom if getting response
            if (isGettingResponse) {
                LoadingMessage()
            }
        }

        // Error message
        error?.let { errorMessage ->
            ErrorMessage(
                message = errorMessage,
                onDismiss = { viewModel.clearError() }
            )
        }

        // Show suggestions above input field when there are messages AND recommendations available
        if (messages.isNotEmpty() && recommendations.isNotEmpty() && !isLoading) {
            RecommendationChips(
                recommendations = recommendations,
                onRecommendationClick = { recommendation ->
                    viewModel.sendRecommendation(recommendation)
                },
                isLoading = false,
                style = RecommendationStyle.BUBBLES
            )
        } else {
            Spacer(Modifier.height(16.dp))
        }

        // Message input area
        ChatInputField(
            message = messageText,
            onMessageChange = { messageText = it },
            onSendMessage = {
                if (messageText.isNotBlank()) {
                    val currentMessage = messageText
                    viewModel.sendMessage(currentMessage)
                    messageText = ""
                }
            },
            isEnabled = !isGettingResponse,
            modifier = Modifier.padding(end = 16.dp, start = 16.dp, top = 0.dp, bottom = 16.dp)
        )
    }
}

@Composable
private fun ChatHeader(
    onClose: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Close button
        IconButton(
            onClick = onClose,
            modifier = Modifier.size(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close",
                tint = Color.Gray,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Bot avatar
        Image(
            painter = painterResource(id = R.drawable.chatbot_icon),
            contentDescription = "Chatbot Icon",
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
        )

        Spacer(modifier = Modifier.width(12.dp))

        // Bot info
        Column {
            Text(
                text = "Muse Bot",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.Black
            )
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF4CAF50))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Online",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
private fun LoadingMessage() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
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
            modifier = Modifier.widthIn(max = 100.dp)
        ) {
            Row(
                modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(Color.Gray)
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorMessage(
    message: String,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        color = Color(0xFFFFEBEE),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Color(0xFFFFCDD2))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFD32F2F),
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss error",
                    tint = Color(0xFFD32F2F),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatInputField(
    message: String,
    onMessageChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    isEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Surface(
        shape = RoundedCornerShape(32.dp),
        color = Color.White,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .shadow(8.dp, shape = RoundedCornerShape(32.dp), spotColor = Color.Black.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = message,
                onValueChange = onMessageChange,
                placeholder = {
                    Text(
                        text = "Write your message",
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                },
                modifier = Modifier.weight(1f),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                ),
                maxLines = 1,
                singleLine = true,
                enabled = isEnabled,
                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (message.isNotBlank() && isEnabled) {
                            onSendMessage()
                            focusManager.clearFocus()
                        }
                    }
                )
            )
            IconButton(
                onClick = {
                    if (message.isNotBlank() && isEnabled) {
                        onSendMessage()
                        focusManager.clearFocus()
                    }
                },
                enabled = message.isNotBlank() && isEnabled
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send message",
                    tint = if (message.isNotBlank() && isEnabled) Color(0xFFFF9800) else Color.Gray
                )
            }
        }
    }
}

@Preview
@Composable
fun ChatbotPreview() {
    BottomSheetContent(
        onClose = {}
    )
}