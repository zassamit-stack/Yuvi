package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameState
import com.example.model.PlayerColor
import com.example.ui.components.*
import com.example.viewmodel.LudoViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlinePlayScreen(
    gameState: GameState,
    validTokenIds: List<Int>,
    onRollDice: () -> Unit,
    onTokenSelected: (Int) -> Unit,
    onBackToDashboard: () -> Unit,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSendChatMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activePlayer = gameState.activePlayer
    val chatListState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current
    var textMessageInput by remember { mutableStateOf("") }

    // Auto scroll chat to bottom when new messages arrive
    LaunchedEffect(gameState.chatMessages.size) {
        if (gameState.chatMessages.isNotEmpty()) {
            chatListState.animateScrollToItem(gameState.chatMessages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Online Match", fontWeight = FontWeight.Bold)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                "Room: ${gameState.roomCode}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackToDashboard) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    // Latency indicator
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color(0xFF66BB6A), CircleShape)
                        )
                        Text(
                            "${gameState.connectionLatencyMs}ms",
                            fontSize = 11.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            val isWideScreen = maxWidth > 650.dp

            if (isWideScreen) {
                // --- TABLET/LANDSCAPE LAYOUT (Side-by-Side) ---
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Left Column: Board and Dice Rollers
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            LudoBoard(
                                gameState = gameState,
                                validTokenIds = validTokenIds,
                                onTokenSelected = onTokenSelected
                            )
                        }

                        // Local roll controls
                        OnlineRollPanel(
                            gameState = gameState,
                            validTokenIds = validTokenIds,
                            onRollDice = onRollDice,
                            activePlayer = activePlayer
                        )
                    }

                    // Right Column: Voice and Chat Panel
                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VoiceChannelPanel(
                            gameState = gameState,
                            onToggleMute = onToggleMute,
                            onVolumeChange = onVolumeChange,
                            modifier = Modifier.weight(0.7f)
                        )

                        TextChatPanel(
                            chatMessages = gameState.chatMessages,
                            textInput = textMessageInput,
                            onTextInputChange = { textMessageInput = it },
                            onSendMessage = { messageText ->
                                if (messageText.isNotBlank()) {
                                    onSendChatMessage(messageText)
                                    textMessageInput = ""
                                    keyboardController?.hide()
                                }
                            },
                            chatListState = chatListState,
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                }
            } else {
                // --- COMPACT MOBILE LAYOUT (Vertical Stack) ---
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Active Board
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

                    // Lower Panels (Voice channels + Text chat stacked in tabs or cards)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .shadow(4.dp, RoundedCornerShape(20.dp))
                            .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Mini horizontal scroll of active voice speakers
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFFAFAFA))
                                    .padding(vertical = 4.dp, horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Mic, contentDescription = null, tint = Color(0xFF66BB6A), modifier = Modifier.size(16.dp))
                                    Text("Lobby Voice Club", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = onToggleMute,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (gameState.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                            contentDescription = "Mute",
                                            tint = if (gameState.isMuted) LudoRed else Color.Gray,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Left Side: Voice participants list
                                Column(
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    gameState.players.forEach { player ->
                                        val isSpeaking = gameState.activeSpeakers.contains(player.color)
                                        val pColor = when (player.color) {
                                            PlayerColor.RED -> LudoRed
                                            PlayerColor.GREEN -> LudoGreen
                                            PlayerColor.YELLOW -> LudoSafeGold
                                            PlayerColor.BLUE -> LudoBlue
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    if (isSpeaking) pColor.copy(alpha = 0.15f) else Color.Transparent
                                                )
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            // Avatar
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .background(pColor, CircleShape)
                                                    .border(
                                                        width = if (isSpeaking) 2.dp else 1.dp,
                                                        color = if (isSpeaking) Color(0xFF66BB6A) else Color.White,
                                                        shape = CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    player.name.take(1).uppercase(),
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            }

                                            Text(
                                                player.name,
                                                fontSize = 10.sp,
                                                fontWeight = if (isSpeaking) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1,
                                                modifier = Modifier.weight(1f)
                                            )

                                            if (isSpeaking) {
                                                MiniJumpingWaveform()
                                            }
                                        }
                                    }
                                }

                                // Right Side: Compact Chat messages list
                                Column(
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .fillMaxHeight()
                                ) {
                                    TextChatPanel(
                                        chatMessages = gameState.chatMessages,
                                        textInput = textMessageInput,
                                        onTextInputChange = { textMessageInput = it },
                                        onSendMessage = { messageText ->
                                            if (messageText.isNotBlank()) {
                                                onSendChatMessage(messageText)
                                                textMessageInput = ""
                                                keyboardController?.hide()
                                            }
                                        },
                                        chatListState = chatListState,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            // Dynamic local rolling bar
                            OnlineRollPanel(
                                gameState = gameState,
                                validTokenIds = validTokenIds,
                                onRollDice = onRollDice,
                                activePlayer = activePlayer,
                                isCompact = true
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OnlineRollPanel(
    gameState: GameState,
    validTokenIds: List<Int>,
    onRollDice: () -> Unit,
    activePlayer: com.example.model.Player?,
    isCompact: Boolean = false
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp))
            .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isCompact) 8.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val themeColor = when (activePlayer?.color) {
                PlayerColor.RED -> LudoRed
                PlayerColor.GREEN -> LudoGreen
                PlayerColor.YELLOW -> LudoSafeGold
                PlayerColor.BLUE -> LudoBlue
                else -> MaterialTheme.colorScheme.primary
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                if (gameState.isGameOver) {
                    Text(
                        "🎉 Match Finished!",
                        fontWeight = FontWeight.Bold,
                        color = LudoRed,
                        fontSize = 13.sp
                    )
                } else {
                    Text(
                        text = if (activePlayer?.isAi == false) "YOUR TURN!" else "${activePlayer?.name ?: "Player"}'s Turn",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = themeColor
                    )
                    Text(
                        text = if (gameState.hasRolled) {
                            if (validTokenIds.isNotEmpty()) "Choose a token!" else "No moves available!"
                        } else {
                            if (activePlayer?.isAi == false) "Roll the dice now!" else "Thinking..."
                        },
                        fontSize = 10.sp,
                        color = Color.Gray
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DiceFace(
                    value = gameState.diceValue,
                    color = themeColor,
                    hasRolled = gameState.hasRolled,
                    onClick = {
                        if (!gameState.hasRolled && activePlayer?.isAi == false && !gameState.isGameOver) {
                            onRollDice()
                        }
                    }
                )

                if (!gameState.hasRolled && activePlayer?.isAi == false && !gameState.isGameOver) {
                    Button(
                        onClick = onRollDice,
                        colors = ButtonDefaults.buttonColors(containerColor = themeColor),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("online_roll_btn")
                    ) {
                        Text("ROLL", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun VoiceChannelPanel(
    gameState: GameState,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp))
            .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Channel Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.RecordVoiceOver,
                        contentDescription = null,
                        tint = Color(0xFF66BB6A)
                    )
                    Text(
                        "Voice Channel",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFE8F5E9))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        "CONNECTED",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF2E7D32)
                    )
                }
            }

            // Participants Grid/List
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                gameState.players.forEach { p ->
                    val isSpeaking = gameState.activeSpeakers.contains(p.color)
                    val pColor = when (p.color) {
                        PlayerColor.RED -> LudoRed
                        PlayerColor.GREEN -> LudoGreen
                        PlayerColor.YELLOW -> LudoSafeGold
                        PlayerColor.BLUE -> LudoBlue
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSpeaking) pColor.copy(alpha = 0.12f) else Color(0xFFF9FAFC)
                            )
                            .border(
                                width = if (isSpeaking) 1.5.dp else 0.dp,
                                color = if (isSpeaking) Color(0xFF66BB6A) else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Speaker avatar circle
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .shadow(1.dp, CircleShape)
                                .background(pColor, CircleShape)
                                .border(
                                    width = if (isSpeaking) 2.dp else 1.dp,
                                    color = if (isSpeaking) Color(0xFF66BB6A) else Color.White,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                p.name.take(1).uppercase(),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                p.name,
                                fontWeight = if (isSpeaking) FontWeight.Bold else FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = Color.Black
                            )
                            Text(
                                text = if (isSpeaking) "Speaking..." else "Active in call",
                                fontSize = 10.sp,
                                color = if (isSpeaking) Color(0xFF2E7D32) else Color.Gray
                            )
                        }

                        if (isSpeaking) {
                            JumpingWaveform()
                        }
                    }
                }
            }

            Divider(color = Color(0xFFEEEEEE))

            // Microphone and Speaker Controls Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onToggleMute,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (gameState.isMuted) LudoRed else MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1.1f)
                ) {
                    Icon(
                        imageVector = if (gameState.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                        contentDescription = "Mute Toggle",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (gameState.isMuted) "UNMUTE" else "MUTE MIC", fontSize = 11.sp)
                }

                Row(
                    modifier = Modifier.weight(1.2f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.VolumeUp, contentDescription = "Speaker", tint = Color.Gray, modifier = Modifier.size(18.dp))
                    Slider(
                        value = gameState.speakerVolume,
                        onValueChange = onVolumeChange,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun TextChatPanel(
    chatMessages: List<com.example.model.ChatMessage>,
    textInput: String,
    onTextInputChange: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    chatListState: LazyListState,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp))
            .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Game Chat Room",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                Icon(Icons.Filled.Chat, contentDescription = null, tint = Color.LightGray)
            }

            // Message List
            LazyColumn(
                state = chatListState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(chatMessages) { chat ->
                    when {
                        chat.isSystem -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = chat.message,
                                    fontSize = 10.sp,
                                    color = Color.Gray,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFEEEEEE))
                                        .padding(horizontal = 10.dp, vertical = 2.dp)
                                )
                            }
                        }
                        else -> {
                            val isMe = chat.sender == "Player 1" || chat.sender != "Alex" && chat.sender != "Chloe" && chat.sender != "Sarah"

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        chat.sender,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isMe) MaterialTheme.colorScheme.primary else Color.DarkGray
                                    )
                                    Text(
                                        chat.timestamp,
                                        fontSize = 8.sp,
                                        color = Color.LightGray
                                    )
                                    if (chat.isVoiceTranscript) {
                                        Icon(Icons.Filled.Hearing, contentDescription = "Voice Transcript", tint = Color(0xFF66BB6A), modifier = Modifier.size(10.dp))
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = 10.dp,
                                                topEnd = 10.dp,
                                                bottomStart = if (isMe) 10.dp else 0.dp,
                                                bottomEnd = if (isMe) 0.dp else 10.dp
                                            )
                                        )
                                        .background(
                                            if (isMe) MaterialTheme.colorScheme.primaryContainer else Color(0xFFF1F3F6)
                                        )
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        chat.message,
                                        fontSize = 11.sp,
                                        color = Color.Black
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Emoji Reaction Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("😂", "😮", "🔥", "👑", "👍").forEach { emoji ->
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFF5F5F5))
                            .clickable { onSendMessage(emoji) }
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 16.sp)
                    }
                }
            }

            // Text Input field
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = onTextInputChange,
                    placeholder = { Text("Send a chat reaction...", fontSize = 11.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_text"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                IconButton(
                    onClick = {
                        if (textInput.isNotBlank()) {
                            onSendMessage(textInput)
                        }
                    },
                    modifier = Modifier
                        .shadow(1.dp, CircleShape)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                ) {
                    Icon(Icons.Filled.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

// Custom animated voice wave indicators!
@Composable
fun JumpingWaveform() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(18.dp)
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "wave")
        val heights = listOf(
            infiniteTransition.animateFloat(
                initialValue = 4f, targetValue = 18f,
                animationSpec = infiniteRepeatable(tween(400, easing = LinearEasing), RepeatMode.Reverse),
                label = "h1"
            ),
            infiniteTransition.animateFloat(
                initialValue = 10f, targetValue = 4f,
                animationSpec = infiniteRepeatable(tween(300, easing = LinearEasing), RepeatMode.Reverse),
                label = "h2"
            ),
            infiniteTransition.animateFloat(
                initialValue = 4f, targetValue = 14f,
                animationSpec = infiniteRepeatable(tween(500, easing = LinearEasing), RepeatMode.Reverse),
                label = "h3"
            ),
            infiniteTransition.animateFloat(
                initialValue = 16f, targetValue = 6f,
                animationSpec = infiniteRepeatable(tween(350, easing = LinearEasing), RepeatMode.Reverse),
                label = "h4"
            )
        )

        heights.forEach { height ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(height.value.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(Color(0xFF66BB6A))
            )
        }
    }
}

@Composable
fun MiniJumpingWaveform() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(1.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(10.dp)
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "mini_wave")
        val heights = listOf(
            infiniteTransition.animateFloat(
                initialValue = 2f, targetValue = 10f,
                animationSpec = infiniteRepeatable(tween(350, easing = LinearEasing), RepeatMode.Reverse),
                label = "mh1"
            ),
            infiniteTransition.animateFloat(
                initialValue = 8f, targetValue = 2f,
                animationSpec = infiniteRepeatable(tween(250, easing = LinearEasing), RepeatMode.Reverse),
                label = "mh2"
            ),
            infiniteTransition.animateFloat(
                initialValue = 2f, targetValue = 7f,
                animationSpec = infiniteRepeatable(tween(450, easing = LinearEasing), RepeatMode.Reverse),
                label = "mh3"
            )
        )

        heights.forEach { height ->
            Box(
                modifier = Modifier
                    .width(1.8.dp)
                    .height(height.value.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(Color(0xFF66BB6A))
            )
        }
    }
}
