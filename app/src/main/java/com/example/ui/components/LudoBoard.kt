package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Coordinate
import com.example.model.GameState
import com.example.model.LudoBoardLayout
import com.example.model.PlayerColor

// Classic, vibrant traditional Ludo color definitions
val LudoRed = Color(0xFFD32F2F)
val LudoRedDark = Color(0xFFB71C1C)
val LudoGreen = Color(0xFF388E3C)
val LudoGreenDark = Color(0xFF1B5E20)
val LudoYellow = Color(0xFFFBC02D)
val LudoYellowDark = Color(0xFFF57F17)
val LudoBlue = Color(0xFF1976D2)
val LudoBlueDark = Color(0xFF0D47A1)
val LudoSafeGold = Color(0xFFFFA000)

@Composable
fun LudoBoard(
    gameState: GameState,
    validTokenIds: List<Int>,
    onTokenSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .shadow(8.dp, RoundedCornerShape(4.dp))
            .background(Color.White)
            .border(4.dp, Color(0xFF333333), RoundedCornerShape(4.dp))
    ) {
        val cellSize = maxWidth / 15f

        // Draw Board Background Grid
        Column(modifier = Modifier.fillMaxSize()) {
            for (row in 0 until 15) {
                Row(modifier = Modifier.weight(1f)) {
                    for (col in 0 until 15) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                        ) {
                            DrawBoardCell(row = row, col = col)
                        }
                    }
                }
            }
        }

        // Draw the 4 big unified Yards
        DrawYard(color = LudoRed, startRow = 0, startCol = 0, cellSize = cellSize)
        DrawYard(color = LudoGreen, startRow = 0, startCol = 9, cellSize = cellSize)
        DrawYard(color = LudoBlue, startRow = 9, startCol = 0, cellSize = cellSize)
        DrawYard(color = LudoYellow, startRow = 9, startCol = 9, cellSize = cellSize)

        // Draw Center Home Triangles
        Box(
            modifier = Modifier
                .offset(x = cellSize * 6, y = cellSize * 6)
                .size(cellSize * 3)
        ) {
            CenterHomeTriangle()
        }

        // Render Tokens with overlap clustering logic!
        val allActiveTokens = remember(gameState.players) {
            gameState.players.filter { it.isActive }.flatMap { p -> p.tokens.map { t -> p to t } }
        }

        // Group tokens by their board coordinate so we can cluster multiple tokens on the same cell
        val tokensByCoordinate = remember(allActiveTokens) {
            allActiveTokens.groupBy { (player, token) ->
                LudoBoardLayout.getTokenCoordinate(player.color, token.id, token.position)
            }
        }

        tokensByCoordinate.forEach { (coord, tokensAtCoord) ->
            val numTokens = tokensAtCoord.size
            tokensAtCoord.forEachIndexed { index, (player, token) ->
                // Calculate small sub-offsets inside the cell if multiple tokens are on it
                val (offsetX, offsetY) = remember(numTokens, index) {
                    when (numTokens) {
                        1 -> Pair(0f, 0f)
                        2 -> {
                            // Place side by side
                            val spacing = 0.22f
                            if (index == 0) Pair(-spacing, 0f) else Pair(spacing, 0f)
                        }
                        3 -> {
                            // Triangle shape
                            val spacing = 0.22f
                            when (index) {
                                0 -> Pair(0f, -spacing)
                                1 -> Pair(-spacing, spacing)
                                else -> Pair(spacing, spacing)
                            }
                        }
                        else -> {
                            // 2x2 grid
                            val spacing = 0.22f
                            when (index) {
                                0 -> Pair(-spacing, -spacing)
                                1 -> Pair(spacing, -spacing)
                                2 -> Pair(-spacing, spacing)
                                else -> Pair(spacing, spacing)
                            }
                        }
                    }
                }

                val finalX = cellSize * (coord.col + offsetX)
                val finalY = cellSize * (coord.row + offsetY)

                val isActivePlayerToken = gameState.activePlayer?.color == player.color
                val isValidMove = isActivePlayerToken && validTokenIds.contains(token.id) && !gameState.isGameOver

                Box(
                    modifier = Modifier
                        .offset(x = finalX, y = finalY)
                        .size(cellSize)
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    TokenComponent(
                        color = player.color,
                        tokenId = token.id,
                        isValidMove = isValidMove,
                        isMoving = gameState.selectedTokenId == token.id && player.color == gameState.activePlayer?.color,
                        onClick = {
                            if (isValidMove) {
                                onTokenSelected(token.id)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun DrawBoardCell(row: Int, col: Int) {
    when {
        // --- GREEN YARD (Top-Left 6x6) ---
        row in 0..5 && col in 0..5 -> {
            Box(modifier = Modifier.fillMaxSize())
        }

        // --- YELLOW YARD (Top-Right 6x6) ---
        row in 0..5 && col in 9..14 -> {
            Box(modifier = Modifier.fillMaxSize())
        }

        // --- RED YARD (Bottom-Left 6x6) ---
        row in 9..14 && col in 0..5 -> {
            Box(modifier = Modifier.fillMaxSize())
        }

        // --- BLUE YARD (Bottom-Right 6x6) ---
        row in 9..14 && col in 9..14 -> {
            Box(modifier = Modifier.fillMaxSize())
        }

        // --- CENTER HOME (3x3 skipped background, drawn as Canvas separately) ---
        row in 6..8 && col in 6..8 -> {
            Box(modifier = Modifier.fillMaxSize())
        }

        // --- PATH TRACKS ---
        else -> {
            val coordinate = Coordinate(row, col)
            val isRedHomePath = row == 7 && col in 1..5
            val isGreenHomePath = col == 7 && row in 1..5
            val isYellowHomePath = row == 7 && col in 9..13
            val isBlueHomePath = col == 7 && row in 9..13

            val isRedArrow = row == 7 && col == 0
            val isGreenArrow = row == 0 && col == 7
            val isYellowArrow = row == 7 && col == 14
            val isBlueArrow = row == 14 && col == 7

            val isRedStart = row == 6 && col == 1
            val isGreenStart = row == 1 && col == 8
            val isYellowStart = row == 8 && col == 13
            val isBlueStart = row == 13 && col == 6

            val isSafeStar = LudoBoardLayout.isSafeCoordinate(coordinate) &&
                    !isRedStart && !isGreenStart && !isYellowStart && !isBlueStart

            val cellColor = when {
                isRedHomePath || isRedArrow -> LudoRed
                isGreenHomePath || isGreenArrow -> LudoGreen
                isYellowHomePath || isYellowArrow -> LudoYellow
                isBlueHomePath || isBlueArrow -> LudoBlue
                isGreenStart -> LudoGreen
                isYellowStart -> LudoYellow
                isBlueStart -> LudoBlue
                isRedStart -> LudoRed
                else -> Color.White
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(cellColor)
                    .border(1.dp, Color(0xFF333333)),
                contentAlignment = Alignment.Center
            ) {
                if (isSafeStar) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "Safe Zone",
                        tint = LudoSafeGold,
                        modifier = Modifier.fillMaxSize(0.7f)
                    )
                } else if (isRedStart || isGreenStart || isYellowStart || isBlueStart) {
                    // Draw a subtle white star inside starting cells to look gorgeous
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "Start Cell",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxSize(0.6f)
                    )
                } else if (isRedArrow) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxSize(0.6f)
                    )
                } else if (isGreenArrow) {
                    Icon(
                        imageVector = Icons.Filled.ArrowDownward,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxSize(0.6f)
                    )
                } else if (isYellowArrow) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxSize(0.6f)
                    )
                } else if (isBlueArrow) {
                    Icon(
                        imageVector = Icons.Filled.ArrowUpward,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxSize(0.6f)
                    )
                }
            }
        }
    }
}

