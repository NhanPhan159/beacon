package com.example.dnm_beacon.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.dnm_beacon.R

// ---------------------
// FontFamily definitions
// ---------------------
val beVietnamProFamily = FontFamily(
    Font(R.font.bevietnampro_thin, FontWeight.Thin),
    Font(R.font.bevietnampro_extralight, FontWeight.ExtraLight),
    Font(R.font.bevietnampro_light, FontWeight.Light),
    Font(R.font.bevietnampro_regular, FontWeight.Normal),
    Font(R.font.bevietnampro_medium, FontWeight.Medium),
    Font(R.font.bevietnampro_semibold, FontWeight.SemiBold),
    Font(R.font.bevietnampro_bold, FontWeight.Bold),
    Font(R.font.bevietnampro_extrabold, FontWeight.ExtraBold),
    Font(R.font.bevietnampro_black, FontWeight.Black),

    Font(R.font.bevietnampro_thinitalic, FontWeight.Thin, FontStyle.Italic),
    Font(R.font.bevietnampro_extralightitalic, FontWeight.ExtraLight, FontStyle.Italic),
    Font(R.font.bevietnampro_lightitalic, FontWeight.Light, FontStyle.Italic),
    Font(R.font.bevietnampro_mediumitalic, FontWeight.Medium, FontStyle.Italic),
    Font(R.font.bevietnampro_semibolditalic, FontWeight.SemiBold, FontStyle.Italic),
    Font(R.font.bevietnampro_bolditalic, FontWeight.Bold, FontStyle.Italic),
    Font(R.font.bevietnampro_extrabolditalic, FontWeight.ExtraBold, FontStyle.Italic),
    Font(R.font.bevietnampro_blackitalic, FontWeight.Black, FontStyle.Italic)
)

val delaGothicOneFamily = FontFamily(
    Font(R.font.delagothicone_regular, FontWeight.Normal)
)

// Set of Material typography styles to start with
val Typography = Typography(
    bodyLarge = TextStyle(
        fontFamily = beVietnamProFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    /* Other default text styles to override
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )
    */
)