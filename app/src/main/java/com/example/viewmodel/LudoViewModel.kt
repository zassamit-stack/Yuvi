package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import kotlin.random.Random

class LudoViewModel(application: Application) : AndroidViewModel(application) {

    private val _gameState = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    // Screen state
    private val _currentScreen = MutableStateFlow("dashboard") // dashboard, lobby, match
    val currentScreen: StateFlow<String> = _currentScreen.asStateFlow()

    // Config options
    private val _selectedColor = MutableStateFlow(PlayerColor.GREEN)
    val selectedColor: StateFlow<PlayerColor> = _selectedColor.asStateFlow()

    private val _playerName = MutableStateFlow("Player 1")
    val playerName: StateFlow<String> = _playerName.asStateFlow()

    // List of active lobbies for the simulated search
    private val _lobbies = MutableStateFlow<List<LobbyRoom>>(emptyList())
    val lobbies: StateFlow<List<LobbyRoom>> = _lobbies.asStateFlow()

    private var aiJob: kotlinx.coroutines.Job? = null
    private var voiceTimerJob: kotlinx.coroutines.Job? = null
    private var consecutiveSixes = 0

    // Personalities of simulated players
    private val simulatedPersonalities = mapOf(
        PlayerColor.RED to PlayerProfile("Alex", "Red", "Competitive Gamer", "Yo, let's go!", listOf("Dude, what a roll!", "No way you just cut me!", "A 6! Finally!", "GG, well played.")),
        PlayerColor.YELLOW to PlayerProfile("Chloe", "Yellow", "Chill Friend", "Hey friends! Let's have fun", listOf("Good job!", "Oh no, poor token!", "Haha, we got this!", "Let's keep smiling!")),
        PlayerColor.BLUE to PlayerProfile("Sarah", "Blue", "Strategist", "Calculated moves only.", listOf("That was a logical move.", "Statistically, I should win.", "Nice placement.", "Fascinating match."))
    )

    data class PlayerProfile(
        val name: String,
        val colorName: String,
        val description: String,
        val intro: String,
        val genericQuotes: List<String>
    )

    data class LobbyRoom(
        val code: String,
        val hostName: String,
        val playersCount: Int,
        val isVoiceActive: Boolean
    )

    private val _playerGuestId = MutableStateFlow("")
    val playerGuestId: StateFlow<String> = _playerGuestId.asStateFlow()

    init {
        _playerGuestId.value = "GST-" + Random.nextInt(10000, 99999).toString()
        generateMockLobbies()
        startVoiceBanterSimulation()
    }

    fun setPlayerName(name: String) {
        _playerName.value = name
    }

    fun setSelectedColor(color: PlayerColor) {
        _selectedColor.value = color
    }

    fun navigateTo(screen: String) {
        _currentScreen.value = screen
        if (screen == "dashboard") {
            resetGame()
        }
    }

    private fun generateMockLobbies() {
        _lobbies.value = listOf(
            LobbyRoom("A9K2", "Alex's Den", 2, true),
            LobbyRoom("LUDO", "Chloe's Castle", 3, true),
            LobbyRoom("WAVE", "Strategic Sarah", 1, true),
            LobbyRoom("GAME", "Casual Room #4", 2, false)
        )
    }

    // Initialize Local/Offline Game
    fun startGame(isOnline: Boolean, roomCode: String = "") {
        if (isOnline) {
            if (roomCode.isBlank()) {
                createOnlineRoom()
            } else {
                joinOnlineRoom(roomCode)
            }
            return
        }

        val selected = _selectedColor.value
        val name = _playerName.value

        val playersList = ArrayList<Player>()
        
        // Local offline mode: user + 3 Local AIs
        for (color in PlayerColor.values()) {
            if (color == selected) {
                playersList.add(Player(color = color, name = name, isAi = false, isOnline = false, guestId = _playerGuestId.value, isHost = true, isActive = true))
            } else {
                playersList.add(Player(color = color, name = "AI ${color.displayName}", isAi = true, isOnline = false, guestId = "BOT-${Random.nextInt(10000, 99999)}", isHost = false, isActive = true))
            }
        }

        // Arrange turn order: Red (index 0), Green (index 1), Yellow (index 2), Blue (index 3)
        playersList.sortBy { it.color.ordinal }

        _gameState.value = GameState(
            players = playersList,
            activePlayerIndex = 0, // Starts with RED
            diceValue = 0,
            hasRolled = false,
            isOnlineMode = false,
            roomCode = "",
            isVoiceChatConnected = false,
            isRoomStarted = true,
            isCurrentUserHost = true,
            chatMessages = emptyList()
        )

        consecutiveSixes = 0
        navigateTo("match")
        addLog("Game started! RED Player goes first.")

        // If the first player (RED) is AI, trigger its turn
        checkAndTriggerAiTurn()
    }

