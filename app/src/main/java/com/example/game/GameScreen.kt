package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.HighScore
import java.util.*
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun AnimatedMenuBackground(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "menu_bg_infinite")
    
    val gridPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "grid_phase"
    )

    val starPoints = remember {
        List(15) {
            Offset(Random.nextFloat(), Random.nextFloat())
        }
    }

    val stardustOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "stardust"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF0F141C), Color(0xFF152232), Color(0xFF0B0E14))
            )
        )

        val linesCount = 8
        for (i in 0..linesCount) {
            val xStart = (w / linesCount) * i
            drawLine(
                color = Color(0xFF00FFCC).copy(alpha = 0.08f),
                start = Offset(xStart, h),
                end = Offset(w / 2f, h * 0.15f),
                strokeWidth = 1.dp.toPx()
            )
        }

        val gridLines = 11
        val cellHeight = h / gridLines
        val offsetPx = gridPhase * cellHeight
        
        for (i in -1..gridLines) {
            val drawY = i * cellHeight + offsetPx
            val progressY = (drawY / h).coerceIn(0f, 1f)
            val lineAlpha = (progressY * 0.18f).coerceIn(0.01f, 0.18f)
            
            drawLine(
                color = Color(0xFF00FFCC).copy(alpha = lineAlpha),
                start = Offset(0f, drawY),
                end = Offset(w, drawY),
                strokeWidth = 1.dp.toPx()
            )
        }

        starPoints.forEach { star ->
            val starX = star.x * w
            val starY = ((star.y + stardustOffset) % 1.0f) * h
            val sizeRad = 2.dp.toPx()
            val starAlpha = (1f - (starY / h)).coerceIn(0f, 1f) * 0.5f
            
            drawCircle(
                color = Color(0xFF00FFF5).copy(alpha = starAlpha),
                radius = sizeRad,
                center = Offset(starX, starY)
            )
        }
    }
}

@Composable
fun LiveCarPreview(
    modelIndex: Int,
    paintColor: Long,
    stripeColor: Long,
    spoilerIndex: Int,
    bodyKitIndex: Int,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "car_preview_infinite")
    
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    val translationY by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float"
    )

    Box(
        modifier = modifier
            .size(240.dp, 160.dp)
            .offset(y = translationY.dp)
            .background(Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        // Glowing halo base shadows below vehicle
        Box(
            modifier = Modifier
                .size(160.dp, 100.dp)
                .alpha(pulseGlow)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(paintColor).copy(alpha = 0.5f), Color.Transparent)
                    )
                )
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            
            // Draw car rotated horizontally for a beautiful profile in customization menu
            withTransform({
                // Profile view has nose pointing left
                rotate(270f, Offset(cx, cy))
            }) {
                drawPlayerCustomCar(
                    cX = cx,
                    cY = cy,
                    width = 65.dp.toPx(),
                    height = 120.dp.toPx(),
                    modelIndex = modelIndex,
                    paintColorLong = paintColor,
                    stripeColorLong = stripeColor,
                    spoilerIdx = spoilerIndex,
                    bodyKitIdx = bodyKitIndex
                )
            }
        }
    }
}

