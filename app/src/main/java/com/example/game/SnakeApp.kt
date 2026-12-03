package com.example.game

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

// Elegant color constant palette for retro synthwave look
// Elegant color constant palette for Geometric Balance theme
object RetroColors {
    val DeepSpace = Color(0xFF1C1B1F)  // Charcoal gray
    val StarDark = Color(0xFF1C1B1F)
    val CardBg = Color(0xFF313033)     // Medium dark gray
    val BorderColor = Color(0xFF49454F) // Border color
    val GridLine = Color(0x1F4ADE80)   // Subtle green grid lines
    val NeonCyan = Color(0xFFD0BCFF)   // Lavender/light purple accent
    val NeonPink = Color(0xFF4ADE80)   // Neon green primary accent
    val NeonGreen = Color(0xFF4ADE80)  // Neon green snake segments
    val NeonOrange = Color(0xFFEF4444) // Neon red food / pulsing red
    val NeonYellow = Color(0xFFD0BCFF) // Lavender
    val TextMain = Color(0xFFE6E1E5)   // Main light text
    val TextMuted = Color(0xFFD0BCFF)  // Lavender helper text
}

@Composable
fun SnakeApp(viewModel: GameViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = RetroColors.DeepSpace
    ) {
        // Starfield animated canvas backdrop across all screens
        BackgroundStarfield()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            when (uiState.screen) {
                GameScreen.HOME -> HomeScreen(
                    highScore = uiState.highScore,
                    difficulty = uiState.difficulty.name,
                    onPlayClick = { viewModel.navigateTo(GameScreen.GAME) },
                    onSettingsClick = { viewModel.navigateTo(GameScreen.SETTINGS) },
                    onHighScoresClick = { viewModel.navigateTo(GameScreen.HIGH_SCORES) },
                    onExitClick = { (context as? Activity)?.finish() }
                )
                GameScreen.SETTINGS -> SettingsScreen(
                    uiState = uiState,
                    onSoundToggle = { sound, music, vib -> viewModel.updateAudioSettings(sound, music, vib) },
                    onDifficultyChange = { viewModel.setDifficulty(it) },
                    onBackClick = { viewModel.navigateTo(GameScreen.HOME) }
                )
                GameScreen.HIGH_SCORES -> HighScoresScreen(
                    highScore = uiState.highScore,
                    onClearClick = { viewModel.clearHighScore() },
                    onBackClick = { viewModel.navigateTo(GameScreen.HOME) }
                )
                GameScreen.GAME -> GameBoardScreen(
                    uiState = uiState,
                    viewModel = viewModel
                )
                GameScreen.GAME_OVER -> GameOverScreen(
                    score = uiState.score,
                    highScore = uiState.highScore,
                    onRestartClick = { viewModel.navigateTo(GameScreen.GAME) },
                    onHomeClick = { viewModel.navigateTo(GameScreen.HOME) }
                )
            }
        }
    }
}

@Composable
fun BackgroundStarfield() {
    val infiniteTransition = rememberInfiniteTransition(label = "GridPulse")
    val alphaAnim by infiniteTransition.animateFloat(
        initialValue = 0.05f,
        targetValue = 0.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "GridAlpha"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        // Draw deep slate backdrop
        drawRect(color = RetroColors.DeepSpace)

        // Draw geometric dot grid
        val dotColor = Color(0xFF4ADE80).copy(alpha = alphaAnim)
        val spacingPx = 24.dp.toPx()
        val radius = 1.5.dp.toPx()

        var y = 12.dp.toPx()
        while (y < size.height) {
            var x = 12.dp.toPx()
            while (x < size.width) {
                drawCircle(
                    color = dotColor,
                    radius = radius,
                    center = Offset(x, y)
                )
                x += spacingPx
            }
            y += spacingPx
        }
    }
}

