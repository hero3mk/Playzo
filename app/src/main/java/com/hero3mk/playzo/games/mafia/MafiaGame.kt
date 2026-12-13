package com.hero3mk.playzo.games.mafia

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.AppViewModel
import com.hero3mk.playzo.Player
import com.hero3mk.playzo.Room
import com.hero3mk.playzo.Sound
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.GameCategory
import com.hero3mk.playzo.games.GameInfo
import com.hero3mk.playzo.games.PlayzoGame
import com.hero3mk.playzo.ui.Bg
import com.hero3mk.playzo.ui.CardBg
import com.hero3mk.playzo.ui.GameResult
import com.hero3mk.playzo.ui.GameShell
import com.hero3mk.playzo.ui.GlassCard
import com.hero3mk.playzo.ui.Ink
import com.hero3mk.playzo.ui.Mint
import com.hero3mk.playzo.ui.Muted
import com.hero3mk.playzo.ui.NeonPurple
import com.hero3mk.playzo.ui.Rose
import com.hero3mk.playzo.ui.SectionHeader
import com.hero3mk.playzo.ui.Type
import com.hero3mk.playzo.ui.WaitLine
import kotlin.random.Random

/** Mafia: secret roles, a night kill, a day of arguing, a vote. Host runs the phases. */
object MafiaGame : PlayzoGame {

    override val info = GameInfo(
        id = "mafia",
        nameAr = "مافيا",
        nameEn = "Mafia",
        descAr = "من ٥ لـ ٨ لاعبين، أدوار سرية، ليل ونهار وتصويت. صاحب الروم هو اللي بيمشي المراحل.",
        descEn = "Five to eight players, secret roles, night, day and a vote. The host runs the phases.",
        category = GameCategory.Social,
        minPlayers = MafiaLogic.MIN,
        maxPlayers = MafiaLogic.MAX,
        accent = Rose,
        rulesAr = listOf(
            "٥ لـ ٨ لاعبين. الأدوار: مافيا، دكتور، محقق (من ٦ لاعبين)، والبقية مواطنين.",
            "بالليل: المافيا تختار ضحية، الدكتور يختار واحد ينقذه، المحقق يفحص واحد.",
            "لو الدكتور أنقذ نفس الشخص اللي المافيا اختارته، محدش بيموت.",
            "بالنهار: الكل يتكلم ويشك، وبعدها تصويت. اللي بياخد أكتر أصوات بيخرج.",
            "التعادل في التصويت معناه محدش بيخرج.",
            "المافيا تكسب لما عددها يساوي أو يزيد عن الباقيين، والمدينة تكسب لما تخرج كل المافيا.",
            "صاحب الروم بيحرّك المراحل: ليل، نهار، تصويت، النتيجة."
        ),
        rulesEn = listOf(
            "Five to eight players. Roles: mafia, doctor, detective (from six players), and citizens.",
            "At night the mafia picks a victim, the doctor picks someone to save, the detective checks one player.",
            "If the doctor saved the same player the mafia picked, nobody dies.",
            "By day everyone argues, then votes. The player with the most votes is out.",
            "A tied vote removes nobody.",
            "The mafia win when they are at least as many as the rest; the town wins when every mafia is out.",
            "The host moves the phases: night, day, vote, result."
        )
    )

    private fun dead(room: Room): Set<Int> =
        (room.meta["dead"] ?: "").split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()

    private fun seedOf(room: Room): Int = room.meta["seed"]?.toIntOrNull() ?: room.code.hashCode()

