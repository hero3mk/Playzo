package com.hero3mk.playzo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hero3mk.playzo.AppViewModel
import com.hero3mk.playzo.Screen
import com.hero3mk.playzo.Tab
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.GameRegistry
import com.hero3mk.playzo.txt
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton

internal fun errorText(t: Txt, code: String?): String? = when (code) {
    null -> null
    "name" -> t.errName
    "code" -> t.errCode
    "notfound" -> t.errNotFound
    "noplayer" -> t.errNoPlayer
    "full" -> t.errFull
    "started" -> if (t.errStarted.isBlank()) t.errFull else t.errStarted
    "kicked" -> t.errKicked
    "playerid" -> t.errPlayerId
    "exists" -> t.errExists
    "offline" -> t.errOffline
    "nonet" -> t.errNoNet
    "pass" -> if (t.errPass.isBlank()) t.errCode else t.errPass
    "auth" -> t.serverOff
    "self" -> t.thisIsYou
    "taken" -> t.nameTaken
    else -> t.errNetwork
}

internal fun problemText(t: Txt, code: String, category: Int): String = when (code) {
    "short" -> t.badShort
    "junk" -> t.badJunk
    "letter" -> t.badLetter
    else -> String.format(t.unknownTmpl, t.catsPlural[category])
}

