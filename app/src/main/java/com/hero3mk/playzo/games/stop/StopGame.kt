package com.hero3mk.playzo.games.stop

import androidx.compose.runtime.Composable
import com.hero3mk.playzo.AppViewModel
import com.hero3mk.playzo.Room
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.GameCategory
import com.hero3mk.playzo.games.GameInfo
import com.hero3mk.playzo.games.PlayzoGame
import com.hero3mk.playzo.ui.Cyan
import com.hero3mk.playzo.ui.SoloScreen
import com.hero3mk.playzo.ui.StopScreen

/**
 * اسم حيوان نبات. Rules in StopLogic, word lists in Words, screen as shipped since 0.1.1.
 */
object StopGame : PlayzoGame {

    override val info = GameInfo(
        id = "stop",
        nameAr = "اسم حيوان نبات",
        nameEn = "Name, Animal, Plant",
        descAr = "حرف عشوائي و٦٠ ثانية. كل إجابة متكررة بتاخد نص الدرجة.",
        descEn = "One random letter, 60 seconds. A repeated answer scores half.",
        category = GameCategory.Words,
        minPlayers = 2,
        maxPlayers = 4,
        accent = Cyan
    )

    @Composable
    override fun Solo(t: Txt, onExit: () -> Unit) {
        SoloScreen(t, onExit)
    }

    @Composable
    override fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?) {
        StopScreen(
            t = t,
            room = room,
            myUid = myUid,
            onSubmit = vm::submit,
            onFinish = vm::finishRound,
            onNext = vm::nextRound,
            onAgain = vm::backToLobby,
            onLeave = vm::leave
        )
    }
}