@Composable
fun HomeScreen(
    highScore: Int,
    difficulty: String,
    onPlayClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onHighScoresClick: () -> Unit,
    onExitClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Geometric Balance Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "VERSION 2.4.0",
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        color = Color(0xFFD0BCFF),
                        fontFamily = FontFamily.Monospace
                    ),
                    modifier = Modifier.padding(bottom = 2.dp)
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "NEON",
                        style = TextStyle(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            color = Color.White,
                            fontFamily = FontFamily.SansSerif,
                            letterSpacing = (-1).sp
                        )
                    )
                    Text(
                        text = "SNAKE",
                        style = TextStyle(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF4ADE80),
                            fontFamily = FontFamily.SansSerif,
                            letterSpacing = (-1).sp
                        )
                    )
                }
            }

            // High Tech Gear button frame
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(RetroColors.CardBg)
                    .border(1.dp, RetroColors.BorderColor, RoundedCornerShape(16.dp))
                    .clickable { onSettingsClick() }
                    .testTag("settings_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = Color(0xFFD0BCFF),
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Geometric Central Preview Board (replaces the retro cabinet visual with premium design)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .shadow(16.dp, RoundedCornerShape(40.dp))
                .clip(RoundedCornerShape(40.dp))
                .border(4.dp, RetroColors.CardBg, RoundedCornerShape(40.dp))
                .background(Color(0xFF25232A))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val spacingPx = 20.dp.toPx()
                val radius = 1.5.dp.toPx()
                val dotColor = Color(0xFF4ADE80).copy(alpha = 0.08f)

                var y = 10.dp.toPx()
                while (y < size.height) {
                    var x = 10.dp.toPx()
                    while (x < size.width) {
                        drawCircle(
                            color = dotColor,
                            radius = radius,
                            center = Offset(x, y)
                        )
                        x += spacingPx
                    }
                    y += spacingPx
                }

                // Centered illustrative snake (3 segments of #4ADE80, 1 segment of white with pupil)
                val cellS = 18.dp.toPx()
                val centerX = size.width / 2f
                val centerY = size.height / 2f

                // Drawing segments (moving right)
                // Segment 3
                drawRoundRect(
                    color = RetroColors.NeonGreen,
                    topLeft = Offset(centerX - cellS * 2.5f, centerY - cellS / 2f),
                    size = Size(cellS - 2f, cellS - 2f),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
                // Segment 2
                drawRoundRect(
                    color = RetroColors.NeonGreen,
                    topLeft = Offset(centerX - cellS * 1.5f, centerY - cellS / 2f),
                    size = Size(cellS - 2f, cellS - 2f),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
                // Segment 1
                drawRoundRect(
                    color = RetroColors.NeonGreen,
                    topLeft = Offset(centerX - cellS * 0.5f, centerY - cellS / 2f),
                    size = Size(cellS - 2f, cellS - 2f),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
                // Head: White
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(centerX + cellS * 0.5f, centerY - cellS / 2f),
                    size = Size(cellS - 2f, cellS - 2f),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
                // Pupil
                drawCircle(
                    color = Color.Black,
                    radius = 2.5f.dp.toPx(),
                    center = Offset(centerX + cellS * 1.1f, centerY)
                )

                // Food: Red Pulsing Circle
                drawCircle(
                    color = Color(0xFFEF4444).copy(alpha = 0.25f),
                    radius = 14.dp.toPx(),
                    center = Offset(centerX - cellS * 3.5f, centerY - cellS * 3f)
                )
                drawCircle(
                    color = Color(0xFFEF4444),
                    radius = 7.dp.toPx(),
                    center = Offset(centerX - cellS * 3.5f, centerY - cellS * 3f)
                )
            }
        }

        // Two-column High Score / Level layout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // High Score Card
            Card(
                colors = CardDefaults.cardColors(containerColor = RetroColors.CardBg),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, RetroColors.BorderColor),
                modifier = Modifier
                    .weight(1f)
                    .shadow(4.dp, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "HIGH SCORE",
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                            color = Color(0xFFD0BCFF),
                            fontFamily = FontFamily.Monospace
                        ),
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Text(
                        text = "$highScore",
                        style = TextStyle(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace
                        )
                    )
                }
            }

            // Level/Difficulty Card
            Card(
                colors = CardDefaults.cardColors(containerColor = RetroColors.CardBg),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, RetroColors.BorderColor),
                modifier = Modifier
                    .weight(1f)
                    .shadow(4.dp, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "LEVEL",
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                            color = Color(0xFFD0BCFF),
                            fontFamily = FontFamily.Monospace
                        ),
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Text(
                        text = difficulty.uppercase(),
                        style = TextStyle(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace
                        )
                    )
                }
            }
        }

        // PLAY NOW Action Button (Primary)
        Button(
            onClick = onPlayClick,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD0BCFF)),
            shape = RoundedCornerShape(32.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .shadow(12.dp, RoundedCornerShape(32.dp))
                .testTag("play_button")
        ) {
            Text(
                text = "PLAY NOW",
                style = TextStyle(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF381E72),
                    fontFamily = FontFamily.SansSerif,
                    letterSpacing = 0.5.sp
                )
            )
        }

        // Secondary / Row of auxiliary buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // High Scores Button
            Button(
                onClick = onHighScoresClick,
                colors = ButtonDefaults.buttonColors(containerColor = RetroColors.CardBg),
                border = BorderStroke(1.dp, RetroColors.BorderColor),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("high_scores_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Leaderboard,
                        contentDescription = null,
                        tint = RetroColors.NeonPink,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SCORES",
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace
                        )
                    )
                }
            }

            // Exit Button
            OutlinedButton(
                onClick = onExitClick,
                border = BorderStroke(1.5.dp, Color(0xFFEF4444).copy(alpha = 0.8f)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("exit_button")
            ) {
                Text(
                    text = "EXIT",
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFEF4444),
                        fontFamily = FontFamily.Monospace
                    )
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(
    uiState: GameUiState,
    onSoundToggle: (Boolean, Boolean, Boolean) -> Unit,
    onDifficultyChange: (Difficulty) -> Unit,
    onBackClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Styled Header Row with Modern Back Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(RetroColors.CardBg)
                    .border(1.dp, RetroColors.BorderColor, RoundedCornerShape(16.dp))
                    .clickable { onBackClick() }
                    .testTag("back_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color(0xFFD0BCFF),
                    modifier = Modifier.size(24.dp)
                )
            }

            Text(
                text = "SETTINGS",
                style = TextStyle(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    fontFamily = FontFamily.SansSerif,
                    letterSpacing = (-0.5).sp
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 48.dp),
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Sound Settings Card
        Card(
            colors = CardDefaults.cardColors(containerColor = RetroColors.CardBg),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, RetroColors.BorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Sound Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (uiState.isSoundOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Sound Effect Setting",
                            tint = Color(0xFFD0BCFF),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "Sound Effects",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                fontFamily = FontFamily.SansSerif
                            )
                            Text(
                                "Mute/Unmute game beeps",
                                color = RetroColors.TextMuted,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.SansSerif
                            )
                        }
                    }
                    Switch(
                        checked = uiState.isSoundOn,
                        onCheckedChange = { onSoundToggle(it, uiState.isMusicOn, uiState.isVibrationOn) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF4ADE80),
                            uncheckedThumbColor = Color(0xFF938F99),
                            uncheckedTrackColor = Color(0xFF25232A)
                        )
                    )
                }

                HorizontalDivider(color = RetroColors.BorderColor, thickness = 1.dp)

                // Music Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (uiState.isMusicOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Music Setting",
                            tint = Color(0xFFD0BCFF),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "Music Loop",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                fontFamily = FontFamily.SansSerif
                            )
                            Text(
                                "Synth BGM loops",
                                color = RetroColors.TextMuted,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.SansSerif
                            )
                        }
                    }
                    Switch(
                        checked = uiState.isMusicOn,
                        onCheckedChange = { onSoundToggle(uiState.isSoundOn, it, uiState.isVibrationOn) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF4ADE80),
                            uncheckedThumbColor = Color(0xFF938F99),
                            uncheckedTrackColor = Color(0xFF25232A)
                        )
                    )
                }

                HorizontalDivider(color = RetroColors.BorderColor, thickness = 1.dp)

                // Vibration Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Vibration,
                            contentDescription = "Vibration Setting",
                            tint = Color(0xFFD0BCFF),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "Haptic Feedback",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                fontFamily = FontFamily.SansSerif
                            )
                            Text(
                                "Vibrate on crash",
                                color = RetroColors.TextMuted,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.SansSerif
                            )
                        }
                    }
                    Switch(
                        checked = uiState.isVibrationOn,
                        onCheckedChange = { onSoundToggle(uiState.isSoundOn, uiState.isMusicOn, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF4ADE80),
                            uncheckedThumbColor = Color(0xFF938F99),
                            uncheckedTrackColor = Color(0xFF25232A)
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Difficulty Selection Card
        Card(
            colors = CardDefaults.cardColors(containerColor = RetroColors.CardBg),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, RetroColors.BorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "ARCADE SPEED",
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        color = Color(0xFFD0BCFF),
                        fontFamily = FontFamily.Monospace
                    )
                )
                Text(
                    text = "Snake moves faster at higher levels",
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = RetroColors.TextMuted,
                        fontFamily = FontFamily.SansSerif
                    ),
                    modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF25232A))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Difficulty.values().forEach { diff ->
                        val isSelected = uiState.difficulty == diff
                        val containerColor = if (isSelected) {
                            Color(0xFF4ADE80)
                        } else {
                            Color.Transparent
                        }
                        val textColor = if (isSelected) Color.Black else Color(0xFFD0BCFF)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(containerColor)
                                .clickable { onDifficultyChange(diff) }
                                .testTag("difficulty_${diff.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = diff.name,
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = textColor
                                )
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // SAVE & BACK primary action button
        Button(
            onClick = onBackClick,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD0BCFF)),
            shape = RoundedCornerShape(32.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .shadow(12.dp, RoundedCornerShape(32.dp))
                .testTag("back_button_settings")
        ) {
            Text(
                "SAVE & BACK",
                style = TextStyle(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF381E72),
                    fontFamily = FontFamily.SansSerif
                )
            )
        }
    }
}

