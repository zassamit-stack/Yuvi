package com.example.model

enum class PlayerColor(val displayName: String) {
    RED("Red"),
    GREEN("Green"),
    YELLOW("Yellow"),
    BLUE("Blue")
}

data class Coordinate(val row: Int, val col: Int)

data class LudoToken(
    val id: Int, // 0..3
    val color: PlayerColor,
    val position: Int = 0 // 0 = Yard, 1..51 = Common Track, 52..56 = Home Path, 57 = Home Goal
) {
    val isInYard: Boolean get() = position == 0
    val isHome: Boolean get() = position == 57
    val isInHomePath: Boolean get() = position in 52..56
    val isOnCommonTrack: Boolean get() = position in 1..51
}

data class Player(
    val color: PlayerColor,
    val name: String,
    val isAi: Boolean = false,
    val isOnline: Boolean = false,
    val tokens: List<LudoToken> = List(4) { LudoToken(it, color) },
    val guestId: String = "",
    val isHost: Boolean = false,
    val isActive: Boolean = true
) {
    val hasWon: Boolean get() = tokens.all { it.isHome }
}

data class ChatMessage(
    val sender: String,
    val message: String,
    val timestamp: String,
    val isSystem: Boolean = false,
    val isVoiceTranscript: Boolean = false
)

data class GameState(
    val players: List<Player> = emptyList(),
    val activePlayerIndex: Int = 0,
    val diceValue: Int = 0,
    val hasRolled: Boolean = false,
    val selectedTokenId: Int? = null,
    val winningPlayers: List<PlayerColor> = emptyList(),
    val isGameOver: Boolean = false,
    val gameLogs: List<String> = emptyList(),
    val isOnlineMode: Boolean = false,
    val roomCode: String = "",
    val isVoiceChatConnected: Boolean = false,
    val isMuted: Boolean = false,
    val speakerVolume: Float = 1.0f,
    val activeSpeakers: Set<PlayerColor> = emptySet(),
    val chatMessages: List<ChatMessage> = emptyList(),
    val connectionLatencyMs: Int = 45,
    val isConnecting: Boolean = false,
    val isRoomStarted: Boolean = false,
    val isCurrentUserHost: Boolean = false
) {
    val activePlayer: Player? get() = players.getOrNull(activePlayerIndex)
}

object LudoBoardLayout {
    // Clockwise path around the Ludo board (52 cells)
    val COMMON_TRACK = listOf(
        // Left arm going right
        Coordinate(6, 0), Coordinate(6, 1), Coordinate(6, 2), Coordinate(6, 3), Coordinate(6, 4), Coordinate(6, 5),
        // Top arm going up
        Coordinate(5, 6), Coordinate(4, 6), Coordinate(3, 6), Coordinate(2, 6), Coordinate(1, 6), Coordinate(0, 6),
        // Top arm cross
        Coordinate(0, 7),
        // Top arm going down
        Coordinate(0, 8), Coordinate(1, 8), Coordinate(2, 8), Coordinate(3, 8), Coordinate(4, 8), Coordinate(5, 8),
        // Right arm going right
        Coordinate(6, 9), Coordinate(6, 10), Coordinate(6, 11), Coordinate(6, 12), Coordinate(6, 13), Coordinate(6, 14),
        // Right arm cross
        Coordinate(7, 14),
        // Right arm going left
        Coordinate(8, 14), Coordinate(8, 13), Coordinate(8, 12), Coordinate(8, 11), Coordinate(8, 10), Coordinate(8, 9),
        // Bottom arm going down
        Coordinate(9, 8), Coordinate(10, 8), Coordinate(11, 8), Coordinate(12, 8), Coordinate(13, 8), Coordinate(14, 8),
        // Bottom arm cross
        Coordinate(14, 7),
        // Bottom arm going up
        Coordinate(14, 6), Coordinate(13, 6), Coordinate(12, 6), Coordinate(11, 6), Coordinate(10, 6), Coordinate(9, 6),
        // Left arm going left
        Coordinate(8, 5), Coordinate(8, 4), Coordinate(8, 3), Coordinate(8, 2), Coordinate(8, 1), Coordinate(8, 0),
        // Left arm cross
        Coordinate(7, 0)
    )