    // Create Online Room (Host)
    fun createOnlineRoom() {
        val selected = _selectedColor.value
        val name = _playerName.value
        val hostCode = "RM-${Random.nextInt(1000, 9999)}"

        val playersList = ArrayList<Player>()
        for (color in PlayerColor.values()) {
            if (color == selected) {
                playersList.add(
                    Player(
                        color = color,
                        name = name,
                        isAi = false,
                        isOnline = true,
                        guestId = _playerGuestId.value,
                        isHost = true,
                        isActive = true
                    )
                )
            } else {
                val profile = simulatedPersonalities[color] ?: PlayerProfile("Bot", "Color", "", "", emptyList())
                playersList.add(
                    Player(
                        color = color,
                        name = profile.name,
                        isAi = true,
                        isOnline = true,
                        guestId = "GST-" + Random.nextInt(10000, 99999).toString(),
                        isHost = false,
                        isActive = true
                    )
                )
            }
        }

        playersList.sortBy { it.color.ordinal }

        _gameState.value = GameState(
            players = playersList,
            activePlayerIndex = 0,
            diceValue = 0,
            hasRolled = false,
            isOnlineMode = true,
            roomCode = hostCode,
            isVoiceChatConnected = true,
            isRoomStarted = false,
            isCurrentUserHost = true,
            chatMessages = listOf(
                ChatMessage("System", "Room $hostCode created. You are the Host!", getCurrentTimeString(), isSystem = true),
                ChatMessage("System", "Guest IDs are assigned. You can Join or Kick any player.", getCurrentTimeString(), isSystem = true)
            )
        )

        navigateTo("room")
    }

    // Join Online Room (Guest)
    fun joinOnlineRoom(roomCode: String) {
        val selected = _selectedColor.value
        val name = _playerName.value
        val code = roomCode.ifBlank { "RM-${Random.nextInt(1000, 9999)}" }

        val playersList = ArrayList<Player>()
        val hostColor = PlayerColor.values().first { it != selected }

        for (color in PlayerColor.values()) {
            if (color == selected) {
                playersList.add(
                    Player(
                        color = color,
                        name = name,
                        isAi = false,
                        isOnline = true,
                        guestId = _playerGuestId.value,
                        isHost = false,
                        isActive = true
                    )
                )
            } else {
                val isHost = color == hostColor
                val profile = simulatedPersonalities[color] ?: PlayerProfile("Bot", "Color", "", "", emptyList())
                playersList.add(
                    Player(
                        color = color,
                        name = profile.name + if (isHost) " (Host)" else "",
                        isAi = true,
                        isOnline = true,
                        guestId = if (isHost) "HST-" + Random.nextInt(10000, 99999).toString() else "GST-" + Random.nextInt(10000, 99999).toString(),
                        isHost = isHost,
                        isActive = true
                    )
                )
            }
        }

        playersList.sortBy { it.color.ordinal }

        _gameState.value = GameState(
            players = playersList,
            activePlayerIndex = 0,
            diceValue = 0,
            hasRolled = false,
            isOnlineMode = true,
            roomCode = code,
            isVoiceChatConnected = true,
            isRoomStarted = false,
            isCurrentUserHost = false,
            chatMessages = listOf(
                ChatMessage("System", "Joined Room $code. Waiting for Host to start...", getCurrentTimeString(), isSystem = true)
            )
        )

        navigateTo("room")

        // Simulate host starting the match after 4 seconds
        viewModelScope.launch {
            delay(4000)
            if (_currentScreen.value == "room" && !_gameState.value.isRoomStarted) {
                addChatMessage("System", "Host has started the match!", isVoice = false)
                startRoomMatch()
            }
        }
    }

