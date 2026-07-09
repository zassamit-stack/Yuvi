package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.MainDashboard
import com.example.ui.screens.OfflinePlayScreen
import com.example.ui.screens.OnlinePlayScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.LudoViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        val viewModel: LudoViewModel = viewModel()
        val currentScreen by viewModel.currentScreen.collectAsState()
        val gameState by viewModel.gameState.collectAsState()
        val playerName by viewModel.playerName.collectAsState()
        val selectedColor by viewModel.selectedColor.collectAsState()
        val lobbies by viewModel.lobbies.collectAsState()

        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
          Crossfade(
            targetState = currentScreen,
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding)
          ) { screen ->
            when (screen) {
              "dashboard" -> {
                MainDashboard(
                  playerName = playerName,
                  onNameChange = { viewModel.setPlayerName(it) },
                  selectedColor = selectedColor,
                  onColorSelect = { viewModel.setSelectedColor(it) },
                  onStartLocalGame = { viewModel.startGame(isOnline = false) },
                  onNavigateToLobby = { viewModel.navigateTo("lobby") }
                )
              }
              "lobby" -> {
                LobbyScreen(
                  lobbies = lobbies,
                  onBack = { viewModel.navigateTo("dashboard") },
                  onJoinRoom = { roomCode -> viewModel.startGame(isOnline = true, roomCode = roomCode) },
                  onCreateRoom = { viewModel.startGame(isOnline = true, roomCode = "") }
                )
              }
              "match" -> {
                if (gameState.isOnlineMode) {
                  val validTokenIds = if (gameState.activePlayer?.isAi == false && gameState.hasRolled) {
                    viewModel.getValidTokensForMove(gameState.activePlayer!!, gameState.diceValue)
                  } else {
                    emptyList()
                  }

                  OnlinePlayScreen(
                    gameState = gameState,
                    validTokenIds = validTokenIds,
                    onRollDice = { viewModel.rollDice() },
                    onTokenSelected = { tokenId -> viewModel.selectToken(tokenId) },
                    onBackToDashboard = { viewModel.navigateTo("dashboard") },
                    onToggleMute = { viewModel.toggleMute() },
                    onVolumeChange = { viewModel.setSpeakerVolume(it) },
                    onSendChatMessage = { viewModel.sendUserChatMessage(it) }
                  )
                } else {
                  val validTokenIds = if (gameState.activePlayer?.isAi == false && gameState.hasRolled) {
                    viewModel.getValidTokensForMove(gameState.activePlayer!!, gameState.diceValue)
                  } else {
                    emptyList()
                  }

                  OfflinePlayScreen(
                    gameState = gameState,
                    validTokenIds = validTokenIds,
                    onRollDice = { viewModel.rollDice() },
                    onTokenSelected = { tokenId -> viewModel.selectToken(tokenId) },
                    onBackToDashboard = { viewModel.navigateTo("dashboard") }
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
