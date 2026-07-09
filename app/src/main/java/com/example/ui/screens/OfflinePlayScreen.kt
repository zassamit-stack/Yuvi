package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameState
import com.example.model.PlayerColor
import com.example.ui.components.*
import com.example.viewmodel.LudoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflinePlayScreen(
    gameState: GameState,
    validTokenIds: List<Int>,
    onRollDice: () -> Unit,
    onTokenSelected: (Int) -> Unit,
    onBackToDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePlayer = gameState.activePlayer
    val logsListState = rememberLazyListState()

    // Automatically scroll to the end of game logs when a new one is added
    LaunchedEffect(gameState.gameLogs.size) {
        if (gameState.gameLogs.isNotEmpty()) {
            logsListState.animateScrollToItem(gameState.gameLogs.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Local Ludo Match", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground) },
                navigationIcon = {
                    IconButton(onClick = onBackToDashboard) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // --- TOP PANEL: Player Turn Indicators ---
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(20.dp))
                    .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    gameState.players.forEach { p ->
                        val pColor = when (p.color) {
                            PlayerColor.RED -> LudoRed
                            PlayerColor.GREEN -> LudoGreen
                            PlayerColor.YELLOW -> LudoSafeGold
                            PlayerColor.BLUE -> LudoBlue
                        }

                        val isActive = activePlayer?.color == p.color

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isActive) pColor.copy(alpha = 0.15f) else Color.Transparent
                                )
                                .padding(8.dp)
                        ) {
                            // Mini Token circle
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(pColor, CircleShape)
                                    .border(
                                        width = if (isActive) 2.5.dp else 1.dp,
                                        color = if (isActive) Color.Black else Color.White,
                                        shape = CircleShape
                                    )
                            )
                            Text(
                                p.name,
                                fontSize = 11.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                color = if (isActive) Color.Black else Color.Gray,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // --- LUDO BOARD COMPONENT ---
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                LudoBoard(
                    gameState = gameState,
                    validTokenIds = validTokenIds,
                    onTokenSelected = onTokenSelected,
                    modifier = Modifier.fillMaxHeight(0.95f)
                )
            }

            // --- LOWER PANEL: Action Controllers & Logs ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Actions Area (Roll Dice Button)
                Card(
                    modifier = Modifier
                        .weight(1.2f)
                        .fillMaxHeight()
                        .shadow(4.dp, RoundedCornerShape(20.dp))
                        .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (gameState.isGameOver) {
                            Text(
                                "Game Over!",
                                fontWeight = FontWeight.Bold,
                                color = LudoRed,
                                fontSize = 14.sp
                            )
                            Text(
                                "Winner: ${gameState.winningPlayers.firstOrNull()?.name ?: "Unknown"}",
                                fontSize = 11.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            val themeColor = when (activePlayer?.color) {
                                PlayerColor.RED -> LudoRed
                                PlayerColor.GREEN -> LudoGreen
                                PlayerColor.YELLOW -> LudoSafeGold
                                PlayerColor.BLUE -> LudoBlue
                                else -> MaterialTheme.colorScheme.primary
                            }

                            Text(
                                "${activePlayer?.name ?: "Player"}'s Turn",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.DarkGray,
                                maxLines = 1,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Custom Die Roll render
                                DiceFace(
                                    value = gameState.diceValue,
                                    color = themeColor,
                                    hasRolled = gameState.hasRolled,
                                    onClick = {
                                        if (!gameState.hasRolled && activePlayer?.isAi == false) {
                                            onRollDice()
                                        }
                                    }
                                )

                                // Instructions Tip
                                if (gameState.hasRolled) {
                                    Text(
                                        text = if (validTokenIds.isNotEmpty()) "Select a token to move!" else "No valid moves!",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (validTokenIds.isNotEmpty()) Color.Black else Color.Red,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Button(
                                        onClick = onRollDice,
                                        enabled = activePlayer?.isAi == false,
                                        colors = ButtonDefaults.buttonColors(containerColor = themeColor),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("roll_dice_button")
                                    ) {
                                        Text("ROLL", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Logs Area
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .shadow(4.dp, RoundedCornerShape(20.dp))
                        .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            "Game Log",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color.Gray,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )

                        LazyColumn(
                            state = logsListState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(gameState.gameLogs) { log ->
                                Text(
                                    text = "• $log",
                                    fontSize = 10.sp,
                                    color = Color.DarkGray,
                                    lineHeight = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DiceFace(
    value: Int,
    color: Color,
    hasRolled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Dynamic rotation animation when rolled
    val rotationAngle = remember { Animatable(0f) }
    
    LaunchedEffect(value) {
        if (!hasRolled && value > 0) {
            rotationAngle.animateTo(
                targetValue = 360f,
                animationSpec = tween(400, easing = FastOutLinearInEasing)
            )
            rotationAngle.snapTo(0f)
        }
    }

    Box(
        modifier = modifier
            .size(54.dp)
            .shadow(3.dp, RoundedCornerShape(10.dp))
            .rotate(rotationAngle.value)
            .background(Color.White, RoundedCornerShape(10.dp))
            .border(2.dp, color, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .testTag("dice_component"),
        contentAlignment = Alignment.Center
    ) {
        if (value == 0) {
            Icon(
                imageVector = Icons.Filled.Casino,
                contentDescription = "Roll Dice",
                tint = color.copy(alpha = 0.8f),
                modifier = Modifier.size(32.dp)
            )
        } else {
            // Draw beautiful classic dice dots!
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            ) {
                // Layout locations of the dots
                val gridRows = 3
                val gridCols = 3
                
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    for (r in 0 until gridRows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            for (c in 0 until gridCols) {
                                val isDotVisible = isDotPresentForFace(value, r, c)
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(
                                            if (isDotVisible) color else Color.Transparent,
                                            CircleShape
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Map Ludo/Die dots
fun isDotPresentForFace(faceValue: Int, row: Int, col: Int): Boolean {
    return when (faceValue) {
        1 -> row == 1 && col == 1
        2 -> (row == 0 && col == 0) || (row == 2 && col == 2)
        3 -> (row == 0 && col == 0) || (row == 1 && col == 1) || (row == 2 && col == 2)
        4 -> (row == 0 && col == 0) || (row == 0 && col == 2) || (row == 2 && col == 0) || (row == 2 && col == 2)
        5 -> (row == 0 && col == 0) || (row == 0 && col == 2) || (row == 1 && col == 1) || (row == 2 && col == 0) || (row == 2 && col == 2)
        6 -> (row == 0 && col == 0) || (row == 0 && col == 2) || (row == 1 && col == 0) || (row == 1 && col == 2) || (row == 2 && col == 0) || (row == 2 && col == 2)
        else -> false
    }
}