@Composable
fun HighScoresScreen(
    highScore: Int,
    onClearClick: () -> Unit,
    onBackClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(RetroColors.CardBg)
                    .border(1.dp, RetroColors.BorderColor, RoundedCornerShape(16.dp))
                    .clickable { onBackClick() }
                    .testTag("back_button_high_scores"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color(0xFFD0BCFF),
                    modifier = Modifier.size(24.dp)
                )
            }

            Text(
                text = "HIGH SCORES",
                style = TextStyle(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    fontFamily = FontFamily.SansSerif,
                    letterSpacing = (-0.5).sp
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 48.dp),
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = RetroColors.CardBg),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, RetroColors.BorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = "Gold Medal",
                    tint = Color(0xFF4ADE80),
                    modifier = Modifier.size(80.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "CURRENT CHAMPION",
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        color = Color(0xFFD0BCFF),
                        fontFamily = FontFamily.Monospace
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "$highScore PTS",
                    style = TextStyle(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Can you beat your own limit?",
                    style = TextStyle(
                        fontSize = 13.sp,
                        color = RetroColors.TextMuted,
                        fontFamily = FontFamily.SansSerif
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Reset Score Button (secondary action outline)
        OutlinedButton(
            onClick = onClearClick,
            border = BorderStroke(1.5.dp, Color(0xFFEF4444).copy(alpha = 0.8f)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("clear_button")
        ) {
            Text(
                "RESET HIGH SCORE",
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFEF4444),
                    fontFamily = FontFamily.Monospace
                )
            )
        }

        // Back Button (Primary)
        Button(
            onClick = onBackClick,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD0BCFF)),
            shape = RoundedCornerShape(32.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .shadow(12.dp, RoundedCornerShape(32.dp))
        ) {
            Text(
                "GO BACK",
                style = TextStyle(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF381E72),
                    fontFamily = FontFamily.SansSerif
                )
            )
        }
    }
}

