package com.example.dnm_beacon.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.dnm_beacon.constants.Language
import com.example.dnm_beacon.constants.LanguageConstants
import com.example.dnm_beacon.state.LanguageState
import com.example.dnm_beacon.state.rememberLanguageState

@Composable
fun LanguageSelector(
    modifier: Modifier = Modifier,
    showArrow: Boolean = true,
    onLanguageChange: ((Language) -> Unit)? = null,
) {
    var isDropdownOpen by remember { mutableStateOf(false) }
    val selectedLanguage = rememberLanguageState()
    
    Box(
        modifier = modifier.height(36.dp)
    ) {
        Card(
            modifier = Modifier
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) { isDropdownOpen = !isDropdownOpen },
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Image(
                    painter = painterResource(id = selectedLanguage.flagRes),
                    contentDescription = "Selected language: ${selectedLanguage.name}",
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                )

                if (showArrow) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Dropdown arrow",
                        modifier = Modifier.size(20.dp),
                        tint = Color(0xFF666666)
                    )
                }
            }
        }
        
        // Use Popup for true absolute positioning
        if (isDropdownOpen) {
            Popup(
                alignment = Alignment.TopStart,
                offset = androidx.compose.ui.unit.IntOffset(0, with(LocalDensity.current) { 44.dp.roundToPx() }),
                onDismissRequest = { isDropdownOpen = false },
                properties = PopupProperties(
                    focusable = true,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true
                )
            ) {
                Card(
                    modifier = Modifier
                        .width(180.dp)
                        .heightIn(max = 400.dp)
                        .shadow(8.dp, RoundedCornerShape(12.dp)),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    LazyColumn(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(LanguageConstants.LANGUAGES) { language ->
                            LanguageItem(
                                language = language,
                                isSelected = language.code == selectedLanguage.code,
                                onClick = {
                                    LanguageState.setSelectedLanguage(language)
                                    onLanguageChange?.invoke(language)
                                    isDropdownOpen = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageItem(
    language: Language,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (isSelected) Color(0xFFE3F2FD) else Color.Transparent
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(
            painter = painterResource(id = language.flagRes),
            contentDescription = language.name,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
        )
        
        Text(
            text = language.name,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
            color = if (isSelected) Color(0xFF1976D2) else Color(0xFF333333),
            modifier = Modifier.weight(1f)
        )
    }
}