    fun kickPlayer(color: PlayerColor) {
        val state = _gameState.value
        if (!state.isCurrentUserHost) return
        
        val playerToKick = state.players.firstOrNull { it.color == color } ?: return
        if (playerToKick.color == _selectedColor.value) return

        _gameState.update { s ->
            val updatedPlayers = s.players.map { player ->
                if (player.color == color) {
                    player.copy(
                        name = "Empty Seat",
                        guestId = "",
                        isActive = false,
                        isAi = false,
                        isOnline = false
                    )
                } else {
                    player
                }
            }
            s.copy(
                players = updatedPlayers,
                chatMessages = s.chatMessages + ChatMessage("System", "${playerToKick.name} was kicked from the room.", getCurrentTimeString(), isSystem = true)
            )
        }
        addLog("${playerToKick.name} was kicked.")
    }

    fun joinGuestPlayer(color: PlayerColor, isBot: Boolean = false) {
        val state = _gameState.value
        if (!state.isCurrentUserHost) return

        val guestNames = listOf("Emma", "Liam", "Sophia", "Noah", "Olivia", "James", "Ava", "Benjamin", "Mia", "Lucas")
        val randomName = if (isBot) "Bot ${color.displayName}" else guestNames.random()
        val randomGuestId = if (isBot) "BOT-${Random.nextInt(10000, 99999)}" else "GST-${Random.nextInt(10000, 99999)}"

        _gameState.update { s ->
            val updatedPlayers = s.players.map { player ->
                if (player.color == color) {
                    player.copy(
                        name = randomName,
                        guestId = randomGuestId,
                        isActive = true,
                        isAi = true,
                        isOnline = !isBot
                    )
                } else {
                    player
                }
            }
            s.copy(
                players = updatedPlayers,
                chatMessages = s.chatMessages + ChatMessage("System", "$randomName (Guest ID: $randomGuestId) joined.", getCurrentTimeString(), isSystem = true)
            )
        }
        addLog("$randomName joined the game.")
    }

    fun startRoomMatch() {
        val activeCount = _gameState.value.players.count { it.isActive }
        if (activeCount < 2) {
            _gameState.update { s ->
                s.copy(
                    chatMessages = s.chatMessages + ChatMessage("System", "Need at least 2 active players to start!", getCurrentTimeString(), isSystem = true)
                )
            }
            return
        }

        _gameState.update { s ->
            s.copy(
                isRoomStarted = true,
                activePlayerIndex = s.players.indexOfFirst { it.isActive }.coerceAtLeast(0)
            )
        }
        
        val firstActivePlayer = _gameState.value.players.firstOrNull { it.isActive }
        addLog("Match started! ${firstActivePlayer?.name ?: "First active"} goes first.")
        
        navigateTo("match")

        viewModelScope.launch {
            delay(1000)
            _gameState.value.players.forEach { p ->
                if (p.isActive && p.color != _selectedColor.value) {
                    val profile = simulatedPersonalities[p.color] ?: return@forEach
                    addChatMessage(p.name, profile.intro)
                    triggerVoiceIndicator(p.color, 2000)
                }
            }
        }

        checkAndTriggerAiTurn()
    }

    private fun resetGame() {
        aiJob?.cancel()
        _gameState.value = GameState()
        consecutiveSixes = 0
    }

    // Chat Management
    private fun getCurrentTimeString(): String {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }

    fun sendUserChatMessage(message: String) {
        if (message.isBlank()) return
        addChatMessage(_playerName.value, message)

        // Trigger reactions from online friends using Gemini or local fallback!
        if (_gameState.value.isOnlineMode) {
            viewModelScope.launch {
                // Randomly choose an online friend to react to the player's message
                val responderColor = PlayerColor.values().filter { it != _selectedColor.value }.random()
                val responder = simulatedPersonalities[responderColor] ?: return@launch
                delay(1500)
                
                getGeminiReaction(responder, message) { reaction ->
                    addChatMessage(responder.name, reaction)
                    triggerVoiceIndicator(responderColor, 2500)
                }
            }
        }
    }