@Composable
fun TokenPocket(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize(0.6f)
            .background(color, CircleShape)
            .border(2.dp, Color(0xFF333333), CircleShape)
    )
}

@Composable
fun DrawYard(color: Color, startRow: Int, startCol: Int, cellSize: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .offset(x = cellSize * startCol, y = cellSize * startRow)
            .size(cellSize * 6)
            .background(color)
            .border(2.dp, Color(0xFF333333))
    ) {
        // White inner box is 4x4 cells (from cell 1 to 4)
        Box(
            modifier = Modifier
                .offset(x = cellSize * 1, y = cellSize * 1)
                .size(cellSize * 4)
                .background(Color.White)
                .border(2.dp, Color(0xFF333333))
        ) {
            // Draw a cross inside the white box dividing it into 4 quadrants
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawLine(color, Offset(w / 2f, 0f), Offset(w / 2f, h), strokeWidth = 2.dp.toPx())
                drawLine(color, Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 2.dp.toPx())
            }

            // Draw 4 pockets centered at positions (1,1), (2,1), (1,2), (2,2) inside the white box
            val pocketOffsets = listOf(
                Pair(1, 1), Pair(2, 1),
                Pair(1, 2), Pair(2, 2)
            )
            pocketOffsets.forEach { (c, r) ->
                Box(
                    modifier = Modifier
                        .offset(x = cellSize * c, y = cellSize * r)
                        .size(cellSize),
                    contentAlignment = Alignment.Center
                ) {
                    TokenPocket(color)
                }
            }
        }
    }
}

