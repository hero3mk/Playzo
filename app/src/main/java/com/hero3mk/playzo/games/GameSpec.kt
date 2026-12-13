package com.hero3mk.playzo.games

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.hero3mk.playzo.AppViewModel
import com.hero3mk.playzo.Room
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.stop.StopGame
import com.hero3mk.playzo.games.ttt.TicTacToeGame
import com.hero3mk.playzo.games.c4.ConnectFourGame
import com.hero3mk.playzo.games.basra.BasraGame
import com.hero3mk.playzo.games.rps.RpsGame
import com.hero3mk.playzo.games.hangman.HangmanGame
import com.hero3mk.playzo.games.draw.GuessDrawingGame
import com.hero3mk.playzo.games.ludo.LudoGame
import com.hero3mk.playzo.games.mafia.MafiaGame
import com.hero3mk.playzo.games.memory.MemoryGame
import com.hero3mk.playzo.games.scramble.ScrambleGame
import com.hero3mk.playzo.games.nhie.NhieGame
import com.hero3mk.playzo.games.tod.TodGame
import com.hero3mk.playzo.games.tot.TotGame
import com.hero3mk.playzo.games.trivia.TriviaGame
import com.hero3mk.playzo.games.wyr.WyrGame
import com.hero3mk.playzo.ui.Cyan

enum class GameCategory { Classic, Party, Quiz, Words, Arcade, Drawing, Strategy, Social, Solo }

/**
 * Everything the shell needs to know about a game.
 * Adding a game means a folder under games/ with a PlayzoGame, plus one line in GameRegistry.
 */
data class GameInfo(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val descAr: String,
    val descEn: String,
    val category: GameCategory,
    val minPlayers: Int,
    val maxPlayers: Int,
    val accent: Color = Cyan,
    /** True once the game is really playable. Only these appear in the library. */
    val ready: Boolean = true,
    /** Short rules shown inside the game, in the player's language. */
    val rulesAr: List<String> = emptyList(),
    val rulesEn: List<String> = emptyList()
)

interface PlayzoGame {
    val info: GameInfo

    /** The whole game screen. The shell only calls this when the room's game id matches. */
    @Composable
    fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?)

    /** Practice on this phone, no room. Every playable game has one. */
    @Composable
    fun Solo(t: Txt, onExit: () -> Unit)
}

object GameRegistry {

    /** The one line that registers a game. */
    val games: List<PlayzoGame> = listOf(
        StopGame,
        TicTacToeGame,
        ConnectFourGame,
        RpsGame,
        HangmanGame,
        MemoryGame,
        ScrambleGame,
        WyrGame,
        GuessDrawingGame,
        TriviaGame,
        TodGame,
        NhieGame,
        TotGame,
        LudoGame,
        BasraGame,
        MafiaGame
    )

    /** Never throws: a game that cannot be built must not stop the library from drawing. */
    fun ready(): List<PlayzoGame> = runCatching { games.filter { it.info.ready } }
        .getOrElse { emptyList() }

    fun byId(id: String): PlayzoGame? = runCatching { ready().firstOrNull { it.info.id == id } }
        .getOrNull()

    fun categories(): List<GameCategory> = runCatching {
        GameCategory.values().filter { c -> ready().any { it.info.category == c } }
    }.getOrElse { emptyList() }

    fun byCategory(c: GameCategory): List<PlayzoGame> =
        runCatching { ready().filter { it.info.category == c } }.getOrElse { emptyList() }
}