    private fun addChatMessage(sender: String, message: String, isVoice: Boolean = false) {
        _gameState.update { state ->
            val updatedList = state.chatMessages + ChatMessage(sender, message, getCurrentTimeString(), isVoiceTranscript = isVoice)
            state.copy(chatMessages = updatedList)
        }
    }

    // Dice Rolling logic
    fun rollDice() {
        val state = _gameState.value
        if (state.isGameOver || state.hasRolled) return

        val activePlayer = state.activePlayer ?: return
        if (activePlayer.isAi) return // Block user from rolling for AI

        performRoll()
    }

    private fun performRoll() {
        viewModelScope.launch {
            // Dice roll animation (simulated quickly)
            var tempRoll = 1
            repeat(6) {
                tempRoll = Random.nextInt(1, 7)
                _gameState.update { it.copy(diceValue = tempRoll) }
                delay(80)
            }

            val finalRoll = Random.nextInt(1, 7)
            _gameState.update {
                it.copy(
                    diceValue = finalRoll,
                    hasRolled = true
                )
            }

            val activePlayer = _gameState.value.activePlayer ?: return@launch
            addLog("${activePlayer.name} rolled a $finalRoll!")

            // Ludo Rule: Three consecutive 6s skip turn
            if (finalRoll == 6) {
                consecutiveSixes++
                if (consecutiveSixes == 3) {
                    addLog("Three consecutive 6s! Turn skipped!")
                    consecutiveSixes = 0
                    delay(1500)
                    nextTurn()
                    return@launch
                }
            } else {
                consecutiveSixes = 0
            }

            // Check valid moves for current roll
            val validMoves = getValidTokensForMove(activePlayer, finalRoll)
            if (validMoves.isEmpty()) {
                addLog("No valid moves available for ${activePlayer.name}!")
                delay(1500)
                nextTurn()
            } else {
                // If it is a local human, wait for their selection.
                // If AI, AI will make selection in its automated loop
            }
        }
    }

    // Token movement rules
    fun selectToken(tokenId: Int) {
        val state = _gameState.value
        if (state.isGameOver || !state.hasRolled) return

        val activePlayer = state.activePlayer ?: return
        if (activePlayer.isAi) return // Can't play for AI

        val validTokens = getValidTokensForMove(activePlayer, state.diceValue)
        if (!validTokens.contains(tokenId)) {
            addLog("Invalid token selection! Choose an active token.")
            return
        }

        moveTokenSequence(activePlayer.color, tokenId, state.diceValue)
    }