@Composable
fun GameBoardScreen(
    uiState: GameUiState,
    viewModel: GameViewModel
) {
    var accumulatedDragX by remember { mutableStateOf(0f) }
    var accumulatedDragY by remember { mutableStateOf(0f) }
    var dragDirectionChosen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // TOP HEADER SCORE PANEL
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Score Display
            Card(
                colors = CardDefaults.cardColors(containerColor = RetroColors.CardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, RetroColors.BorderColor),
                modifier = Modifier.widthIn(min = 90.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("SCORE", fontSize = 10.sp, color = Color(0xFFD0BCFF), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Text("${uiState.score}", fontSize = 16.sp, color = Color.White, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                }
            }

            // Game State title or paused label
            Text(
                text = if (uiState.isPaused) "PAUSED" else if (uiState.countdown > 0) "GET READY" else "PLAYING",
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = if (uiState.isPaused) Color(0xFFEF4444) else Color(0xFF4ADE80),
                    letterSpacing = 1.5.sp,
                    fontSize = 14.sp
                )
            )

            // High Score & Pause Display
            Row(verticalAlignment = Alignment.CenterVertically) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = RetroColors.CardBg),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RetroColors.BorderColor),
                    modifier = Modifier.widthIn(min = 90.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("HIGH", fontSize = 10.sp, color = Color(0xFFD0BCFF), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text("${uiState.highScore}", fontSize = 16.sp, color = Color.White, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(RetroColors.CardBg)
                        .border(1.dp, RetroColors.BorderColor, RoundedCornerShape(12.dp))
                        .clickable { viewModel.togglePause() }
                        .testTag("pause_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (uiState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = "Pause Game",
                        tint = Color(0xFFD0BCFF),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // CANVAS GAME BOARD WITH SWIPE DETECTION
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, RetroColors.BorderColor, RoundedCornerShape(24.dp))
                .background(Color(0xFF25232A))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            accumulatedDragX = 0f
                            accumulatedDragY = 0f
                            dragDirectionChosen = false
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (!dragDirectionChosen && !uiState.isPaused && uiState.countdown == 0) {
                                accumulatedDragX += dragAmount.x
                                accumulatedDragY += dragAmount.y
                                val minSwipeDistance = 30f // pixels

                                if (abs(accumulatedDragX) > minSwipeDistance || abs(accumulatedDragY) > minSwipeDistance) {
                                    if (abs(accumulatedDragX) > abs(accumulatedDragY)) {
                                        if (accumulatedDragX > 0) viewModel.onSwipe(Direction.RIGHT)
                                        else viewModel.onSwipe(Direction.LEFT)
                                    } else {
                                        if (accumulatedDragY > 0) viewModel.onSwipe(Direction.DOWN)
                                        else viewModel.onSwipe(Direction.UP)
                                    }
                                    dragDirectionChosen = true
                                }
                            }
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cellWidth = size.width / viewModel.gridWidth
                val cellHeight = size.height / viewModel.gridHeight

                // Draw Grid Lines (Neon scanlines effect)
                for (x in 0..viewModel.gridWidth) {
                    drawLine(
                        color = RetroColors.GridLine,
                        start = Offset(x * cellWidth, 0f),
                        end = Offset(x * cellWidth, size.height),
                        strokeWidth = 1f
                    )
                }
                for (y in 0..viewModel.gridHeight) {
                    drawLine(
                        color = RetroColors.GridLine,
                        start = Offset(0f, y * cellHeight),
                        end = Offset(size.width, y * cellHeight),
                        strokeWidth = 1f
                    )
                }

                // Draw Food with pulsing halo animation
                val foodX = uiState.food.x * cellWidth
                val foodY = uiState.food.y * cellHeight
                val centerOffset = Offset(foodX + cellWidth / 2, foodY + cellHeight / 2)
                val baseRadius = (cellWidth * 0.4f).coerceAtMost(cellHeight * 0.4f)
                val animatedRadius = baseRadius * uiState.foodPulseScale

                // Glow ring
                drawCircle(
                    color = Color(uiState.foodColor).copy(alpha = 0.25f),
                    radius = animatedRadius * 1.5f,
                    center = centerOffset
                )
                // Inner solid circle
                drawCircle(
                    color = Color(uiState.foodColor),
                    radius = animatedRadius,
                    center = centerOffset
                )

                // Draw Snake Body
                val gap = 1.5f
                uiState.snake.forEachIndexed { index, segment ->
                    val isHead = index == 0
                    val segX = segment.x * cellWidth
                    val segY = segment.y * cellHeight

                    if (isHead) {
                        // Draw distinct Neon Cyan Head with rounded corners
                        drawRoundRect(
                            color = RetroColors.NeonCyan,
                            topLeft = Offset(segX + gap, segY + gap),
                            size = Size(cellWidth - gap * 2, cellHeight - gap * 2),
                            cornerRadius = CornerRadius(16f),
                        )

                        // Draw Animated Eyes
                        if (!uiState.eyeBlinkState) {
                            // Calculate eye coordinates depending on direction
                            val eyeOffsetW = cellWidth * 0.18f
                            val eyeOffsetH = cellHeight * 0.18f
                            val eyeRadius = cellWidth * 0.15f
                            val pupilRadius = cellWidth * 0.08f

                            var leftEye = Offset(0f, 0f)
                            var rightEye = Offset(0f, 0f)
                            var leftPupil = Offset(0f, 0f)
                            var rightPupil = Offset(0f, 0f)

                            val headCenter = Offset(segX + cellWidth / 2, segY + cellHeight / 2)

                            when (uiState.direction) {
                                Direction.UP -> {
                                    leftEye = Offset(headCenter.x - eyeOffsetW * 1.3f, headCenter.y - eyeOffsetH)
                                    rightEye = Offset(headCenter.x + eyeOffsetW * 1.3f, headCenter.y - eyeOffsetH)
                                    leftPupil = Offset(leftEye.x, leftEye.y - 2f)
                                    rightPupil = Offset(rightEye.x, rightEye.y - 2f)
                                }
                                Direction.DOWN -> {
                                    leftEye = Offset(headCenter.x - eyeOffsetW * 1.3f, headCenter.y + eyeOffsetH)
                                    rightEye = Offset(headCenter.x + eyeOffsetW * 1.3f, headCenter.y + eyeOffsetH)
                                    leftPupil = Offset(leftEye.x, leftEye.y + 2f)
                                    rightPupil = Offset(rightEye.x, rightEye.y + 2f)
                                }
                                Direction.LEFT -> {
                                    leftEye = Offset(headCenter.x - eyeOffsetW, headCenter.y - eyeOffsetH * 1.3f)
                                    rightEye = Offset(headCenter.x - eyeOffsetW, headCenter.y + eyeOffsetH * 1.3f)
                                    leftPupil = Offset(leftEye.x - 2f, leftEye.y)
                                    rightPupil = Offset(rightEye.x - 2f, rightEye.y)
                                }
                                Direction.RIGHT -> {
                                    leftEye = Offset(headCenter.x + eyeOffsetW, headCenter.y - eyeOffsetH * 1.3f)
                                    rightEye = Offset(headCenter.x + eyeOffsetW, headCenter.y + eyeOffsetH * 1.3f)
                                    leftPupil = Offset(leftEye.x + 2f, leftEye.y)
                                    rightPupil = Offset(rightEye.x + 2f, rightEye.y)
                                }
                            }

                            // Draw Sclera (White)
                            drawCircle(color = Color.White, radius = eyeRadius, center = leftEye)
                            drawCircle(color = Color.White, radius = eyeRadius, center = rightEye)
                            // Draw Pupils (Black)
                            drawCircle(color = Color.Black, radius = pupilRadius, center = leftPupil)
                            drawCircle(color = Color.Black, radius = pupilRadius, center = rightPupil)
                        } else {
                            // Blinking: draw short slits for eyes instead of white circles
                            val eyeOffsetW = cellWidth * 0.18f
                            val eyeOffsetH = cellHeight * 0.18f
                            val headCenter = Offset(segX + cellWidth / 2, segY + cellHeight / 2)
                            val slitLen = cellWidth * 0.14f

                            if (uiState.direction == Direction.UP || uiState.direction == Direction.DOWN) {
                                val ey1 = if (uiState.direction == Direction.UP) headCenter.y - eyeOffsetH else headCenter.y + eyeOffsetH
                                drawLine(color = Color.Black, start = Offset(headCenter.x - eyeOffsetW * 1.6f, ey1), end = Offset(headCenter.x - eyeOffsetW * 1f, ey1), strokeWidth = 3f)
                                drawLine(color = Color.Black, start = Offset(headCenter.x + eyeOffsetW * 1f, ey1), end = Offset(headCenter.x + eyeOffsetW * 1.6f, ey1), strokeWidth = 3f)
                            } else {
                                val ex1 = if (uiState.direction == Direction.LEFT) headCenter.x - eyeOffsetW else headCenter.x + eyeOffsetW
                                drawLine(color = Color.Black, start = Offset(ex1, headCenter.y - eyeOffsetH * 1.6f), end = Offset(ex1, headCenter.y - eyeOffsetH * 1f), strokeWidth = 3f)
                                drawLine(color = Color.Black, start = Offset(ex1, headCenter.y + eyeOffsetH * 1f), end = Offset(ex1, headCenter.y + eyeOffsetH * 1.6f), strokeWidth = 3f)
                            }
                        }
                    } else {
                        // Draw snake body with a neon green glow
                        drawRoundRect(
                            color = RetroColors.NeonGreen,
                            topLeft = Offset(segX + gap, segY + gap),
                            size = Size(cellWidth - gap * 2, cellHeight - gap * 2),
                            cornerRadius = CornerRadius(12f)
                        )
                    }
                }

                // Draw Particle Explosions
                uiState.particles.forEach { p ->
                    val px = p.x * cellWidth
                    val py = p.y * cellHeight
                    val lifePercent = p.age.toFloat() / p.ageMax
                    val alpha = (1.0f - lifePercent).coerceIn(0f, 1f)

                    drawCircle(
                        color = Color(p.color).copy(alpha = alpha),
                        radius = p.size * (1.2f - lifePercent),
                        center = Offset(px, py)
                    )
                }
            }

            // Countdown screen overlay
            if (uiState.countdown > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${uiState.countdown}",
                        fontSize = 80.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        color = RetroColors.NeonPink
                    )
                }
            }

            // Pause screen overlay
            if (uiState.isPaused) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f))
                        .clickable { viewModel.togglePause() },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.PauseCircle,
                            contentDescription = "Paused Icon",
                            tint = RetroColors.NeonCyan,
                            modifier = Modifier.size(72.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "GAME PAUSED",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = RetroColors.TextMain
                        )
                        Text(
                            text = "Tap screen to resume",
                            fontSize = 14.sp,
                            fontFamily = FontFamily.Monospace,
                            color = RetroColors.TextMuted,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }

        // ACCESSIBILITY TACTILE D-PAD ARROW CONTROLS (At the bottom, compact, perfect layout)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp, top = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Row 1: UP
            Row(horizontalArrangement = Arrangement.Center) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(RetroColors.CardBg)
                        .border(1.dp, RetroColors.BorderColor, RoundedCornerShape(16.dp))
                        .clickable { viewModel.onSwipe(Direction.UP) }
                        .testTag("dpad_up"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "D-Pad Up", tint = Color(0xFFD0BCFF), modifier = Modifier.size(36.dp))
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            // Row 2: LEFT, CENTER (Spacer/Status), RIGHT
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(RetroColors.CardBg)
                        .border(1.dp, RetroColors.BorderColor, RoundedCornerShape(16.dp))
                        .clickable { viewModel.onSwipe(Direction.LEFT) }
                        .testTag("dpad_left"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "D-Pad Left", tint = Color(0xFFD0BCFF), modifier = Modifier.size(36.dp))
                }
                Spacer(modifier = Modifier.width(36.dp))
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(RetroColors.CardBg)
                        .border(1.dp, RetroColors.BorderColor, RoundedCornerShape(16.dp))
                        .clickable { viewModel.onSwipe(Direction.RIGHT) }
                        .testTag("dpad_right"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "D-Pad Right", tint = Color(0xFFD0BCFF), modifier = Modifier.size(36.dp))
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            // Row 3: DOWN
            Row(horizontalArrangement = Arrangement.Center) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(RetroColors.CardBg)
                        .border(1.dp, RetroColors.BorderColor, RoundedCornerShape(16.dp))
                        .clickable { viewModel.onSwipe(Direction.DOWN) }
                        .testTag("dpad_down"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "D-Pad Down", tint = Color(0xFFD0BCFF), modifier = Modifier.size(36.dp))
                }
            }
        }
    }
}