@Composable
fun CenterHomeTriangle() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Top Triangle (Green)
        val pathGreen = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w / 2f, h / 2f)
            close()
        }
        drawPath(pathGreen, LudoGreen)

        // Right Triangle (Yellow)
        val pathYellow = Path().apply {
            moveTo(w, 0f)
            lineTo(w, h)
            lineTo(w / 2f, h / 2f)
            close()
        }
        drawPath(pathYellow, LudoYellow)

        // Bottom Triangle (Blue)
        val pathBlue = Path().apply {
            moveTo(w, h)
            lineTo(0f, h)
            lineTo(w / 2f, h / 2f)
            close()
        }
        drawPath(pathBlue, LudoBlue)

        // Left Triangle (Red)
        val pathRed = Path().apply {
            moveTo(0f, h)
            lineTo(0f, 0f)
            lineTo(w / 2f, h / 2f)
            close()
        }
        drawPath(pathRed, LudoRed)

        // Draw dark outline border separating triangles in classic style
        drawLine(Color(0xFF333333), Offset(0f, 0f), Offset(w, h), strokeWidth = 2.dp.toPx())
        drawLine(Color(0xFF333333), Offset(w, 0f), Offset(0f, h), strokeWidth = 2.dp.toPx())
    }
}

@Composable
fun TokenComponent(
    color: PlayerColor,
    tokenId: Int,
    isValidMove: Boolean,
    isMoving: Boolean,
    onClick: () -> Unit
) {
    val tokenColor = when (color) {
        PlayerColor.RED -> LudoRed
        PlayerColor.GREEN -> LudoGreen
        PlayerColor.YELLOW -> LudoYellow
        PlayerColor.BLUE -> LudoBlue
    }

    val tokenColorDark = when (color) {
        PlayerColor.RED -> LudoRedDark
        PlayerColor.GREEN -> LudoGreenDark
        PlayerColor.YELLOW -> LudoYellowDark
        PlayerColor.BLUE -> LudoBlueDark
    }

    // Interactive Pulsing Animation for valid moves
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isValidMove) 1.25f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    // Bounce animation when moving
    val bounceY by animateFloatAsState(
        targetValue = if (isMoving) -16f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "bounce"
    )

    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = bounceY
            }
            .fillMaxSize(0.75f)
            .shadow(4.dp, CircleShape)
            .background(tokenColor, CircleShape)
            .border(2.dp, Color.White, CircleShape)
            .testTag("token_${color.name.lowercase()}_$tokenId")
            .clickable(enabled = isValidMove) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        // Core inside crown circle
        Box(
            modifier = Modifier
                .fillMaxSize(0.55f)
                .background(Color.White, CircleShape)
                .border(1.5.dp, tokenColorDark, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            // Little dot
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(tokenColor, CircleShape)
            )
        }
    }
}