    private fun moveTokenSequence(color: PlayerColor, tokenId: Int, steps: Int) {
        viewModelScope.launch {
            _gameState.update { it.copy(selectedTokenId = tokenId) }

            // Find current token state
            var currentPos = 0
            _gameState.update { state ->
                val player = state.players.firstOrNull { it.color == color }
                val token = player?.tokens?.firstOrNull { it.id == tokenId }
                currentPos = token?.position ?: 0
                state
            }

            // Calculate exact path positions for realistic step-by-step walking animation!
            val targetPos = if (currentPos == 0 && steps == 6) 1 else currentPos + steps
            
            if (currentPos == 0 && steps == 6) {
                // Instantly deploy out of yard
                updateTokenPosition(color, tokenId, 1)
                addLog("${simulatedName(color)} deployed a token out of the yard!")
                delay(300)
            } else {
                // Step-by-step moving animation
                for (p in (currentPos + 1)..targetPos) {
                    updateTokenPosition(color, tokenId, p)
                    delay(150) // Speed of movement walk
                }
                addLog("${simulatedName(color)} moved a token forward by $steps steps.")
            }

            // Check if landed on opponent to CUT them!
            val finalPos = targetPos
            val tokenCoord = LudoBoardLayout.getTokenCoordinate(color, tokenId, finalPos)
            
            var capturedOpponent = false
            if (finalPos in 1..51 && !LudoBoardLayout.isSafeCoordinate(tokenCoord)) {
                // Check other players' tokens on common track
                _gameState.update { state ->
                    var newState = state
                    val updatedPlayers = state.players.map { player ->
                        if (player.color != color) {
                            val updatedTokens = player.tokens.map { opponentToken ->
                                if (opponentToken.position in 1..51) {
                                    val oppCoord = LudoBoardLayout.getTokenCoordinate(player.color, opponentToken.id, opponentToken.position)
                                    if (oppCoord == tokenCoord) {
                                        capturedOpponent = true
                                        addLog("${simulatedName(color)} CUT ${player.name}'s token!")
                                        opponentToken.copy(position = 0) // Reset to Yard!
                                    } else {
                                        opponentToken
                                    }
                                } else {
                                    opponentToken
                                }
                            }
                            player.copy(tokens = updatedTokens)
                        } else {
                            player
                        }
                    }
                    newState.copy(players = updatedPlayers)
                }
            }

            // Check if player won / got all tokens home
            checkPlayerWinState(color)

            // Ludo Rule:
            // Roll again if rolled a 6, OR if cut an opponent, OR if token reached home (position 57)
            val gotHome = finalPos == 57
            val shouldRollAgain = (steps == 6 || capturedOpponent || gotHome) && !_gameState.value.isGameOver

            delay(600)
            _gameState.update { it.copy(selectedTokenId = null, hasRolled = false) }

            if (shouldRollAgain) {
                addLog("${simulatedName(color)} gets another roll!")
                if (isPlayerActiveAi()) {
                    delay(1000)
                    triggerAiPlay()
                }
            } else {
                nextTurn()
            }
        }
    }

    private fun updateTokenPosition(color: PlayerColor, tokenId: Int, newPos: Int) {
        _gameState.update { state ->
            val updatedPlayers = state.players.map { player ->
                if (player.color == color) {
                    val updatedTokens = player.tokens.map { token ->
                        if (token.id == tokenId) token.copy(position = newPos) else token
                    }
                    player.copy(tokens = updatedTokens)
                } else {
                    player
                }
            }
            state.copy(players = updatedPlayers)
        }
    }

    private fun checkPlayerWinState(color: PlayerColor) {
        val state = _gameState.value
        val player = state.players.firstOrNull { it.color == color } ?: return
        if (player.hasWon && !state.winningPlayers.contains(color)) {
            val updatedWinners = state.winningPlayers + color
            addLog("🎉 ${player.name} HAS COMPLETED THE GAME! Position #${updatedWinners.size}")
            
            _gameState.update {
                it.copy(
                    winningPlayers = updatedWinners,
                    isGameOver = updatedWinners.size >= 3 // Game ends when 3 players finish
                )
            }

            if (_gameState.value.isGameOver) {
                addLog("🏁 LUDO GAME COMPLETED! Congratulations to everyone!")
            }
        }
    }

    private fun nextTurn() {
        _gameState.update { state ->
            if (state.isGameOver) return@update state

            var nextIndex = (state.activePlayerIndex + 1) % state.players.size
            
            // Skip already finished or inactive players
            while (state.winningPlayers.contains(state.players[nextIndex].color) || !state.players[nextIndex].isActive) {
                nextIndex = (nextIndex + 1) % state.players.size
            }

            state.copy(
                activePlayerIndex = nextIndex,
                hasRolled = false,
                diceValue = 0,
                selectedTokenId = null
            )
        }

        consecutiveSixes = 0
        val activePlayer = _gameState.value.activePlayer ?: return
        addLog("It is now ${activePlayer.name}'s turn.")

        checkAndTriggerAiTurn()
    }

    private fun checkAndTriggerAiTurn() {
        if (isPlayerActiveAi()) {
            aiJob = viewModelScope.launch {
                delay(1200) // Delay before AI starts action
                triggerAiPlay()
            }
        }
    }

    private fun isPlayerActiveAi(): Boolean {
        return _gameState.value.activePlayer?.isAi == true
    }

