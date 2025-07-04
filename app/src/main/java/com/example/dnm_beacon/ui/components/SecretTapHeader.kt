package com.example.dnm_beacon.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dnm_beacon.localization.stringResource
import com.example.dnm_beacon.ui.theme.delaGothicOneFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SecretTapHeader(
    onSecretActivated: () -> Unit,
    modifier: Modifier = Modifier
) {
    var tapCount by remember { mutableStateOf(0) }
    var isSecretMode by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val hapticFeedback = LocalHapticFeedback.current

    // Reset tap count after 2 seconds of inactivity
    LaunchedEffect(tapCount) {
        if (tapCount > 0) {
            delay(2000)
            if (tapCount < 3) {
                tapCount = 0
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                tapCount++

                // Provide haptic feedback
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)

                when (tapCount) {
                    1 -> {
                        // First tap - no visual feedback
                    }
                    2 -> {
                        // Second tap - subtle indication
                        isSecretMode = true
                        coroutineScope.launch {
                            delay(1000)
                            if (tapCount < 3) {
                                isSecretMode = false
                            }
                        }
                    }
                    3 -> {
                        // Third tap - activate secret mode
                        onSecretActivated()
                        tapCount = 0
                        isSecretMode = false
                    }
                }
            }
            .background(
                color = if (isSecretMode) {
                    Color(0xFFE3F2FD) // Light blue when in secret mode
                } else {
                    Color.Transparent
                },
                shape = RoundedCornerShape(8.dp)
            )
            .padding(
                vertical = if (isSecretMode) 12.dp else 8.dp
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Main title section
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Main title
                Text(
                    text = stringResource("museum_name"),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF333333),
                    fontFamily = delaGothicOneFamily,
                    lineHeight = 30.sp
                )

                // Secret mode indicator
                if (isSecretMode) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "• • ${if (tapCount >= 2) "•" else "◦"}",
                        fontSize = 12.sp,
                        color = Color(0xFF1976D2),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Language selector
            LanguageSelector()
        }
    }
}

@Composable
fun TapCountIndicator(
    tapCount: Int,
    modifier: Modifier = Modifier
) {
    if (tapCount > 0) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(3) { index ->
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            color = if (index < tapCount) {
                                Color(0xFF1976D2)
                            } else {
                                Color(0xFFE0E0E0)
                            },
                            shape = RoundedCornerShape(4.dp)
                        )
                )
                if (index < 2) {
                    Spacer(modifier = Modifier.width(4.dp))
                }
            }
        }
    }
}