@Composable
fun GameOverScreen(
    score: Int,
    highScore: Int,
    onRestartClick: () -> Unit,
    onHomeClick: () -> Unit
) {
    val isNewHighScore = score >= highScore && score > 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Dramatic Title
        Text(
            text = "GAME OVER",
            style = TextStyle(
                fontSize = 36.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFFEF4444),
                fontFamily = FontFamily.SansSerif,
                letterSpacing = (-1).sp
            )
        )
        Text(
            text = "YOU CRASHED!",
            style = TextStyle(
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = RetroColors.TextMuted,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.5.sp
            ),
            modifier = Modifier.padding(bottom = 32.dp)
        )

        // Celebration layout for new high score
        if (isNewHighScore) {
            Card(
                colors = CardDefaults.cardColors(containerColor = RetroColors.CardBg),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color(0xFF4ADE80)),
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .padding(bottom = 24.dp)
                    .shadow(16.dp, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = "New Personal Best",
                        tint = Color(0xFF4ADE80),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "NEW RECORD!",
                        color = Color(0xFF4ADE80),
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 20.sp
                    )
                    Text(
                        "Score: $score pts",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 18.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        } else {
            // Normal Scoreboard
            Card(
                colors = CardDefaults.cardColors(containerColor = RetroColors.CardBg),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, RetroColors.BorderColor),
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .padding(bottom = 24.dp)
                    .shadow(8.dp, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("FINAL SCORE", color = Color(0xFFD0BCFF), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("$score", color = Color.White, fontSize = 20.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold)
                    }
                    HorizontalDivider(color = RetroColors.BorderColor, thickness = 1.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("BEST SCORE", color = Color(0xFFD0BCFF), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("$highScore", color = Color(0xFF4ADE80), fontSize = 20.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Actions
        Button(
            onClick = onRestartClick,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD0BCFF)),
            shape = RoundedCornerShape(32.dp),
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .height(60.dp)
                .shadow(12.dp, RoundedCornerShape(32.dp))
                .testTag("play_again_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Replay, contentDescription = null, tint = Color(0xFF381E72), modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "PLAY AGAIN",
                    style = TextStyle(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF381E72),
                        fontFamily = FontFamily.SansSerif
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = onHomeClick,
            colors = ButtonDefaults.buttonColors(containerColor = RetroColors.CardBg),
            border = BorderStroke(1.dp, RetroColors.BorderColor),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .height(52.dp)
                .testTag("home_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Home, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "MAIN MENU",
                    style = TextStyle(
                        fontSize = 14.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.SansSerif
                    )
                )
            }
        }
    }
}