    // AI Gameplay logic
    private suspend fun triggerAiPlay() {
        val state = _gameState.value
        if (state.isGameOver) return

        val aiPlayer = state.activePlayer ?: return
        if (!aiPlayer.isAi) return

        // 1. Roll Dice
        var tempRoll = 1
        repeat(5) {
            tempRoll = Random.nextInt(1, 7)
            _gameState.update { it.copy(diceValue = tempRoll) }
            delay(100)
        }
        val roll = Random.nextInt(1, 7)
        _gameState.update { it.copy(diceValue = roll, hasRolled = true) }
        addLog("${aiPlayer.name} rolled $roll")

        delay(1000)

        // 2. Evaluate Moves
        val validTokens = getValidTokensForMove(aiPlayer, roll)
        if (validTokens.isEmpty()) {
            addLog("No valid moves for ${aiPlayer.name}.")
            delay(1000)
            nextTurn()
            return
        }

        // AI Strategy Selection:
        // Priority 1: Cut opponent
        // Priority 2: Enter home goal (position 57)
        // Priority 3: Release token from yard (if roll is 6)
        // Priority 4: Safe zone progression
        // Priority 5: Move token furthest along the track
        var chosenTokenId = validTokens.first()
        var highestScore = -1

        for (tokenId in validTokens) {
            val token = aiPlayer.tokens[tokenId]
            var score = 10 // base score

            val nextPos = if (token.position == 0) 1 else token.position + roll

            // Goal check
            if (nextPos == 57) {
                score += 100
            }

            // Deploy check
            if (token.position == 0 && roll == 6) {
                score += 50
            }

            // Cut opponent check
            if (nextPos in 1..51) {
                val nextCoord = LudoBoardLayout.getTokenCoordinate(aiPlayer.color, tokenId, nextPos)
                if (!LudoBoardLayout.isSafeCoordinate(nextCoord)) {
                    val hasOpponent = state.players.any { other ->
                        other.color != aiPlayer.color && other.tokens.any { opponentToken ->
                            opponentToken.position in 1..51 &&
                                    LudoBoardLayout.getTokenCoordinate(other.color, opponentToken.id, opponentToken.position) == nextCoord
                        }
                    }
                    if (hasOpponent) {
                        score += 200 // Highest priority!
                    }
                }
            }

            // Forward progression
            if (token.position > 0) {
                score += token.position // Prefer moving tokens already on track
            }

            if (score > highestScore) {
                highestScore = score
                chosenTokenId = tokenId
            }
        }

        // Execute chosen move
        moveTokenSequence(aiPlayer.color, chosenTokenId, roll)
    }

    // Utility rules calculation
    fun getValidTokensForMove(player: Player, dice: Int): List<Int> {
        val validIds = ArrayList<Int>()
        for (token in player.tokens) {
            // Can't move finished tokens
            if (token.isHome) continue

            // If in yard, needs a 6 to deploy
            if (token.position == 0) {
                if (dice == 6) {
                    validIds.add(token.id)
                }
            } else {
                // If on board, target position must be <= 57
                if (token.position + dice <= 57) {
                    validIds.add(token.id)
                }
            }
        }
        return validIds
    }

    private fun simulatedName(color: PlayerColor): String {
        val player = _gameState.value.players.firstOrNull { it.color == color }
        return player?.name ?: color.displayName
    }

    private fun addLog(message: String) {
        _gameState.update { state ->
            state.copy(gameLogs = (state.gameLogs + message).takeLast(40))
        }
    }

    // Simulated Voice Chat actions
    fun toggleMute() {
        _gameState.update { it.copy(isMuted = !it.isMuted) }
    }

    fun setSpeakerVolume(volume: Float) {
        _gameState.update { it.copy(speakerVolume = volume) }
    }

    private fun triggerVoiceIndicator(color: PlayerColor, durationMs: Long) {
        if (!_gameState.value.isVoiceChatConnected || _gameState.value.isMuted) return
        _gameState.update { state ->
            state.copy(activeSpeakers = state.activeSpeakers + color)
        }
        viewModelScope.launch {
            delay(durationMs)
            _gameState.update { state ->
                state.copy(activeSpeakers = state.activeSpeakers - color)
            }
        }
    }

