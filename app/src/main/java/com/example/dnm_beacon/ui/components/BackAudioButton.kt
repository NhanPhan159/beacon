package com.example.dnm_beacon.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.dnm_beacon.ui.theme.SlateBlue500

@Composable
fun BackAudioButton(modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
        Box(
                modifier =
                        modifier.height(32.dp)
                                .background(color = SlateBlue500, shape = RoundedCornerShape(8.dp))
                                .padding(horizontal = 16.dp)
                                .padding(vertical = 8.dp)
                                .clickable { onClick() },
                contentAlignment = Alignment.Center
        ) {
                Row(
                        modifier = Modifier.clickable { onClick() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                ) {
                        Text(
                                text = "Quay về Audio đang phát",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        AnimatedAudioWave(modifier = Modifier.size(28.dp), barColor = Color.White)
                }
        }
}

@Composable
fun AnimatedAudioWave(
        modifier: Modifier = Modifier,
        barColor: Color = Color.White,
        barCount: Int = 3,
        barWidth: Float = 4f,
        barMaxHeight: Float = 20f,
        barMinHeight: Float = 8f,
        barSpacing: Float = 4f,
        animationDuration: Int = 600
) {
        val infiniteTransition = rememberInfiniteTransition(label = "audio_wave")
        val animatedHeights =
                List(barCount) { i ->
                        infiniteTransition.animateFloat(
                                initialValue = barMinHeight,
                                targetValue = barMaxHeight,
                                animationSpec =
                                        infiniteRepeatable(
                                                animation =
                                                        tween(
                                                                durationMillis = animationDuration,
                                                                delayMillis =
                                                                        i *
                                                                                (animationDuration /
                                                                                        barCount),
                                                                easing = LinearEasing
                                                        ),
                                                repeatMode = RepeatMode.Reverse
                                        ),
                                label = "bar_height_$i"
                        )
                }
        Canvas(modifier = modifier) {
                val totalWidth = (barCount * barWidth) + ((barCount - 1) * barSpacing)
                val startX = (size.width - totalWidth) / 2f
                for (i in 0 until barCount) {
                        val x = startX + i * (barWidth + barSpacing)
                        val barHeight = animatedHeights[i].value
                        drawRoundRect(
                                color = barColor,
                                topLeft =
                                        androidx.compose.ui.geometry.Offset(
                                                x,
                                                (size.height - barHeight) / 2f
                                        ),
                                size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                                cornerRadius =
                                        androidx.compose.ui.geometry.CornerRadius(
                                                barWidth / 2,
                                                barWidth / 2
                                        )
                        )
                }
        }
}

@Preview(showBackground = true)
@Composable
fun BackAudioButtonPreview() {
        BackAudioButton()
}