@Composable
fun PlayzoApp(vm: AppViewModel) {
    val tab by vm.tab.collectAsState()
    val gameId by vm.gameId.collectAsState()
    val screen by vm.screen.collectAsState()
    val room by vm.room.collectAsState()
    val lang by vm.lang.collectAsState()
    val name by vm.name.collectAsState()
    val profile by vm.profile.collectAsState()
    val history by vm.history.collectAsState()
    val accountState by vm.accountState.collectAsState()
    // Every number below is worked out from history here, once, instead of being stored.
    val stats = remember(history) { com.hero3mk.playzo.statsFrom(history) }
    val recent by vm.recent.collectAsState()
    val friends by vm.friends.collectAsState()
    val requests by vm.requests.collectAsState()
    val server by vm.server.collectAsState()
    val invites by vm.invites.collectAsState()
    val savedRoom by vm.savedRoom.collectAsState()
    val error by vm.error.collectAsState()
    val busy by vm.busy.collectAsState()
    val detail by vm.detail.collectAsState()
    val t = txt(lang)
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val dir = if (lang == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
    var solo by rememberSaveable { mutableStateOf<String?>(null) }
    var ranks by rememberSaveable { mutableStateOf(false) }
    // If the last run never got past the splash, do not show it again: go straight in.
    var splash by rememberSaveable {
        mutableStateOf(com.hero3mk.playzo.Prefs.splashOk(appContext))
    }

    // A crash on the last run leads: it is the only evidence we get back from a phone.
    var showCrash by remember { mutableStateOf(com.hero3mk.playzo.Diag.crashes() != null) }
    var safeMode by remember { mutableStateOf(com.hero3mk.playzo.Prefs.safeMode(appContext)) }
    if (showCrash) {
        CrashReportScreen(ar = lang == "ar") { showCrash = false }
        return
    }

    if (splash) {
        SplashScreen { splash = false }
        return
    }

    if (safeMode) {
        // The plainest screen in the app: no cards, no layers, no lists. If this one holds,
        // the app is usable and we know the crash lives in the full Home.
        Box(
            Modifier.fillMaxSize().background(Bg),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PlayzoWordmark(30)
                Spacer(Modifier.height(10.dp))
                Text(
                    if (lang == "ar") "وضع الأمان" else "Safe mode",
                    color = Muted,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(18.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Cyan.a(0.20f))
                        .clickable {
                            com.hero3mk.playzo.Prefs.setSafeMode(appContext, false)
                            safeMode = false
                        }
                        .padding(horizontal = 22.dp, vertical = 12.dp)
                ) {
                    Text(
                        if (lang == "ar") "افتح التطبيق كامل" else "Open the full app",
                        color = Ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        return
    }

    val overlay = when (screen) {
        Screen.Lobby -> "lobby"
        Screen.Game -> "game"
        else -> null
    }
    val route = tab.name + "|" + (gameId ?: "") + "|" + (overlay ?: "") + "|" + (solo ?: "") + "|" + (if (ranks) "ranks" else "")

    BackHandler(enabled = solo != null || ranks || overlay != null || gameId != null || tab != Tab.Home) {
        when {
            solo != null -> solo = null
            ranks -> ranks = false
            overlay != null -> vm.minimize()
            gameId != null -> vm.closeGame()
            tab != Tab.Home -> vm.setTab(Tab.Home)
        }
    }

    val ripple = rememberRipple(color = NeonPurple)

    CompositionLocalProvider(
        LocalLayoutDirection provides dir,
        LocalIndication provides ripple
    ) {
        AuroraBackground {
            val barVisible = overlay == null && gameId == null && solo == null
            val roomNow = room
            LaunchedEffect(roomNow?.kicked) {
                val u = vm.myUid
                // Being removed is not a silent bounce: leave, then say who did it and why.
                if (roomNow != null && u != null && roomNow.kicked.contains(u)) vm.removedByHost()
            }
            var seenRequests by remember { mutableStateOf(requests.size) }
            var banner by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(requests.size) {
                if (requests.size > seenRequests) {
                    banner = if (lang == "ar") "وصلك طلب صداقة جديد" else "You have a new friend request"
                    seenRequests = requests.size
                    kotlinx.coroutines.delay(4200)
                    banner = null
                } else {
                    seenRequests = requests.size
                }
            }
            AnimatedContent(
                targetState = route,
                transitionSpec = {
                    (
                        fadeIn(spring(dampingRatio = 0.9f, stiffness = 700f)) +
                            scaleIn(initialScale = 0.96f, animationSpec = Springs.enter) +
                            slideInHorizontally(animationSpec = spring(dampingRatio = 0.9f, stiffness = 500f)) { full -> full / 16 }
                        ) togetherWith fadeOut(tween(110))
                },
                label = "route",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = if (barVisible) 104.dp else 0.dp)
            ) { key ->
                val parts = key.split("|")
                val kTab = runCatching { Tab.valueOf(parts[0]) }.getOrDefault(Tab.Home)
                val kGame = parts.getOrNull(1)?.ifBlank { null }
                val kOverlay = parts.getOrNull(2)?.ifBlank { null }
                val kSolo = parts.getOrNull(3)?.ifBlank { null }
                val kRanks = parts.getOrNull(4)?.ifBlank { null } == "ranks"
                when {
                    kRanks -> RanksScreen(t, profile, stats, friends, onBack = { ranks = false })
                    kSolo != null -> {
                        val g = GameRegistry.byId(kSolo)
                        if (g == null) Busy() else g.Solo(t) { solo = null }
                    }
                    kOverlay == "lobby" -> {
                        val r = room
                        if (r == null) Busy()
                        else LobbyScreen(
                            t = t,
                            room = r,
                            myUid = vm.myUid,
                            lang = lang,
                            onStart = { vm.startGame(); vm.clearCountdown() },
                            onLeave = vm::leave,
                            onPickGame = vm::setRoomGame,
                            onReady = vm::setReady,
                            onKick = vm::kick,
                            onCountdown = { vm.beginCountdown(3) },
                            onPass = vm::setPass,
                            onSolo = { id ->
                                vm.minimize()
                                solo = id
                            },
                            onUnKick = vm::unKick
                        )
                    }
                    kOverlay == "game" -> {
                        val r = room
                        val game = r?.let { GameRegistry.byId(it.game) }
                        if (r == null || game == null) Busy()
                        else game.Screen(t, vm, r, vm.myUid)
                    }
                    kGame != null -> {
                        val g = GameRegistry.byId(kGame)
                        if (g == null) Busy() else GameDetailScreen(
                            t = t,
                            lang = lang,
                            info = g.info,
                            stat = stats.perGame[kGame],
                            onBack = vm::closeGame,
                            onSolo = { solo = kGame },
                            onCreate = { vm.createRoom(kGame) }
                        )
                    }
                    kTab == Tab.Library -> LibraryScreen(t, lang) { vm.openGame(it) }
                    kTab == Tab.Friends -> FriendsScreen(
                        t = t,
                        profile = profile,
                        pid = vm.myPlayerId,
                        friends = friends,
                        requests = requests,
                        recent = recent,
                        serverError = server,
                        onAdd = vm::addFriend,
                        onLookUp = vm::lookUpPlayer,
                        onRequest = vm::requestFriend,
                        onAccept = vm::acceptFriend,
                        onDecline = vm::declineFriend,
                        onRemove = vm::removeFriend,
                        onBlock = vm::blockFriend,
                        onInvite = vm::sendInvite
                    )
                    kTab == Tab.Profile -> ProfileScreen(
                        t = t,
                        lang = lang,
                        profile = profile,
                        stats = stats,
                        account = accountState,
                        accountEmail = vm.accountEmail,
                        onLinkGoogle = vm::linkGoogle,
                        onAuthProblem = vm::noteAuthOutcome,
                        onSignOut = vm::signOutAccount,
                        pid = vm.myPlayerId,
                        history = history,
                        onUsername = vm::setUsername,
                        onCheckName = vm::checkName,
                        onAvatar = vm::setAvatar,
                        onColor = vm::setColor,
                        onFrame = vm::setFrame,
                        onBanner = vm::setBanner,
                        soundOn = vm.soundOn(),
                        onSound = { vm.toggleSound(it) },
                        onPhoto = vm::setPhoto,
                        onBannerPhoto = vm::setBannerPhoto,
                        onClearPhoto = vm::clearPhoto,
                        onClearBannerPhoto = vm::clearBannerPhoto
                    )
                    else -> HomeScreen(
                        t = t,
                        lang = lang,
                        profile = profile,
                        stats = stats,
                        name = name,
                        busy = busy,
                        error = error,
                        configured = vm.configured,
                        detail = detail,
                        room = room,
                        history = history,
                        onCreate = { vm.createRoom() },
                        onJoin = vm::joinRoom,
                        onSolo = { solo = "stop" },
                        onLibrary = vm::openLibrary,
                        onLang = vm::setLang,
                        onClearError = vm::clearError,
                        onProfile = { vm.setTab(Tab.Profile) },
                        onOpenGame = vm::openGame,
                        onResumeRoom = vm::restoreRoomView,
                        friends = friends,
                        onJoinFriend = { vm.joinInvite(it.room) },
                        onRanks = { ranks = true },
                        savedRoom = savedRoom,
                        onResumeSaved = vm::resumeSavedRoom
                    )
                }
            }
            if (barVisible) {
                Box(Modifier.align(Alignment.BottomCenter)) {
                    PlayzoBottomBar(tab, t, requests.size) { vm.setTab(it) }
                }
            }
            if (invites.isNotEmpty()) {
                val inv = invites.first()
                Box(Modifier.align(Alignment.TopCenter).padding(top = 54.dp, start = 16.dp, end = 16.dp)) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(Cyan.a(0.16f))
                            .border(1.dp, Cyan.a(0.45f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (lang == "ar") "عزومة في روم " + inv.code else "Invite to room " + inv.code,
                                    style = Type.caption,
                                    color = Ink,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (lang == "ar") "من " + (inv.name.ifBlank { inv.from.take(6) }) else "from " + (inv.name.ifBlank { inv.from.take(6) }),
                                    style = Type.caption,
                                    color = Muted
                                )
                            }
                            TextButton(onClick = { vm.dismissInvite(inv.from) }) {
                                Text(if (lang == "ar") "بعدين" else "Later", style = Type.caption, color = Muted)
                            }
                            TextButton(onClick = {
                                vm.dismissInvite(inv.from)
                                vm.joinInvite(inv.code)
                            }) {
                                Text(if (lang == "ar") "ادخل" else "Join", style = Type.caption, color = Cyan, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            banner?.let { msg ->
                // A toast over the header hid the subtitle it was meant to sit beside, so it now
                // floats clear of both the header and the room's pinned controls.
                Box(
                    Modifier.align(Alignment.BottomCenter).padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = when {
                            overlay == "lobby" -> 200.dp
                            barVisible -> 118.dp
                            else -> 24.dp
                        }
                    )
                ) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Mint.a(0.18f))
                            .border(1.dp, Mint.a(0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(msg, style = Type.caption, color = Ink, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (roomNow != null) {
                RoomChatOverlay(
                    room = roomNow,
                    myUid = vm.myUid,
                    ar = lang == "ar",
                    barVisible = barVisible,
                    onSend = vm::sendChat,
                    // In a room the start controls are pinned along the bottom, so the chat chip
                    // is lifted above them and never covers the game list.
                    lift = if (overlay == "lobby") 190.dp else 0.dp
                )
            }
        }
    }
}

@Composable
private fun Busy() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Mint)
    }
}