    // Voice Chat dynamic waveform simulation
    private fun startVoiceBanterSimulation() {
        voiceTimerJob = viewModelScope.launch {
            while (true) {
                delay(Random.nextLong(15000, 30000)) // Every 15-30s some friend speaks contextually!
                val state = _gameState.value
                if (state.isOnlineMode && !state.isGameOver) {
                    // Random friend speaks
                    val speakerColor = PlayerColor.values().filter { it != _selectedColor.value }.random()
                    val profile = simulatedPersonalities[speakerColor] ?: continue
                    
                    // Generate reaction about the current leader or status
                    val systemLogContext = state.gameLogs.lastOrNull() ?: "Ludo matches is active."
                    
                    getGeminiReaction(profile, "The latest game log is: '$systemLogContext'") { quote ->
                        addChatMessage(profile.name, quote, isVoice = true)
                        triggerVoiceIndicator(speakerColor, 3500)
                    }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        aiJob?.cancel()
        voiceTimerJob?.cancel()
    }

    // --- INTEGRATED GEMINI CHAT CLIENT ---
    // Queries the Gemini API REST endpoint in a non-blocking coroutine
    private fun getGeminiReaction(
        profile: PlayerProfile,
        contextMessage: String,
        onResult: (String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val apiKey = BuildConfig.GEMINI_API_KEY
            val isKeyConfigured = apiKey.isNotEmpty() && apiKey != "MY_GEMINI_API_KEY"

            if (!isKeyConfigured) {
                // Fallback gracefully to offline quotes if Gemini key is not entered
                val localQuote = profile.genericQuotes.random()
                withContext(Dispatchers.Main) {
                    onResult(localQuote)
                }
                return@launch
            }

            try {
                // Prepare instructions for the persona
                val prompt = """
                    You are playing a friendly game of Ludo with online friends. 
                    Your name is '${profile.name}', and you are playing as the '${profile.colorName}' tokens.
                    Your personality: ${profile.description}.
                    The current user said or experienced: "$contextMessage".
                    Provide a short, extremely snappy, conversational reaction (maximum 10 words, no more!). 
                    Sound like a real person typing in a mobile game chat or talking over Discord. 
                    Be friendly, funny, or slightly competitive. Do not use quotes in your response.
                """.trimIndent()

                // Call REST endpoint using standard HTTP connection
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json; utf-8")
                connection.doOutput = true
                connection.connectTimeout = 5000
                connection.readTimeout = 5000

                val requestJson = JSONObject().apply {
                    put("contents", JSONArray().apply {
                        put(JSONObject().apply {
                            put("parts", JSONArray().apply {
                                put(JSONObject().apply {
                                    put("text", prompt)
                                })
                            })
                        })
                    })
                }

                connection.outputStream.use { os ->
                    val input = requestJson.toString().toByteArray(Charsets.UTF_8)
                    os.write(input, 0, input.size)
                }

                val responseCode = connection.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { br ->
                        val response = StringBuilder()
                        var responseLine: String?
                        while (br.readLine().also { responseLine = it } != null) {
                            response.append(responseLine!!.trim())
                        }
                        
                        // Parse JSON response
                        val jsonResponse = JSONObject(response.toString())
                        val text = jsonResponse.getJSONArray("candidates")
                            .getJSONObject(0)
                            .getJSONObject("content")
                            .getJSONArray("parts")
                            .getJSONObject(0)
                            .getString("text")
                            .trim()

                        withContext(Dispatchers.Main) {
                            onResult(text)
                        }
                    }
                } else {
                    Log.e("GeminiAPI", "Server returned non-OK status: $responseCode")
                    fallbackToLocal(profile, onResult)
                }
            } catch (e: Exception) {
                Log.e("GeminiAPI", "Error calling Gemini API: ${e.message}", e)
                fallbackToLocal(profile, onResult)
            }
        }
    }

    private suspend fun fallbackToLocal(profile: PlayerProfile, onResult: (String) -> Unit) {
        val quote = profile.genericQuotes.random()
        withContext(Dispatchers.Main) {
            onResult(quote)
        }
    }
}
