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
val beVietnamProFamily =
        FontFamily(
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

val delaGothicOneFamily = FontFamily(Font(R.font.delagothicone_regular, FontWeight.Normal))

// Complete Material 3 Typography using Be Vietnam Pro
val MyTypography =
        Typography(
                // Display styles - H1, H2, H3 (Display Font, Bold)
                displayLarge =
                        TextStyle(
                                fontFamily = beVietnamProFamily,
                                fontWeight = FontWeight.Bold, // 700-Bold
                                fontSize = 32.sp, // H1
                                lineHeight = 36.sp,
                                letterSpacing = 0.sp
                        ),
                displayMedium =
                        TextStyle(
                                fontFamily = beVietnamProFamily,
                                fontWeight = FontWeight.Bold, // 700-Bold
                                fontSize = 28.sp, // H2
                                lineHeight = 32.sp,
                                letterSpacing = 0.sp
                        ),
                displaySmall =
                        TextStyle(
                                fontFamily = beVietnamProFamily,
                                fontWeight = FontWeight.Bold, // 700-Bold
                                fontSize = 24.sp, // H3
                                lineHeight = 28.sp,
                                letterSpacing = 0.sp
                        ),

                // Headline styles - H4, H4M, H5
                headlineLarge =
                        TextStyle(
                                fontFamily = beVietnamProFamily,
                                fontWeight = FontWeight.Bold, // 700-Bold
                                fontSize = 20.sp, // H4
                                lineHeight = 24.sp,
                                letterSpacing = 0.sp
                        ),
                headlineMedium =
                        TextStyle(
                                fontFamily = beVietnamProFamily,
                                fontWeight = FontWeight.Medium, // 500-Medium
                                fontSize = 20.sp, // H4 M
                                lineHeight = 24.sp,
                                letterSpacing = 0.sp
                        ),
                headlineSmall =
                        TextStyle(
                                fontFamily = beVietnamProFamily,
                                fontWeight = FontWeight.Medium, // 500-Medium
                                fontSize = 18.sp, // H5
                                lineHeight = 22.sp,
                                letterSpacing = 0.sp
                        ),

                // Title styles - Title 1, Title 2, Title 3
                titleLarge =
                        TextStyle(
                                fontFamily = beVietnamProFamily,
                                fontWeight = FontWeight.Bold, // 700-Bold
                                fontSize = 18.sp, // Title 1
                                lineHeight = 22.sp,
                                letterSpacing = 0.sp
                        ),
                titleMedium =
                        TextStyle(
                                fontFamily = beVietnamProFamily,
                                fontWeight = FontWeight.Medium, // 500-Medium
                                fontSize = 16.sp, // Title 2
                                lineHeight = 20.sp,
                                letterSpacing = 0.sp
                        ),
                titleSmall =
                        TextStyle(
                                fontFamily = beVietnamProFamily,
                                fontWeight = FontWeight.Medium, // 500-Medium
                                fontSize = 14.sp, // Title 3
                                lineHeight = 20.sp,
                                letterSpacing = 0.sp
                        ),

                // Body styles - Body, Body 2, Body 3
                bodyLarge =
                        TextStyle(
                                fontFamily = beVietnamProFamily,
                                fontWeight = FontWeight.Normal, // 400-Regular
                                fontSize = 16.sp, // Body
                                lineHeight = 20.sp,
                                letterSpacing = 0.sp
                        ),
                bodyMedium =
                        TextStyle(
                                fontFamily = beVietnamProFamily,
                                fontWeight = FontWeight.Light, // 300-Light
                                fontSize = 14.sp, // Body 2
                                lineHeight = 20.sp,
                                letterSpacing = 0.sp
                        ),
                bodySmall =
                        TextStyle(
                                fontFamily = beVietnamProFamily,
                                fontWeight = FontWeight.Light, // 300-Light
                                fontSize = 12.sp, // Body 3
                                lineHeight = 16.sp,
                                letterSpacing = 0.sp
                        ),

                // Label styles - Button 1, Button 2, Button 3
                labelLarge =
                        TextStyle(
                                fontFamily = beVietnamProFamily,
                                fontWeight = FontWeight.SemiBold, // 600-Semi Bold
                                fontSize = 16.sp, // Button 1
                                lineHeight = 24.sp, // 1.5 ratio converted to sp
                                letterSpacing = 0.sp
                        ),
                labelMedium =
                        TextStyle(
                                fontFamily = beVietnamProFamily,
                                fontWeight = FontWeight.SemiBold, // 600-Semi Bold
                                fontSize = 14.sp, // Button 2
                                lineHeight = 21.sp, // 1.5 ratio converted to sp
                                letterSpacing = 0.sp
                        ),
                labelSmall =
                        TextStyle(
                                fontFamily = beVietnamProFamily,
                                fontWeight = FontWeight.SemiBold, // 600-Semi Bold
                                fontSize = 12.sp, // Button 3
                                lineHeight = 18.sp, // 1.5 ratio converted to sp
                                letterSpacing = 0.sp
                        ),
        )

// Keep the old Typography for backward compatibility
@Deprecated("Use MyTypography instead", ReplaceWith("MyTypography")) val Typography = MyTypography