fun DrawScope.drawPlayerCustomCar(
    cX: Float,
    cY: Float,
    width: Float,
    height: Float,
    modelIndex: Int,
    paintColorLong: Long,
    stripeColorLong: Long,
    spoilerIdx: Int,
    bodyKitIdx: Int
) {
    val left = cX - width / 2
    val top = cY - height / 2

    // A. Visual Neon Underglow Shadows
    if (bodyKitIdx == 3) {
        drawRoundRect(
            color = Color(0xFF00FFCC).copy(alpha = 0.45f),
            topLeft = Offset(left - 5.dp.toPx(), top - 1.dp.toPx()),
            size = Size(width + 10.dp.toPx(), height + 2.dp.toPx()),
            cornerRadius = CornerRadius(10.dp.toPx())
        )
    }

    // B. Wheels Setup
    val wheelW = width * 0.16f
    val wheelH = height * 0.22f
    val wheelColor = Color(0xFF131118)

    // Four tires
    drawRoundRect(wheelColor, Offset(left - wheelW * 0.35f, top + height * 0.12f), Size(wheelW, wheelH), CornerRadius(2.dp.toPx()))
    drawRoundRect(wheelColor, Offset(left + width - wheelW * 0.65f, top + height * 0.12f), Size(wheelW, wheelH), CornerRadius(2.dp.toPx()))
    drawRoundRect(wheelColor, Offset(left - wheelW * 0.35f, top + height * 0.66f), Size(wheelW, wheelH), CornerRadius(2.dp.toPx()))
    drawRoundRect(wheelColor, Offset(left + width - wheelW * 0.65f, top + height * 0.66f), Size(wheelW, wheelH), CornerRadius(2.dp.toPx()))

    // C. Widebody Kits flared side fenders
    val primaryColor = Color(paintColorLong)
    if (bodyKitIdx >= 2) {
        drawRect(color = primaryColor.copy(alpha = 0.7f), topLeft = Offset(left - 2.dp.toPx(), top + height * 0.3f), size = Size(2.dp.toPx(), height * 0.4f))
        drawRect(color = primaryColor.copy(alpha = 0.7f), topLeft = Offset(left + width, top + height * 0.3f), size = Size(2.dp.toPx(), height * 0.4f))
    }

    // D. Main Body Geometry depending on Model Selection Index
    when (modelIndex) {
        1 -> {
            // Model 1: Yarı Sürat Coupe
            val path = Path().apply {
                moveTo(cX, top + height * 0.05f)
                lineTo(left + width * 0.08f, top + height * 0.12f)
                lineTo(left + width * 0.05f, top + height * 0.95f)
                lineTo(left + width * 0.95f, top + height * 0.95f)
                lineTo(left + width * 0.92f, top + height * 0.12f)
                close()
            }
            drawPath(path, color = primaryColor)
        }
        2 -> {
            // Model 2: Pist Kasırgası Supercar
            val path = Path().apply {
                moveTo(cX, top)
                cubicTo(cX - width * 0.42f, top + height * 0.12f, cX - width * 0.46f, top + height * 0.75f, cX - width * 0.45f, top + height * 0.95f)
                lineTo(cX + width * 0.45f, top + height * 0.95f)
                cubicTo(cX + width * 0.46f, top + height * 0.75f, cX + width * 0.42f, top + height * 0.12f, cX, top)
                close()
            }
            drawPath(path, color = primaryColor)
        }
        3 -> {
            // Model 3: Vale Kralı Hypercar
            val path = Path().apply {
                moveTo(cX, top)
                cubicTo(cX - width * 0.4f, top + height * 0.05f, cX - width * 0.52f, top + height * 0.65f, cX - width * 0.44f, top + height * 0.98f)
                lineTo(cX + width * 0.44f, top + height * 0.98f)
                cubicTo(cX + width * 0.52f, top + height * 0.65f, cX + width * 0.4f, top + height * 0.05f, cX, top)
                close()
            }
            drawPath(path, color = primaryColor)
        }
        else -> {
            // Model 0: Retro Sedan base block
            drawRoundRect(
                color = primaryColor,
                topLeft = Offset(left, top + height * 0.06f),
                size = Size(width, height * 0.88f),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
        }
    }

    // E. Custom Dual Central Racing Stripes
    if (stripeColorLong != 0x00000000L) {
        val stripColorOb = Color(stripeColorLong)
        val stripeW = width * 0.07f
        drawRect(
            color = stripColorOb,
            topLeft = Offset(cX - stripeW - 1.dp.toPx(), top + height * 0.15f),
            size = Size(stripeW, height * 0.72f)
        )
        drawRect(
            color = stripColorOb,
            topLeft = Offset(cX + 1.dp.toPx(), top + height * 0.15f),
            size = Size(stripeW, height * 0.72f)
        )
    }

    // F. Windows Glass Canopy
    val glassCol = Color(0xB380DEEA)
    val canopy = Path().apply {
        moveTo(cX - width * 0.25f, top + height * 0.38f)
        lineTo(cX + width * 0.25f, top + height * 0.38f)
        lineTo(cX + width * 0.20f, top + height * 0.54f)
        lineTo(cX - width * 0.20f, top + height * 0.54f)
        close()
    }
    drawPath(canopy, color = glassCol)

    val rearGlass = Path().apply {
        moveTo(cX - width * 0.22f, top + height * 0.72f)
        lineTo(cX + width * 0.22f, top + height * 0.72f)
        lineTo(cX + width * 0.18f, top + height * 0.82f)
        lineTo(cX - width * 0.18f, top + height * 0.82f)
        close()
    }
    drawPath(rearGlass, color = Color(0x9908060D))

    // G. Wings/Spoilers
    if (spoilerIdx > 0) {
        val spoilerCol = when (spoilerIdx) {
            1 -> Color(0xFF212121)
            2 -> primaryColor
            else -> Color(0xFF13151A)
        }
        val wingSpanWidth = when (spoilerIdx) {
            1 -> width * 1.1f
            2 -> width * 1.25f
            else -> width * 1.38f
        }
        val wingThickness = 4.dp.toPx()

        drawRoundRect(
            color = spoilerCol,
            topLeft = Offset(cX - wingSpanWidth / 2f, top + height * 0.91f),
            size = Size(wingSpanWidth, wingThickness),
            cornerRadius = CornerRadius(1.dp.toPx())
        )
    }

    // H. Front Lamps (Glowing Cyan headlights)
    drawCircle(Color(0xFF00FFCC), radius = 2.dp.toPx(), center = Offset(left + width * 0.16f, top + 4.dp.toPx()))
    drawCircle(Color(0xFF00FFCC), radius = 2.dp.toPx(), center = Offset(left + width * 0.84f, top + 4.dp.toPx()))

    // Taillights
    drawRect(Color(0xFFFF0D44), topLeft = Offset(left + width * 0.10f, top + height - 2.dp.toPx()), size = Size(width * 0.15f, 2.dp.toPx()))
    drawRect(Color(0xFFFF0D44), topLeft = Offset(left + width * 0.75f, top + height - 2.dp.toPx()), size = Size(width * 0.15f, 2.dp.toPx()))
}

fun DrawScope.drawOpponentParkedCar(cX: Float, cY: Float, width: Float, height: Float, colorLong: Long) {
    val left = cX - width / 2
    val top = cY - height / 2

    // Wheels
    val wheelW = width * 0.16f
    val wheelH = height * 0.22f
    val wheelColor = Color(0xFF14141A)
    drawRoundRect(wheelColor, Offset(left - wheelW * 0.35f, top + height * 0.12f), Size(wheelW, wheelH), CornerRadius(2f))
    drawRoundRect(wheelColor, Offset(left + width - wheelW * 0.65f, top + height * 0.12f), Size(wheelW, wheelH), CornerRadius(2f))
    drawRoundRect(wheelColor, Offset(left - wheelW * 0.35f, top + height * 0.66f), Size(wheelW, wheelH), CornerRadius(2f))
    drawRoundRect(wheelColor, Offset(left + width - wheelW * 0.65f, top + height * 0.66f), Size(wheelW, wheelH), CornerRadius(2f))

    // Body
    drawRoundRect(Color(colorLong), Offset(left, top + height * 0.05f), Size(width, height * 0.9f), CornerRadius(4f))
    // Glass
    drawRect(Color(0xCC1A232F), Offset(left + width * 0.15f, top + height * 0.35f), Size(width * 0.7f, height * 0.4f))
    drawRect(Color(0x99CFD8DC), Offset(left + width * 0.18f, top + height * 0.38f), Size(width * 0.64f, height * 0.12f))
}

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val selectedLevel by viewModel.selectedLevel.collectAsStateWithLifecycle()
    val unlockedLevelId by viewModel.unlockedLevelId.collectAsStateWithLifecycle()
    val starsEarned by viewModel.starsEarned.collectAsStateWithLifecycle()

    // Physics
    val playerX by viewModel.playerX.collectAsStateWithLifecycle()
    val playerY by viewModel.playerY.collectAsStateWithLifecycle()
    val playerAngle by viewModel.playerAngle.collectAsStateWithLifecycle()
    val playerSpeed by viewModel.playerSpeed.collectAsStateWithLifecycle()
    val steerAngle by viewModel.steerAngle.collectAsStateWithLifecycle()
    val currentGear by viewModel.currentGear.collectAsStateWithLifecycle()

    // Mechanics / stats
    val timeLeftSeconds by viewModel.timeLeftSeconds.collectAsStateWithLifecycle()
    val collisionCount by viewModel.collisionCount.collectAsStateWithLifecycle()
    val maxCollisionsAllowed by viewModel.maxCollisionsAllowed.collectAsStateWithLifecycle()
    val successProgress by viewModel.successProgress.collectAsStateWithLifecycle()
    val precisionPercentage by viewModel.precisionPercentage.collectAsStateWithLifecycle()
    val isInParkingZone by viewModel.isInParkingZone.collectAsStateWithLifecycle()
    val precisionBonusCoins by viewModel.precisionBonusCoins.collectAsStateWithLifecycle()
    val precisionRatingText by viewModel.precisionRatingText.collectAsStateWithLifecycle()
    val earnedCoins by viewModel.earnedCoins.collectAsStateWithLifecycle()
    val gainedStars by viewModel.gainedStars.collectAsStateWithLifecycle()
    val particles by viewModel.particles.collectAsStateWithLifecycle()

    // Customization states
    val totalCoins by viewModel.totalCoins.collectAsStateWithLifecycle()
    val currentModelIndex by viewModel.currentModelIndex.collectAsStateWithLifecycle()
    val currentPaintColor by viewModel.currentPaintColor.collectAsStateWithLifecycle()
    val currentStripeColor by viewModel.currentStripeColor.collectAsStateWithLifecycle()
    val currentSpoilerIndex by viewModel.currentSpoilerIndex.collectAsStateWithLifecycle()
    val currentBodyKitIndex by viewModel.currentBodyKitIndex.collectAsStateWithLifecycle()
    val engineLevel by viewModel.engineLevel.collectAsStateWithLifecycle()
    val tiresLevel by viewModel.tiresLevel.collectAsStateWithLifecycle()
    val unlockedParts by viewModel.unlockedParts.collectAsStateWithLifecycle()
    val shakeDurationMs by viewModel.shakeDurationMs.collectAsStateWithLifecycle()

    val topScores by viewModel.topScores.collectAsStateWithLifecycle()

    // Core Tick Loop
    LaunchedEffect(gameState) {
        if (gameState == GameState.PLAYING) {
            var lastTime = System.currentTimeMillis()
            while (true) {
                withFrameMillis {
                    val now = System.currentTimeMillis()
                    val delta = (now - lastTime).coerceIn(1L, 40L)
                    lastTime = now
                    viewModel.tickGame(delta)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F1115))
    ) {
        when (gameState) {
            GameState.MENU -> {
                MainMenuView(
                    totalCoins = totalCoins,
                    topScores = topScores,
                    currentModelIndex = currentModelIndex,
                    paintColor = currentPaintColor,
                    stripeColor = currentStripeColor,
                    spoilerIndex = currentSpoilerIndex,
                    bodyKitIndex = currentBodyKitIndex,
                    onPlayClick = { viewModel.setGameState(GameState.LEVELS) },
                    onGarageClick = { viewModel.setGameState(GameState.GARAGE) },
                    onClearHistory = { viewModel.clearRoomHistory() },
                    onResetProgress = { viewModel.resetUnlockedProgress() }
                )
            }
            GameState.LEVELS -> {
                LevelSelectionView(
                    unlockedId = unlockedLevelId,
                    starsEarned = starsEarned,
                    onBackClick = { viewModel.setGameState(GameState.MENU) },
                    onLevelSelect = { level -> viewModel.selectAndStartLevel(level) }
                )
            }
            GameState.GARAGE -> {
                GarageCustomizerView(
                    totalCoins = totalCoins,
                    currentModelIndex = currentModelIndex,
                    currentPaintColor = currentPaintColor,
                    currentStripeColor = currentStripeColor,
                    currentSpoilerIndex = currentSpoilerIndex,
                    currentBodyKitIndex = currentBodyKitIndex,
                    engineLevel = engineLevel,
                    tiresLevel = tiresLevel,
                    unlockedParts = unlockedParts,
                    viewModel = viewModel,
                    onBackClick = { viewModel.setGameState(GameState.MENU) }
                )
            }
            GameState.PLAYING -> {
                PlayingLotScreen(
                    selectedLevel = selectedLevel,
                    playerX = playerX,
                    playerY = playerY,
                    playerAngle = playerAngle,
                    playerSpeed = playerSpeed,
                    steerAngle = steerAngle,
                    currentGear = currentGear,
                    timeLeftSeconds = timeLeftSeconds,
                    collisionCount = collisionCount,
                    maxCollisionsAllowed = maxCollisionsAllowed,
                    successProgress = successProgress,
                    precisionPercentage = precisionPercentage,
                    isInParkingZone = isInParkingZone,
                    particles = particles,
                    modelIndex = currentModelIndex,
                    paintColor = currentPaintColor,
                    stripeColor = currentStripeColor,
                    spoilerIndex = currentSpoilerIndex,
                    bodyKitIndex = currentBodyKitIndex,
                    shakeDurationMs = shakeDurationMs,
                    viewModel = viewModel
                )
            }
            GameState.SUCCESS -> {
                LevelSuccessView(
                    selectedLevel = selectedLevel,
                    timeLeftSeconds = timeLeftSeconds,
                    collisionCount = collisionCount,
                    earnedCoins = earnedCoins,
                    precisionBonusCoins = precisionBonusCoins,
                    precisionRatingText = precisionRatingText,
                    gainedStars = gainedStars,
                    onLevelsMenuClick = { viewModel.setGameState(GameState.LEVELS) },
                    onNextLevelClick = {
                        val currentId = selectedLevel?.id ?: 1
                        val next = ParkingLevel.ALL_LEVELS.firstOrNull { it.id == currentId + 1 }
                        if (next != null) {
                            viewModel.selectAndStartLevel(next)
                        } else {
                            viewModel.setGameState(GameState.LEVELS)
                        }
                    }
                )
            }
            GameState.GAMEOVER -> {
                LevelGameOverView(
                    timeLeftSeconds = timeLeftSeconds,
                    selectedLevel = selectedLevel,
                    onTryAgain = { selectedLevel?.let { viewModel.selectAndStartLevel(it) } },
                    onMenuClick = { viewModel.setGameState(GameState.LEVELS) }
                )
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 1: MAIN MENU VIEW
// ----------------------------------------------------
@Composable
fun MainMenuView(
    totalCoins: Int,
    topScores: List<HighScore>,
    currentModelIndex: Int,
    paintColor: Long,
    stripeColor: Long,
    spoilerIndex: Int,
    bodyKitIndex: Int,
    onPlayClick: () -> Unit,
    onGarageClick: () -> Unit,
    onClearHistory: () -> Unit,
    onResetProgress: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedMenuBackground()

        // Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .navigationBarsPadding()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Upper Bar (Coins tracker + Clear Data option)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 15.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Reset Button
                IconButton(
                    onClick = onResetProgress,
                    modifier = Modifier.testTag("reset_progress_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset Progress",
                        tint = Color.LightGray
                    )
                }

                // Balance Tracker
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color(0xAA111A24), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFFFFD700).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Altın",
                        tint = Color(0xFFFFD700),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$totalCoins ALTIN",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            // Beautiful game logo title with spacing
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "VALE USTASI",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF00FFCC),
                    letterSpacing = 4.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "TOP-DOWN PARKING CHALLENGE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFFF9100),
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center
                )
            }

            // Live Customized Car preview floating in space
            Spacer(modifier = Modifier.weight(0.1f))
            LiveCarPreview(
                modelIndex = currentModelIndex,
                paintColor = paintColor,
                stripeColor = stripeColor,
                spoilerIndex = spoilerIndex,
                bodyKitIndex = bodyKitIndex
            )
            Spacer(modifier = Modifier.weight(0.1f))

            // Control Buttons
            Column(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .fillMaxWidth()
            ) {
                Button(
                    onClick = onPlayClick,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FFCC)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("menu_play_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color(0xFF0F141C))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "OYNA / PARK ET",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color(0xFF0F141C)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onGarageClick,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E2D3D)),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFF00FFCC).copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("menu_garage_button")
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, tint = Color(0xFF00FFCC))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "GARAGE / MODİFİYE",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(25.dp))

            // Score History list from Room db
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.7f),
                colors = CardDefaults.cardColors(containerColor = Color(0x73111C28)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFF384F66).copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GEÇMİŞ REKORLAR (ROOM)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF90A4AE)
                        )
                        if (topScores.isNotEmpty()) {
                            Text(
                                text = "TEMİZLE",
                                fontSize = 10.sp,
                                color = Color(0xFFFF4D4D),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable { onClearHistory() }
                                    .padding(vertical = 4.dp, horizontal = 8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (topScores.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Henüz tamamlanmış seviye kaydı bulunamadı.\nPark etmeye başla!",
                                textAlign = TextAlign.Center,
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(topScores.take(10)) { _, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0x33000000), RoundedCornerShape(8.dp))
                                        .padding(vertical = 6.dp, horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = item.playerName,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp
                                        )
                                        Text(
                                            text = "Renk: ${item.carColorName}",
                                            color = Color.Gray,
                                            fontSize = 9.sp
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            tint = Color(0xFFFFD700),
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Text(
                                            text = "${item.coins}a ",
                                            color = Color(0xFFFFD700),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        // Draw Stars counter
                                        Row {
                                            for (s in 1..item.score) {
                                                Icon(
                                                    imageVector = Icons.Default.Star,
                                                    contentDescription = null,
                                                    tint = Color(0xFFFFD700),
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 2: LEVEL SELECTION VIEW
// ----------------------------------------------------
@Composable
fun LevelSelectionView(
    unlockedId: Int,
    starsEarned: Map<Int, Int>,
    onBackClick: () -> Unit,
    onLevelSelect: (ParkingLevel) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F141C), Color(0xFF131B26))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        // Back Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .background(Color(0x33FFFFFF), CircleShape)
                    .size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Geri",
                    tint = Color.White
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = "SEVİYE SEÇİMİ",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 1.sp
            )
        }

        // List scroll of 6 beautiful customized levels
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            itemsIndexed(ParkingLevel.ALL_LEVELS) { _, level ->
                val isUnlocked = level.id <= unlockedId
                val earnedStars = starsEarned[level.id] ?: 0

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("level_card_${level.id}")
                        .clickable(enabled = isUnlocked) { onLevelSelect(level) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isUnlocked) Color(0xFF1E2A38) else Color(0xFF161C24).copy(alpha = 0.6f)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isUnlocked) Color(0xFF00FFCC).copy(alpha = 0.3f) else Color.White.copy(alpha = 0.05f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Level number circle indicator
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    if (isUnlocked) Color(0xFF00FFCC).copy(alpha = 0.2f) else Color(0x1AFFFFFF),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${level.id}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isUnlocked) Color(0xFF00FFCC) else Color.Gray
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = level.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUnlocked) Color.White else Color.Gray
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                // Draw stars rating if complete
                                if (isUnlocked && earnedStars > 0) {
                                    Row {
                                        for (j in 1..3) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = if (j <= earnedStars) Color(0xFFFFD700) else Color.Gray.copy(alpha = 0.3f),
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = if (isUnlocked) level.description else "Bu seviyeyi açmak için önceki seviyeleri geçmelisiniz.",
                                fontSize = 12.sp,
                                color = if (isUnlocked) Color.LightGray else Color.Gray,
                                lineHeight = 16.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        if (!isUnlocked) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Locked",
                                tint = Color.Gray,
                                modifier = Modifier.size(24.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Giriş",
                                tint = Color(0xFF00FFCC),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 3: GARAGE CUSTOMIZER SCREEN
// ----------------------------------------------------
@Composable
fun GarageCustomizerView(
    totalCoins: Int,
    currentModelIndex: Int,
    currentPaintColor: Long,
    currentStripeColor: Long,
    currentSpoilerIndex: Int,
    currentBodyKitIndex: Int,
    engineLevel: Int,
    tiresLevel: Int,
    unlockedParts: Set<String>,
    viewModel: GameViewModel,
    onBackClick: () -> Unit
) {
    var activeTab by remember { mutableStateOf(0) } // 0 = Model / Şasi, 1 = Boya, 2 = Mod / Parçalar, 3 = Motor & Yol Tutuş (Upgrades)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1218))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Upper back panel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .background(Color(0x33FFFFFF), CircleShape)
                        .size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Geri",
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "MODİFİYE ATÖLYESİ",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            // Coin counter
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(Color(0x1A00FFCC), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF00FFCC).copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = Color(0xFFFFD700),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "$totalCoins ALTIN",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }

        // Live customizable previews
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF161E27), Color(0xFF0E1218))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            LiveCarPreview(
                modelIndex = currentModelIndex,
                paintColor = currentPaintColor,
                stripeColor = currentStripeColor,
                spoilerIndex = currentSpoilerIndex,
                bodyKitIndex = currentBodyKitIndex
            )

            Text(
                text = "ÖNİZLEME",
                color = Color.Gray,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
                letterSpacing = 1.sp
            )
        }

        // Tabs panel selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tabs = listOf("ŞASİ", "BOYA", "MODİFİYE", "PERFORMANS")
            tabs.forEachIndexed { idx, tab ->
                val selected = activeTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) Color(0xFF00FFCC) else Color(0xFF1D242E))
                        .clickable { activeTab = idx }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color(0xFF0E1218) else Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tab Content Pane
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp)
        ) {
            when (activeTab) {
                0 -> {
                    // TAB 0: Cars Models Selection
                    Column {
                        Text(
                            text = "HAYALİNDEKİ SÜRÜŞ SİSTEMİNİ SEÇ",
                            color = Color(0xFFFF9100),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            itemsIndexed(CarModel.ALL_MODELS) { idx, model ->
                                val isEquipped = currentModelIndex == idx
                                val isUnlocked = model.idString in unlockedParts

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.buyAndEquipModel(idx) },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isEquipped) Color(0x3300FFCC) else Color(0xFF1C222C)
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isEquipped) Color(0xFF00FFCC) else Color.Transparent
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = model.name,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "Hız Çarpanı: x${model.speedBonus}",
                                                fontSize = 11.sp,
                                                color = Color(0xFF00FFCC)
                                            )
                                            Text(
                                                text = model.description,
                                                fontSize = 11.sp,
                                                color = Color.Gray
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        // Status
                                        when {
                                            isEquipped -> {
                                                Text(
                                                    text = "DONATILDI",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = Color(0xFF00FFCC)
                                                )
                                            }
                                            isUnlocked -> {
                                                Text(
                                                    text = "KULLAN",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = Color.White
                                                )
                                            }
                                            else -> {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .background(Color(0xFFE65100), RoundedCornerShape(8.dp))
                                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Star,
                                                        contentDescription = null,
                                                        tint = Color(0xFFFFD700),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "${model.cost}",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // TAB 1: Customize Paints colors
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text(
                            text = "BİRİNCİL GÖVDE BOYASI",
                            color = Color.Gray,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(bottom = 16.dp)
                        ) {
                            itemsIndexed(PaintColor.PRIMARY_PAINTS) { _, p ->
                                val selected = currentPaintColor == p.colorHex
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clickable { viewModel.setPaintColors(p.colorHex, currentStripeColor) }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(Color(p.colorHex))
                                            .border(
                                                2.dp,
                                                if (selected) Color.White else Color.Transparent,
                                                CircleShape
                                            )
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(p.name, fontSize = 9.sp, color = Color.White)
                                }
                            }
                        }

                        Text(
                            text = "YARIŞ ÇİZGİSİ KAPLAMASI",
                            color = Color.Gray,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            itemsIndexed(PaintColor.STRIPE_PAINTS) { _, s ->
                                val selected = currentStripeColor == s.colorHex
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clickable { viewModel.setPaintColors(currentPaintColor, s.colorHex) }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(if (s.colorHex == 0L) Color.Transparent else Color(s.colorHex))
                                            .border(
                                                2.dp,
                                                if (selected) Color(0xFF00FFCC) else Color.Gray.copy(alpha = 0.5f),
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (s.colorHex == 0L) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Yok",
                                                tint = Color.Gray,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(s.name, fontSize = 9.sp, color = Color.White)
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // TAB 2: Spoilers Wings & Widebody Kits
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text(
                            text = "RÜZGÂRLIK (SPOILER) KANADI SEÇİMİ",
                            color = Color(0xFF00FFCC),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        SpoilerOption.OPTIONS.forEachIndexed { idx, s ->
                            val isEquipped = currentSpoilerIndex == idx
                            val isUnlocked = s.idString in unlockedParts

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .clickable { viewModel.buyAndEquipSpoiler(idx) },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isEquipped) Color(0x22FFD700) else Color(0xFF1E242C)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(s.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(s.description, color = Color.Gray, fontSize = 10.sp)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    when {
                                        isEquipped -> Text("TAKILI", color = Color(0xFFFFD700), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        isUnlocked -> Text("TAK", color = Color.LightGray, fontSize = 11.sp)
                                        else -> {
                                            Row(
                                                modifier = Modifier
                                                    .background(Color(0xFFE53935), RoundedCornerShape(6.dp))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Star, null, tint = Color(0xFFFFD700), modifier = Modifier.size(10.dp))
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text("${s.cost}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "YAN ARMA PANELLELERİ VE GÖVDE KİTLERİ",
                            color = Color(0xFF00FFCC),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        BodyKitOption.OPTIONS.forEachIndexed { idx, k ->
                            val isEquipped = currentBodyKitIndex == idx
                            val isUnlocked = k.idString in unlockedParts

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .clickable { viewModel.buyAndEquipBodyKit(idx) },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isEquipped) Color(0x2200FFCC) else Color(0xFF1E242C)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(k.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(k.description, color = Color.Gray, fontSize = 10.sp)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    when {
                                        isEquipped -> Text("TAKILI", color = Color(0xFF00FFCC), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        isUnlocked -> Text("TAK", color = Color.LightGray, fontSize = 11.sp)
                                        else -> {
                                            Row(
                                                modifier = Modifier
                                                    .background(Color(0xFFE53935), RoundedCornerShape(6.dp))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Star, null, tint = Color(0xFFFFD700), modifier = Modifier.size(10.dp))
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text("${k.cost}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // TAB 3: Upgrades Center (Engine, Tires)
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            text = "PERFORMANS PARÇALARINI YÜKSELT",
                            color = Color(0xFFFF9100),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )

                        // Upgrade card 1: Engine Motor
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E252F))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Süper Motor Gücü", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                                    Text("Seviye $engineLevel / 5", color = Color(0xFF00FFCC), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                                Text("Maksimum hız ve tork gaz ivmesini artırır (+15% katlanır).", color = Color.Gray, fontSize = 11.sp)
                                
                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    // Levels indicators dots
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        for (lvl in 1..5) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp, 8.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(if (lvl <= engineLevel) Color(0xFF00FFCC) else Color.Gray.copy(alpha = 0.3f))
                                            )
                                        }
                                    }

                                    if (engineLevel < 5) {
                                        val cost = viewModel.getUpgradeCost(engineLevel + 1)
                                        Button(
                                            onClick = { viewModel.upgradeEngine() },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9100)),
                                            shape = RoundedCornerShape(8.dp),
                                            enabled = totalCoins >= cost,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier.sizeIn(minHeight = 32.dp)
                                        ) {
                                            Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("$cost Altın", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        Text("MAKSİMUM", color = Color.Gray, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        // Upgrade card 2: Tires traction
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E252F))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Teker Tutuşu & Direksiyon", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                                    Text("Seviye $tiresLevel / 5", color = Color(0xFF00FFCC), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                                Text("Duruş fren mesafesini kısaltır, tekerlek açı tepkisini artırır.", color = Color.Gray, fontSize = 11.sp)
                                
                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        for (lvl in 1..5) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp, 8.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(if (lvl <= tiresLevel) Color(0xFF00FFCC) else Color.Gray.copy(alpha = 0.3f))
                                            )
                                        }
                                    }

                                    if (tiresLevel < 5) {
                                        val cost = viewModel.getUpgradeCost(tiresLevel + 1)
                                        Button(
                                            onClick = { viewModel.upgradeTires() },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9100)),
                                            shape = RoundedCornerShape(8.dp),
                                            enabled = totalCoins >= cost,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier.sizeIn(minHeight = 32.dp)
                                        ) {
                                            Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("$cost Altın", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        Text("MAKSİMUM", color = Color.Gray, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 4: LOT ARENA GAMEPLAY VIEW & CONTROLS HUD
// ----------------------------------------------------
@Composable
fun PlayingLotScreen(
    selectedLevel: ParkingLevel?,
    playerX: Float,
    playerY: Float,
    playerAngle: Float,
    playerSpeed: Float,
    steerAngle: Float,
    currentGear: String,
    timeLeftSeconds: Float,
    collisionCount: Int,
    maxCollisionsAllowed: Int,
    successProgress: Float,
    precisionPercentage: Float,
    isInParkingZone: Boolean,
    particles: List<Particle>,
    modelIndex: Int,
    paintColor: Long,
    stripeColor: Long,
    spoilerIndex: Int,
    bodyKitIndex: Int,
    shakeDurationMs: Long,
    viewModel: GameViewModel
) {
    if (selectedLevel == null) return

    val shakeX = if (shakeDurationMs > 0L) (Random.nextFloat() - 0.5f) * 12f else 0f
    val shakeY = if (shakeDurationMs > 0L) (Random.nextFloat() - 0.5f) * 12f else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .offset(x = shakeX.dp, y = shakeY.dp)
    ) {
        // Upper HUD Overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xE60C111A))
                .border(1.dp, Color(0xFF263238))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Level ID / Back Option
            IconButton(
                onClick = { viewModel.setGameState(GameState.LEVELS) },
                modifier = Modifier
                    .background(Color(0xFF1B2A3A), RoundedCornerShape(8.dp))
                    .size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Damage health bars indicator
            val livesLeft = (maxCollisionsAllowed - collisionCount).coerceAtLeast(0)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "HASAR SINIRI",
                    fontSize = 9.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (h in 1..maxCollisionsAllowed) {
                        val active = h <= livesLeft
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = if (active) Color(0xFFFF2A2A) else Color(0x33FFFFFF),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Speed KM/H
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "HIZ (VIRTUAL)",
                    fontSize = 9.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold
                )
                val roundedKmH = abs((playerSpeed / 1.5f).toInt())
                Text(
                    text = "$roundedKmH KM/S",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF00FFCC)
                )
            }

            // Countdown Chronometer
            val lowTimeAlert = timeLeftSeconds < 10f
            val timerColor = if (lowTimeAlert) Color(0xFFFF1744) else Color.White
            val timerScale = if (lowTimeAlert) 1.2f else 1.0f

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.scale(timerScale)
            ) {
                Text(
                    text = "ZAMAN",
                    fontSize = 9.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = String.format(Locale.US, "%.1fs", timeLeftSeconds),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = timerColor
                )
            }
        }

        // Active Status instruction message block
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF131A24))
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            val instruction = when {
                successProgress > 0f -> "HARİKA! BÖYLE KALIN (SARIDA BEKLEYİN!) ${((1.0f - successProgress) * 1.5f).let { String.format(Locale.US, "%.1fs", it) }}"
                currentGear == "P" -> "VİTES PARK KOŞULUNDA; DİREKSİYON KİLİTLİDİR"
                else -> "ARACI YEŞİL YÖNDEKİ SARI PARK ALANINA YANAŞTIRIN VE 'P' KONUMUNA ALIN!"
            }
            Text(
                text = instruction,
                color = if (successProgress > 0f) Color(0xFFFFEA00) else Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }

        // Real-time Precision Parking Gauge Banner
        AnimatedVisibility(
            visible = isInParkingZone,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut() + slideOutVertically()
        ) {
            val (bannerBg, textCol, badgeText) = when {
                precisionPercentage >= 85f -> Triple(
                    Color(0xFF1B382B),
                    Color(0xFFFFD700),
                    "🎯 MÜKEMMEL PARK HİZALAMASI (%${precisionPercentage.toInt()}) +25 BONUS COIN!"
                )
                precisionPercentage >= 65f -> Triple(
                    Color(0xFF122C3A),
                    Color(0xFF00FFCC),
                    "✨ HARİKA PARK HİZALAMASI (%${precisionPercentage.toInt()}) +15 BONUS COIN!"
                )
                else -> Triple(
                    Color(0xFF332512),
                    Color(0xFFFF9100),
                    "📐 DÜZGÜN HİZALAMA (%${precisionPercentage.toInt()}) +8 BONUS COIN"
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bannerBg)
                    .border(1.dp, textCol.copy(alpha = 0.6f))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = textCol, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = badgeText, color = textCol, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { (precisionPercentage / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = textCol,
                    trackColor = Color.DarkGray.copy(alpha = 0.5f)
                )
            }
        }

        // Parking Lot Top Down Vector Arena Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color(0xFF263238))
        ) {
            val virtualWidth = 1000f
            val virtualHeight = 1000f

            // Scale factor calculations
            val scaleX = size.width / virtualWidth
            val scaleY = size.height / virtualHeight
            val uniformScale = minOf(scaleX, scaleY)

            val offsetX = (size.width - virtualWidth * uniformScale) / 2f
            val offsetY = (size.height - virtualHeight * uniformScale) / 2f

            withTransform({
                translate(offsetX, offsetY)
                scale(uniformScale, uniformScale, Offset(0f, 0f))
            }) {
                // A. Draw Grid lines
                for (i in 1..9) {
                    val gridC = i * 100f
                    drawLine(Color(0xFF37474F), Offset(gridC, 0f), Offset(gridC, 1000f), strokeWidth = 1f)
                    drawLine(Color(0xFF37474F), Offset(0f, gridC), Offset(1000f, gridC), strokeWidth = 1f)
                }

                // B. Draw Yellow glowing Target Park Slot Zone
                withTransform({
                    translate(selectedLevel.targetX, selectedLevel.targetY)
                    rotate(selectedLevel.targetAngleDegrees, Offset(0f, 0f))
                }) {
                    val wSlot = selectedLevel.targetWidth
                    val hSlot = selectedLevel.targetHeight
                    val lSlot = -wSlot / 2f
                    val rSlot = -hSlot / 2f

                    // Color based on precision state
                    val targetColor = when {
                        isInParkingZone && precisionPercentage >= 85f -> Color(0xFFFFD700) // Gold
                        isInParkingZone && precisionPercentage >= 65f -> Color(0xFF00FFCC) // Neon Cyan
                        isInParkingZone -> Color(0xFFFF9100) // Orange
                        else -> Color(0xFFFFEB3B) // Yellow
                    }

                    val glowAlpha = if (isInParkingZone) {
                        0.30f + 0.15f * sin(System.currentTimeMillis() / 150f).toFloat()
                    } else {
                        0.15f + 0.07f * sin(System.currentTimeMillis() / 200f).toFloat()
                    }

                    // Neon radial background glow
                    drawRoundRect(
                        color = targetColor.copy(alpha = glowAlpha),
                        topLeft = Offset(lSlot, rSlot),
                        size = Size(wSlot, hSlot),
                        cornerRadius = CornerRadius(10f)
                    )

                    // Dashed outer lane borders
                    drawRoundRect(
                        color = targetColor,
                        topLeft = Offset(lSlot, rSlot),
                        size = Size(wSlot, hSlot),
                        cornerRadius = CornerRadius(10f),
                        style = Stroke(
                            width = if (isInParkingZone) 6f else 4f,
                            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                                floatArrayOf(if (isInParkingZone) 20f else 15f, 15f), 0f
                            )
                        )
                    )

                    // Precision Target Crosshair
                    val crosshairCol = targetColor.copy(alpha = 0.85f)
                    drawLine(crosshairCol, Offset(-20f, 0f), Offset(20f, 0f), strokeWidth = 3f)
                    drawLine(crosshairCol, Offset(0f, -20f), Offset(0f, 20f), strokeWidth = 3f)
                    drawCircle(crosshairCol, radius = 8f, center = Offset(0f, 0f), style = Stroke(2f))

                    // Target 'P' indicator
                    val textPaint = Paint().apply {
                        color = when {
                            isInParkingZone && precisionPercentage >= 85f -> android.graphics.Color.YELLOW
                            isInParkingZone && precisionPercentage >= 65f -> android.graphics.Color.GREEN
                            isInParkingZone -> android.graphics.Color.rgb(255, 145, 0)
                            else -> android.graphics.Color.YELLOW
                        }
                        textSize = 52f
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    }
                    drawContext.canvas.nativeCanvas.drawText("P", 0f, 20f, textPaint)
                }

                // C. Draw Level Obstacles (Walls, Columns, Cones, Parked cars)
                for (obs in selectedLevel.obstacles) {
                    withTransform({
                        translate(obs.x, obs.y)
                        rotate(obs.angleDegrees, Offset(0f, 0f))
                    }) {
                        val obL = -obs.width / 2f
                        val obT = -obs.height / 2f

                        when (obs.type) {
                            ObstacleType.WALL -> {
                                drawRect(color = Color(0xFF37474F), topLeft = Offset(obL, obT), size = Size(obs.width, obs.height))
                                
                                // diagonal cautionary hazard lines
                                val lines = (obs.width / 20f).toInt().coerceAtLeast(1)
                                for (lIdx in 0..lines) {
                                    drawLine(
                                        color = Color(0xFFFFC107),
                                        start = Offset(obL + lIdx * 20f, obT),
                                        end = Offset(obL + lIdx * 20f - 12f, obT + obs.height),
                                        strokeWidth = 4f
                                    )
                                }
                                drawRect(color = Color(0xFF10171A), topLeft = Offset(obL, obT), size = Size(obs.width, obs.height), style = Stroke(3f))
                            }
                            ObstacleType.COLUMN -> {
                                drawCircle(Color(0xFF607D8B), radius = obs.width / 2f, center = Offset(0f, 0f))
                                drawCircle(Color(0xFFCFD8DC), radius = obs.width * 0.35f, center = Offset(0f, 0f))
                                drawCircle(Color(0xFF37474F), radius = obs.width / 2f, center = Offset(0f, 0f), style = Stroke(4f))
                            }
                            ObstacleType.CONE -> {
                                // Shadow base
                                drawCircle(Color(0x7F10171A), radius = obs.width * 0.65f, center = Offset(3f, 3f))
                                // Orange base
                                drawRoundRect(
                                    color = Color(0xFFFF5722),
                                    topLeft = Offset(obL, obT),
                                    size = Size(obs.width, obs.height),
                                    cornerRadius = CornerRadius(3f)
                                )
                                // White reflective strip
                                drawCircle(Color.White, radius = obs.width * 0.36f, center = Offset(0f, 0f))
                                drawCircle(Color(0xFFFF5722), radius = obs.width * 0.2f, center = Offset(0f, 0f))
                            }
                            ObstacleType.BARRIER -> {
                                drawRect(color = Color(0xFF78909C), topLeft = Offset(obL, obT), size = Size(obs.width, obs.height))
                                // Red/White stripes
                                val secW = obs.width / 6f
                                for (step in 0..5) {
                                    val col = if (step % 2 == 0) Color(0xFFD32F2F) else Color.White
                                    drawRect(color = col, topLeft = Offset(obL + step * secW, obT + 3f), size = Size(secW, obs.height - 6f))
                                }
                                drawRect(color = Color(0xFF1A232F), topLeft = Offset(obL, obT), size = Size(obs.width, obs.height), style = Stroke(3f))
                            }
                            ObstacleType.PARKED_CAR -> {
                                drawOpponentParkedCar(0f, 0f, obs.width, obs.height, obs.colorHex)
                            }
                            ObstacleType.CARGO -> {
                                drawRect(color = Color(obs.colorHex), topLeft = Offset(obL, obT), size = Size(obs.width, obs.height))
                                drawLine(Color(0xFF1B0F0B).copy(alpha = 0.5f), Offset(obL, obT), Offset(obL + obs.width, obT + obs.height), strokeWidth = 5f)
                                drawLine(Color(0xFF1B0F0B).copy(alpha = 0.5f), Offset(obL + obs.width, obT), Offset(obL, obT + obs.height), strokeWidth = 5f)
                                drawRect(color = Color(0xFF1B0F0B).copy(alpha = 0.7f), topLeft = Offset(obL, obT), size = Size(obs.width, obs.height), style = Stroke(4f))
                            }
                            else -> {
                                drawRect(color = Color(0xFF90A4AE), topLeft = Offset(obL, obT), size = Size(obs.width, obs.height))
                            }
                        }
                    }
                }

                // D. Spawn Particles (Sparks & Smoke trail bursts)
                particles.forEach { p ->
                    val color = Color(p.colorHex).copy(alpha = (1f - (p.ageMs / p.maxLifetimeMs)).coerceIn(0f, 1f) * p.alpha)
                    drawCircle(color, radius = p.size, center = Offset(p.x, p.y))
                }

                // E. Navigation helper green floating arrow pointing directions
                val dxZone = selectedLevel.targetX - playerX
                val dyZone = selectedLevel.targetY - playerY
                val distZone = kotlin.math.sqrt(dxZone * dxZone + dyZone * dyZone)
                
                if (distZone > 110f) {
                    val angleRadFloat = kotlin.math.atan2(dyZone, dxZone)
                    val arrowRadOffset = 72f
                    val arrowX = playerX + cos(angleRadFloat) * arrowRadOffset
                    val arrowY = playerY + sin(angleRadFloat) * arrowRadOffset

                    withTransform({
                        translate(arrowX, arrowY)
                        rotate(Math.toDegrees(angleRadFloat.toDouble()).toFloat() + 90f, Offset(0f, 0f))
                    }) {
                        val path = Path().apply {
                            moveTo(0f, -12f)
                            lineTo(-9f, 4f)
                            lineTo(-3.5f, 4f)
                            lineTo(-3.5f, 14f)
                            lineTo(3.5f, 14f)
                            lineTo(3.5f, 4f)
                            lineTo(9f, 4f)
                            close()
                        }
                        drawPath(path, color = Color(0xFF00FFCC).copy(alpha = 0.7f + 0.3f * sin(System.currentTimeMillis() / 150f).toFloat()))
                    }
                }

                // F. Draw Player Car coordinate transformations
                val nextRad = Math.toRadians(playerAngle.toDouble()).toFloat()
                val playerCarWidth = 46f
                val playerCarHeight = 85f

                withTransform({
                    translate(playerX, playerY)
                    rotate(playerAngle, Offset(0f, 0f))
                }) {
                    drawPlayerCustomCar(
                        cX = 0f,
                        cY = 0f,
                        width = playerCarWidth,
                        height = playerCarHeight,
                        modelIndex = modelIndex,
                        paintColorLong = paintColor,
                        stripeColorLong = stripeColor,
                        spoilerIdx = spoilerIndex,
                        bodyKitIdx = bodyKitIndex
                    )

                    // Draw aligning front tire rotations lines
                    val tireW = playerCarWidth * 0.16f
                    val tireH = playerCarHeight * 0.22f

                    // Left Front Wheel
                    withTransform({
                        translate(-playerCarWidth / 2f + tireW * 0.2f, -playerCarHeight / 2f + tireH * 1.05f)
                        rotate(steerAngle, Offset(0f, 0f))
                    }) {
                        drawRoundRect(Color(0xFF131118), Offset(-tireW / 2f, -tireH / 2f), Size(tireW, tireH), CornerRadius(2f))
                    }

                    // Right Front Wheel
                    withTransform({
                        translate(playerCarWidth / 2f - tireW * 0.7f, -playerCarHeight / 2f + tireH * 1.05f)
                        rotate(steerAngle, Offset(0f, 0f))
                    }) {
                        drawRoundRect(Color(0xFF131118), Offset(-tireW / 2f, -tireH / 2f), Size(tireW, tireH), CornerRadius(2f))
                    }
                }
            }
        }

        // Holding park space success progress bar slider
        if (successProgress > 0f) {
            LinearProgressIndicator(
                progress = { successProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = Color(0xFF00FFCC),
                trackColor = Color(0x33FFFFFF)
            )
        }

        // Lower Touch controls Overlay panel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF141924))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // LEFT SIDE: Steering circle keys block (Touch target 48dp+)
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Steer Left Button
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF223042))
                        .border(1.dp, Color(0xFF00FFCC).copy(alpha = 0.3f), CircleShape)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    viewModel.steerLeftActive = true
                                    tryAwaitRelease()
                                    viewModel.steerLeftActive = false
                                }
                            )
                        }
                        .testTag("steer_left_press"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Left",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Steer Right Button
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF223042))
                        .border(1.dp, Color(0xFF00FFCC).copy(alpha = 0.3f), CircleShape)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    viewModel.steerRightActive = true
                                    tryAwaitRelease()
                                    viewModel.steerRightActive = false
                                }
                            )
                        }
                        .testTag("steer_right_press"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow, // Facing right direction
                        contentDescription = "Right",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // MIDDLE SIDE: Vertical Gear level Shift column (P - R - D)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .background(Color(0xFF1A1F2B), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                listOf("P", "R", "D").forEach { gear ->
                    val isCurrent = currentGear == gear
                    val activeColor = when (gear) {
                        "P" -> Color(0xFFFF2A2A)
                        "R" -> Color(0xFFFF9100)
                        else -> Color(0xFF00FFCC)
                    }

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isCurrent) activeColor else Color.Transparent)
                            .clickable { viewModel.setGear(gear) }
                            .testTag("gear_selector_$gear"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = gear,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = if (isCurrent) Color(0xFF131A24) else Color.LightGray
                        )
                    }
                }
            }

            // RIGHT SIDE: Gas Pedal and Brake Pad
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Brake pedal (Large, thick grey pad)
                Box(
                    modifier = Modifier
                        .size(54.dp, 72.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF42222B))
                        .border(1.dp, Color(0xFFFF2D55).copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    viewModel.brakePedalActive = true
                                    tryAwaitRelease()
                                    viewModel.brakePedalActive = false
                                }
                            )
                        }
                        .testTag("brake_pedal_press"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Clear, contentDescription = null, tint = Color(0xFFFF2D55), modifier = Modifier.size(20.dp))
                        Text("FREN", color = Color(0xFFFF2D55), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Gas pedal (Tall physical accelerator strip styling)
                Box(
                    modifier = Modifier
                        .size(54.dp, 82.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1C3D32))
                        .border(1.dp, Color(0xFF00FFCC).copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    viewModel.gasPedalActive = true
                                    tryAwaitRelease()
                                    viewModel.gasPedalActive = false
                                }
                            )
                        }
                        .testTag("gas_pedal_press"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, tint = Color(0xFF00FFCC), modifier = Modifier.size(24.dp))
                        Text("GAZ", color = Color(0xFF00FFCC), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 5: LEVEL SUCCESS COMPLETED PANEL VIEW
// ----------------------------------------------------
@Composable
fun LevelSuccessView(
    selectedLevel: ParkingLevel?,
    timeLeftSeconds: Float,
    collisionCount: Int,
    earnedCoins: Int,
    precisionBonusCoins: Int,
    precisionRatingText: String,
    gainedStars: Int,
    onLevelsMenuClick: () -> Unit,
    onNextLevelClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD90C121D)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 330.dp)
                .fillMaxWidth()
                .padding(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2836)),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color(0xFF00FFCC).copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Trophy icon Glow
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .background(Color(0x3300FFCC), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color(0xFF00FFCC),
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "PARK BAŞARILI!",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Text(
                    text = "ARACI HATASIZ YERLEŞTİRDİNİZ",
                    fontSize = 11.sp,
                    color = Color.LightGray,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Stars Display Glow
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 10.dp)
                ) {
                    for (i in 1..3) {
                        val active = i <= gainedStars
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = if (active) Color(0xFFFFD700) else Color.Gray.copy(alpha = 0.3f),
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Statistics rows
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF121B27), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Kalan Zaman:", fontSize = 11.sp, color = Color.Gray)
                        Text(String.format(Locale.US, "%.1fs", timeLeftSeconds), fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Yapılan Çarpma:", fontSize = 11.sp, color = Color.Gray)
                        Text("$collisionCount Kazalar", fontSize = 11.sp, color = if (collisionCount == 0) Color(0xFF00FFCC) else Color.White, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Hassas Park Derecesi:", fontSize = 11.sp, color = Color.Gray)
                        Text(
                            text = precisionRatingText.ifEmpty { "STANDART PARK" },
                            fontSize = 11.sp,
                            color = Color(0xFFFFD700),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Rewards Coins addition glow
                Row(
                    modifier = Modifier
                        .background(Color(0x1BFFD700), RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFFFFD700).copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Add, null, tint = Color(0xFFFFD700), modifier = Modifier.size(14.dp))
                    Text(
                        text = "$earnedCoins COIN KAZANILDI" + if (precisionBonusCoins > 0) " (+$precisionBonusCoins HASSASİYET BONUSU)" else "",
                        color = Color(0xFFFFD700),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Actions buttons
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val nextAvailable = selectedLevel != null && selectedLevel.id < ParkingLevel.ALL_LEVELS.size
                    if (nextAvailable) {
                        Button(
                            onClick = onNextLevelClick,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FFCC)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("next_level_button")
                        ) {
                            Text("SONRAKİ SEVİYE", color = Color(0xFF1E2836), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    Button(
                        onClick = onLevelsMenuClick,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF283646)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("BÖLÜM SEÇİMİNE DÖN", color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 6: LEVEL FAIL OVERLAY VIEW
// ----------------------------------------------------
@Composable
fun LevelGameOverView(
    timeLeftSeconds: Float,
    selectedLevel: ParkingLevel?,
    onTryAgain: () -> Unit,
    onMenuClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEA160A0D)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 330.dp)
                .fillMaxWidth()
                .padding(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF2A1519)),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color(0xFFFF2A2A).copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Warning hazard bar
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .background(Color(0x26FF2A2A), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Failed",
                        tint = Color(0xFFFF2A2A),
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                val reasonText = if (timeLeftSeconds <= 0f) {
                    "ZAMAN SÜRESİ BİTTİ!"
                } else {
                    "ARAÇ PERT DURUMUNA GELDİ!"
                }

                Text(
                    text = "SEVİYE BAŞARISIZ",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Text(
                    text = reasonText,
                    fontSize = 11.sp,
                    color = Color(0xFFFF2A2A),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Engellere sürtmeden ve süre bitmeden aracı park alanına getirip vitesi P'ye almalısın.",
                    fontSize = 11.sp,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Actions Button
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onTryAgain,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF2147)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("retry_level_button")
                    ) {
                        Text("TEKRAR DENE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    Button(
                        onClick = onMenuClick,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF381B1E)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("SEVİYELERE GERİ DÖN", color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
