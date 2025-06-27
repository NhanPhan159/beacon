package com.example.dnm_beacon.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.dnm_beacon.R
import com.example.dnm_beacon.sync.database.Peripheral
import com.example.dnm_beacon.utils.DummyData
import com.mapbox.maps.extension.style.expressions.dsl.generated.image

@Composable
fun PeripheralCard(
    peripheral: Peripheral,
    index: Int
) {
    // Get metadata from dummy data
    val metadata = DummyData.getPeripheralMetadata(peripheral.id)
    val displayName = "${index}. ${metadata?.displayName}"
    val category = metadata?.category ?: "Unknown"

    Card(
        modifier = Modifier.fillMaxWidth().height(66.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFFFA726),
                modifier = Modifier.size(45.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AsyncImage(
                        model = peripheral.imgSrcList,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f).fillMaxHeight().padding(vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = displayName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Duration
                    Icon(
                        painter = painterResource(id = R.drawable.icon_mini_clock),
                        contentDescription = null,
                        tint = Color(0xFFB0B0B0),
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = "10 phút - 20 phút",
                        fontSize = 11.sp,
                        color = Color(0xFFB0B0B0),
                        fontWeight = FontWeight.Normal,
                    )
                    Spacer(Modifier.width(10.dp))
                    // Topics
                    Icon(
                        painter = painterResource(id = R.drawable.icon_mini_place),
                        contentDescription = null,
                        tint = Color(0xFFB0B0B0),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = category,
                        fontSize = 11.sp,
                        color = Color(0xFFB0B0B0),
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }
}