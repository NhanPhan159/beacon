package com.example.dnm_beacon.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.dnm_beacon.R
import com.example.dnm_beacon.localization.stringResource
import com.example.dnm_beacon.sync.database.PeripheralLocalization
import com.example.dnm_beacon.ui.theme.Primary400
import com.example.dnm_beacon.ui.theme.SlateBlue500
import kotlinx.coroutines.delay

@Composable
fun BeaconChangeAlertModal(
        isVisible: Boolean,
        newBeacon: PeripheralLocalization?,
        currentBeacon: PeripheralLocalization?,
        newContentCount: Int = 5,
        onListenToNewContent: () -> Unit,
        onContinueListening: () -> Unit,
        onDismiss: () -> Unit
) {
    // Add countdown state
    var remainingSeconds by remember(newContentCount) { mutableStateOf(newContentCount) }

    if (isVisible) {
        // Reset countdown when modal becomes visible
        LaunchedEffect(isVisible) { remainingSeconds = newContentCount }

        // Countdown timer that updates every second
        LaunchedEffect(remainingSeconds) {
            if (remainingSeconds > 0) {
                delay(1000L)
                remainingSeconds -= 1
            } else {
                // When countdown reaches 0, call onListenToNewContent
                onListenToNewContent()
            }
        }

        Dialog(
                onDismissRequest = onDismiss,
                properties =
                        DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
        ) {
            Card(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Warning Icon
                    Box(
                            contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                                painter = painterResource(R.drawable.exclaimer),
                                contentDescription = null,
                                modifier = Modifier.size(32.dp),
                                tint = Primary400
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Title
                    Text(
                            text =
                                    "${stringResource("beacon_area_change_title")} ${newBeacon?.intId ?: "..."}",
                            color = Color.Black,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.titleSmall
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Description
                    val description =
                            stringResource(
                                    "beacon_area_change_description",
                                    "content" to (currentBeacon?.name ?: "...")
                            )
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Text(
                                text = description,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateBlue500,
                                textAlign = TextAlign.Center,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Action buttons
                    Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                                onClick = onListenToNewContent,
                                modifier =
                                        Modifier.weight(1f)
                                                .heightIn(min = 32.dp, max = 48.dp)
                                                .align(Alignment.CenterVertically),
                                colors =
                                        ButtonDefaults.outlinedButtonColors(
                                                contentColor = Primary400
                                        ),
                                border = BorderStroke(1.dp, Primary400),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(8.dp) // Remove internal padding
                        ) {
                            Text(
                                    text =
                                            "${stringResource("listen_to_new_content")} ($remainingSeconds)",
                                    modifier = Modifier.fillMaxWidth(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Primary400,
                                    textAlign = TextAlign.Center
                            )
                        }

                        // Continue listening button (secondary action)
                        Button(
                                onClick = onContinueListening,
                                modifier =
                                        Modifier.weight(1f)
                                                .heightIn(min = 32.dp, max = 48.dp)
                                                .align(Alignment.CenterVertically),
                                colors = ButtonDefaults.buttonColors(containerColor = Primary400),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(8.dp) // Remove internal padding
                        ) {
                            Text(
                                    text =
                                            "${stringResource("continue_listening_to")} ${currentBeacon?.intId ?: "..."}",
                                    modifier = Modifier.fillMaxWidth(),
                                    style = MaterialTheme.typography.labelSmall,
                                    textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun BeaconChangeAlertModalPreview() {
    // Mock PeripheralLocalization data
    val mockNewBeacon =
            PeripheralLocalization(
                    id = "beacon1_en",
                    peripheralId = "beacon1",
                    languageCode = "en",
                    name = "Ancient Vase Display",
                    sectionName = "Hall of Artifacts",
                    description = "A beautiful ancient vase from the Ming Dynasty",
                    descriptionAudioUrl = null,
                    descriptionVideoUrl = null,
                    descriptionAudioDuration = null,
                    welcomingText = "Welcome to the Ancient Vase Display",
                    welcomingAudioUrl = null,
                    suggestions = null,
                    duration = "3 phút 15 giây",
                    macAddress = "AA:BB:CC:DD:EE:FF",
                    rssiThreshold = -70.0,
                    x = 100.0,
                    y = 200.0,
                    thumbnailSrc = "",
                    imgSrcList = "",
                    sectionId = "section1",
                    intId = 15,
                    itemNumber = "ART-001",
                    codeId = "CODE-001",
                    localizedData = "",
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
            )

    val mockCurrentBeacon =
            PeripheralLocalization(
                    id = "beacon2_en",
                    peripheralId = "beacon2",
                    languageCode = "en",
                    name = "Historical Painting",
                    sectionName = "Art Gallery",
                    description = "A masterpiece from the Renaissance period",
                    descriptionAudioUrl = null,
                    descriptionVideoUrl = null,
                    descriptionAudioDuration = null,
                    welcomingText = "Welcome to the Historical Painting",
                    welcomingAudioUrl = null,
                    suggestions = null,
                    duration = "2 phút 45 giây",
                    macAddress = "FF:EE:DD:CC:BB:AA",
                    rssiThreshold = -65.0,
                    x = 150.0,
                    y = 250.0,
                    thumbnailSrc = "",
                    imgSrcList = "",
                    sectionId = "section2",
                    intId = 8,
                    itemNumber = "ART-002",
                    codeId = "CODE-002",
                    localizedData = "",
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
            )

    BeaconChangeAlertModal(
            isVisible = true,
            newBeacon = mockNewBeacon,
            currentBeacon = mockCurrentBeacon,
            newContentCount = 5,
            onListenToNewContent = { /* Preview action */},
            onContinueListening = { /* Preview action */},
            onDismiss = { /* Preview action */}
    )
}

@Preview(showBackground = true, name = "Modal with null beacons")
@Composable
fun BeaconChangeAlertModalPreviewNullBeacons() {
    BeaconChangeAlertModal(
            isVisible = true,
            newBeacon = null,
            currentBeacon = null,
            newContentCount = 3,
            onListenToNewContent = { /* Preview action */},
            onContinueListening = { /* Preview action */},
            onDismiss = { /* Preview action */}
    )
}