    @Composable
    override fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?) {
        val ar = t.isAr
        val players = room.ordered()
        val n = players.size
        val mySeat = players.indexOfFirst { it.uid == myUid }
        val seed = seedOf(room)
        val roles = MafiaLogic.roles(seed, n)
        val myRole = roles.getOrNull(mySeat) ?: MafiaLogic.Role.Citizen
        val out = dead(room)
        val aliveSeats = MafiaLogic.alive(n, out)
        val me = room.player(myUid)
        val isHost = room.host == myUid
        val phase = room.phase
        val myNight = me?.get("night")?.toIntOrNull()
        val myVote = me?.get("vote")?.toIntOrNull()
        val mafiaSeats = roles.indices.filter { roles[it] == MafiaLogic.Role.Mafia }
        val doctorSeat = roles.indexOf(MafiaLogic.Role.Doctor)
        val detectiveSeat = roles.indexOf(MafiaLogic.Role.Detective)

        // Picks belong to one phase only: clear my own when the phase moves on.
        LaunchedEffect(phase) {
            if (phase != "night" && (me?.get("night") ?: "").isNotEmpty()) vm.setMyField("night", "")
            if (phase != "vote" && (me?.get("vote") ?: "").isNotEmpty()) vm.setMyField("vote", "")
        }

        fun nameOf(seat: Int?): String = players.getOrNull(seat ?: -1)?.name ?: "?"

        fun resolveNight() {
            val picks = HashMap<Int, Int>()
            mafiaSeats.forEach { s -> players.getOrNull(s)?.get("night")?.toIntOrNull()?.let { picks[s] = it } }
            val victim = MafiaLogic.nightTarget(picks, mafiaSeats)
            val save = players.getOrNull(doctorSeat)?.get("night")?.toIntOrNull()
            val gone = if (MafiaLogic.saved(victim, save)) null else victim
            val newDead = (out + listOfNotNull(gone)).joinToString(",")
            val updates = HashMap<String, Any?>()
            updates["dead"] = newDead
            updates["lastNight"] = if (gone == null) "saved" else gone.toString()
            val winner = MafiaLogic.winner(seed, n, newDead.split(",").mapNotNull { it.toIntOrNull() }.toSet())
            updates["phase"] = if (winner != 0) "result" else "day"
            if (winner != 0) updates["winner"] = winner.toString()
            vm.setMetaMap(updates)
            Sound.join()
        }

        fun resolveVote() {
            val votes = HashMap<Int, Int>()
            aliveSeats.forEach { s -> players.getOrNull(s)?.get("vote")?.toIntOrNull()?.let { votes[s] = it } }
            val gone = MafiaLogic.voteOut(votes, aliveSeats)
            val newDead = (out + listOfNotNull(gone)).joinToString(",")
            val winner = MafiaLogic.winner(seed, n, newDead.split(",").mapNotNull { it.toIntOrNull() }.toSet())
            val updates = HashMap<String, Any?>()
            updates["dead"] = newDead
            updates["lastVote"] = if (gone == null) "tie" else gone.toString()
            updates["phase"] = if (winner != 0) "result" else "night"
            if (winner != 0) updates["winner"] = winner.toString()
            vm.setMetaMap(updates)
            Sound.tap()
        }

        GameShell(
            title = if (ar) "مافيا" else "Mafia",
            subtitle = when (phase) {
                "night" -> if (ar) "ليل — المافيا بتختار" else "Night — the mafia choose"
                "day" -> if (ar) "نهار — اتكلموا وشكّوا" else "Day — talk and accuse"
                "vote" -> if (ar) "تصويت" else "Voting"
                "result" -> if (ar) "خلصت" else "Game over"
                else -> if (ar) "استنى صاحب الروم" else "Waiting for the host"
            },
            onExit = vm::leave,
            accent = Rose,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            // Your own role, and only your own role.
            GlassCard(Modifier.fillMaxWidth(), tint = if (myRole == MafiaLogic.Role.Mafia) Rose.copy(alpha = 0.16f) else NeonPurple.copy(alpha = 0.12f)) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        if (ar) "دورك" else "Your role",
                        style = Type.section,
                        color = Muted
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (ar) MafiaLogic.roleNameAr(myRole) else MafiaLogic.roleNameEn(myRole),
                        style = Type.hero,
                        color = if (myRole == MafiaLogic.Role.Mafia) Rose else Ink
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (ar) MafiaLogic.roleGoalAr(myRole) else MafiaLogic.roleGoalEn(myRole),
                        style = Type.body,
                        color = Muted
                    )
                    if (myRole == MafiaLogic.Role.Mafia) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            (if (ar) "معاك: " else "With you: ") + mafiaSeats.filter { it != mySeat }
                                .joinToString(", ") { nameOf(it) },
                            style = Type.caption,
                            color = Rose
                        )
                    }
                    if (mySeat in out) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (ar) "إنت خارج اللعبة، بس تقدر تتابع" else "You are out, but you can watch",
                            style = Type.caption,
                            color = Muted
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            SectionHeader(if (ar) "اللاعبين" else "PLAYERS", accent = NeonPurple)
            Spacer(Modifier.height(8.dp))
            players.forEachIndexed { seat, p ->
                val gone = seat in out
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        p.name + if (seat == mySeat) (if (ar) " · إنت" else " · you") else "",
                        style = Type.body,
                        color = if (gone) Muted else Ink,
                        fontWeight = if (seat == mySeat) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                    if (gone) {
                        Text(if (ar) "خرج" else "out", style = Type.caption, color = Rose)
                    } else {
                        val marked = when (phase) {
                            "night" -> players.getOrNull(seat)?.get("night").orEmpty().isNotEmpty()
                            "vote" -> players.getOrNull(seat)?.get("vote").orEmpty().isNotEmpty()
                            else -> false
                        }
                        Text(
                            when {
                                seat == doctorSeat && phase == "night" -> if (ar) "دكتور" else "doctor"
                                seat == detectiveSeat && phase == "night" -> if (ar) "محقق" else "detective"
                                seat in mafiaSeats && myRole == MafiaLogic.Role.Mafia -> if (ar) "مافيا" else "mafia"
                                marked -> "✓"
                                else -> ""
                            },
                            style = Type.caption,
                            color = if (marked) Mint else Muted
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (phase == "result") {
                val w = room.meta["winner"]?.toIntOrNull() ?: 0
                GameResult(
                    title = if (w == 1) (if (ar) "المافيا كسبت" else "The mafia win")
                    else (if (ar) "المدينة كسبت" else "The town wins"),
                    detail = roles.indices.joinToString("  ·  ") { s ->
                        "${players.getOrNull(s)?.name ?: "?"}: " +
                            (if (ar) MafiaLogic.roleNameAr(roles[s]) else MafiaLogic.roleNameEn(roles[s]))
                    },
                    accent = if (w == 1) Rose else Mint,
                    won = (w == 1 && myRole == MafiaLogic.Role.Mafia) || (w == 2 && myRole != MafiaLogic.Role.Mafia),
                    canRematch = isHost,
                    onRematch = vm::backToLobby,
                    onExit = vm::leave,
                    ar = ar,
                    style = "confetti"
                )
            } else {
                when (phase) {
                    "night" -> {
                        val canAct = mySeat in aliveSeats && when (myRole) {
                            MafiaLogic.Role.Mafia -> true
                            MafiaLogic.Role.Doctor -> true
                            MafiaLogic.Role.Detective -> true
                            MafiaLogic.Role.Citizen -> false
                        }
                        if (canAct) {
                            SectionHeader(
                                when (myRole) {
                                    MafiaLogic.Role.Mafia -> if (ar) "اختار ضحيتك" else "Pick your victim"
                                    MafiaLogic.Role.Doctor -> if (ar) "اختار مين تنقذه" else "Pick who to save"
                                    else -> if (ar) "اختار مين تفحصه" else "Pick who to check"
                                },
                                accent = Rose
                            )
                            Spacer(Modifier.height(8.dp))
                            val options = aliveSeats.filter { s ->
                                s != mySeat && !(myRole == MafiaLogic.Role.Mafia && s in mafiaSeats)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                options.forEach { seat ->
                                    PickRow(
                                        label = nameOf(seat),
                                        selected = myNight == seat,
                                        accent = if (myRole == MafiaLogic.Role.Mafia) Rose else NeonPurple
                                    ) {
                                        vm.setMyField("night", seat.toString())
                                        if (myRole == MafiaLogic.Role.Detective) vm.setMyField("check", seat.toString())
                                        Sound.tap()
                                    }
                                }
                            }
                            if (myNight != null) {
                                WaitLine(if (ar) "اختيارك وصل. استنى الصبح." else "Your pick is in. Wait for the morning.")
                            }
                        } else {
                            WaitLine(if (ar) "إنت مواطن، استنى الصبح" else "You are a citizen, wait for the morning")
                        }
                        // The detective sees the last check privately, worked out on this phone.
                        if (myRole == MafiaLogic.Role.Detective && mySeat in aliveSeats) {
                            val last = me?.get("check")?.toIntOrNull()
                            if (last != null) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    (if (ar) "آخر تحقيق: " else "Last check: ") + nameOf(last) + " — " +
                                        if (MafiaLogic.isMafia(seed, n, last)) {
                                            if (ar) "مافيا" else "mafia"
                                        } else {
                                            if (ar) "مش مافيا" else "not mafia"
                                        },
                                    style = Type.caption,
                                    color = Rose
                                )
                            }
                        }
                        if (isHost) {
                            Spacer(Modifier.height(14.dp))
                            HostButton(if (ar) "خلّص الليل" else "End the night", Rose) { resolveNight() }
                        }
                    }
                    "day" -> {
                        val last = room.meta["lastNight"]
                        Text(
                            when (last) {
                                null, "" -> if (ar) "الليلة عدت" else "The night passed"
                                "saved" -> if (ar) "الدكتور أنقذ الضحية، محدش مات" else "The doctor saved the victim, nobody died"
                                else -> (if (ar) "اللي خرج بالليل: " else "Killed in the night: ") + nameOf(last.toIntOrNull())
                            },
                            style = Type.body,
                            color = Ink
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (ar) "اتكلموا في الروم شات، وبعدها صاحب الروم يفتح التصويت."
                            else "Talk it out in the room chat, then the host opens the vote.",
                            style = Type.caption,
                            color = Muted
                        )
                        if (isHost) {
                            Spacer(Modifier.height(14.dp))
                            HostButton(if (ar) "افتح التصويت" else "Open the vote", NeonPurple) {
                                vm.setMeta("phase", "vote")
                            }
                        }
                    }
                    "vote" -> {
                        if (mySeat in aliveSeats) {
                            SectionHeader(if (ar) "صوّت لمين يخرج" else "Vote someone out", accent = Rose)
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                aliveSeats.filter { it != mySeat }.forEach { seat ->
                                    PickRow(
                                        label = nameOf(seat),
                                        selected = myVote == seat,
                                        accent = Rose
                                    ) {
                                        vm.setMyField("vote", seat.toString())
                                        Sound.tap()
                                    }
                                }
                            }
                        } else {
                            WaitLine(if (ar) "إنت خارج، بتتفرج" else "You are out, watching")
                        }
                        if (isHost) {
                            Spacer(Modifier.height(14.dp))
                            HostButton(if (ar) "اكشف التصويت" else "Reveal the vote", Rose) { resolveVote() }
                        }
                    }
                    else -> WaitLine(if (ar) "استنى صاحب الروم يبدأ" else "Waiting for the host to start")
                }
            }
        }
    }

    /** Practice alone is a rules walkthrough: the real game needs a table. */
    @Composable
    override fun Solo(t: Txt, onExit: () -> Unit) {
        val ar = t.isAr
        var players by remember { mutableStateOf(6) }
        var seed by remember { mutableStateOf(Random.nextInt()) }
        val roles = MafiaLogic.roles(seed, players)
        GameShell(
            title = if (ar) "مافيا" else "Mafia",
            subtitle = if (ar) "تدريب على الأدوار" else "Role practice",
            onExit = onExit,
            accent = Rose,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            Text(
                if (ar) "المافيا لعبة طاولة. هنا تقدر تشوف توزيع الأدوار لحفلة من ٥ لـ ٨، وتروح تعمل روم."
                else "Mafia is a table game. Here you can see a role deal for five to eight players, then go open a room.",
                style = Type.body,
                color = Muted
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 6, 7, 8).forEach { k ->
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (players == k) Rose.copy(alpha = 0.24f) else CardBg.copy(alpha = 0.45f))
                            .clickable { players = k; seed = Random.nextInt() }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$k", style = Type.caption, color = if (players == k) Ink else Muted, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            roles.forEachIndexed { seat, r ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        (if (ar) "لاعب " else "Player ") + (seat + 1),
                        style = Type.body,
                        color = Ink,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        if (ar) MafiaLogic.roleNameAr(r) else MafiaLogic.roleNameEn(r),
                        style = Type.caption,
                        color = if (r == MafiaLogic.Role.Mafia) Rose else NeonPurple
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            HostButton(if (ar) "توزيع تاني" else "Deal again", Rose) { seed = Random.nextInt() }
        }
    }
}

@Composable
private fun PickRow(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.24f) else CardBg.copy(alpha = 0.55f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = Type.body, color = Ink, modifier = Modifier.weight(1f))
            if (selected) Text("✓", color = accent, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun HostButton(label: String, accent: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(50.dp),
        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Bg)
    ) { Text(label, fontSize = 15.sp, fontWeight = FontWeight.Black) }
}