    // Safe cells indices on the COMMON_TRACK
    val SAFE_CELL_INDICES = setOf(
        1,  // Red start (6, 1)
        14, // Green start (1, 8)
        27, // Yellow start (8, 13)
        40, // Blue start (13, 6)
        9,  // Top arm safe star (2, 6)
        22, // Right arm safe star (6, 12)
        35, // Bottom arm safe star (12, 8)
        48  // Left arm safe star (8, 2)
    )

    fun getStartIndex(color: PlayerColor): Int = when (color) {
        PlayerColor.RED -> 1    // (6, 1)
        PlayerColor.GREEN -> 14  // (1, 8)
        PlayerColor.YELLOW -> 27 // (8, 13)
        PlayerColor.BLUE -> 40   // (13, 6)
    }

    fun getHomeEntryIndex(color: PlayerColor): Int = when (color) {
        PlayerColor.RED -> 50
        PlayerColor.GREEN -> 11
        PlayerColor.YELLOW -> 24
        PlayerColor.BLUE -> 37
    }

    fun getYardCoordinates(color: PlayerColor): List<Coordinate> = when (color) {
        PlayerColor.RED -> listOf(
            Coordinate(2, 2), Coordinate(2, 3), Coordinate(3, 2), Coordinate(3, 3)
        )
        PlayerColor.GREEN -> listOf(
            Coordinate(2, 11), Coordinate(2, 12), Coordinate(3, 11), Coordinate(3, 12)
        )
        PlayerColor.YELLOW -> listOf(
            Coordinate(11, 11), Coordinate(11, 12), Coordinate(12, 11), Coordinate(12, 12)
        )
        PlayerColor.BLUE -> listOf(
            Coordinate(11, 2), Coordinate(11, 3), Coordinate(12, 2), Coordinate(12, 3)
        )
    }

    fun getHomePathCoordinates(color: PlayerColor): List<Coordinate> = when (color) {
        PlayerColor.GREEN -> listOf(
            Coordinate(1, 7), Coordinate(2, 7), Coordinate(3, 7), Coordinate(4, 7), Coordinate(5, 7)
        )
        PlayerColor.YELLOW -> listOf(
            Coordinate(7, 13), Coordinate(7, 12), Coordinate(7, 11), Coordinate(7, 10), Coordinate(7, 9)
        )
        PlayerColor.BLUE -> listOf(
            Coordinate(13, 7), Coordinate(12, 7), Coordinate(11, 7), Coordinate(10, 7), Coordinate(9, 7)
        )
        PlayerColor.RED -> listOf(
            Coordinate(7, 1), Coordinate(7, 2), Coordinate(7, 3), Coordinate(7, 4), Coordinate(7, 5)
        )
    }

    fun getHomeCoordinate(color: PlayerColor): Coordinate = when (color) {
        PlayerColor.GREEN -> Coordinate(6, 7)
        PlayerColor.YELLOW -> Coordinate(7, 8)
        PlayerColor.BLUE -> Coordinate(8, 7)
        PlayerColor.RED -> Coordinate(7, 6)
    }

    fun getTokenCoordinate(color: PlayerColor, tokenId: Int, position: Int): Coordinate {
        if (position == 0) {
            return getYardCoordinates(color)[tokenId]
        }
        if (position == 57) {
            return getHomeCoordinate(color)
        }
        if (position >= 52) {
            return getHomePathCoordinates(color)[position - 52]
        }
        // Otherwise on the track
        val trackIndex = (getStartIndex(color) + (position - 1)) % 52
        return COMMON_TRACK[trackIndex]
    }

    fun isSafeCoordinate(coordinate: Coordinate): Boolean {
        // Find if this coordinate matches any safe cells
        val idx = COMMON_TRACK.indexOf(coordinate)
        return idx != -1 && SAFE_CELL_INDICES.contains(idx)
    }
}
