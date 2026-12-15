# Firebase for Playzo

The project exists: **playzo-a18f0**, Spark plan (no cost, no card).
Realtime Database: `https://playzo-a18f0-default-rtdb.europe-west1.firebasedatabase.app` (Belgium, europe-west1).
Anonymous sign-in is enabled. Rules are published from `firebase-rules.json`.

The four values live in `firebase.properties` at the repo root. They are not secrets: they ship
inside every APK, and the safety comes from the database rules.

CI can override them with repository variables or secrets of the same names
(`FB_API_KEY`, `FB_APP_ID`, `FB_PROJECT_ID`, `FB_DB_URL`).

## Rules

`firebase-rules.json` is the source of truth. Paste it into the Realtime Database Rules tab and
Publish after any change.

What the rules allow, in short:

- Rooms: anyone signed in can read a room; a player writes only their own seat and their own
  answers; only the host moves the room between phases or writes scores.
- Profiles: a player writes only their own profile, anyone signed in can read one.
- `usernames/<name>` and `pids/<PZ-XXXX>`: a claim can be created only when it is free, so two
  phones cannot take the same name or the same player id.
- Presence: a player writes only their own.
- Friends: a player owns their own friend list, and the other side can add itself only while a
  matching friend request exists (that is how accepting works). Requests can be written by the
  sender or removed by the receiver.
- Blocked: a player writes only their own block list.
- History: write-once per match, so a match cannot be counted twice, and it is the only place a
  result lives. A row is accepted only when the room it names has finished and the writer held a
  seat in it; the room code itself never appears in the row. XP, wins, matches, points and the per-game record are worked out from it by the
  app (`Stats.kt`, `statsFrom`), never stored, so there is no total a player can write.
- Profiles: identity only. The rules refuse `xp`, `wins`, `matches`, `points` and `perGame` on the
  profile node and on each of those keys, so a profile write that carries one is rejected whole.

## What is stored where

| Path | What |
| --- | --- |
| `rooms/<code>` | live room: meta, players, seats, answers, marks, logs, die |
| `profiles/<uid>` | name, player id, avatar, frame, banner, photos. Identity only: no earned numbers |
| `usernames/<lowercase name>` | uid that owns the name |
| `pids/<PZ-XXXX>` | uid that owns the player id |
| `presence/<uid>` | online flag, cleared on disconnect |
| `friends/<uid>/<other>` | friend edges, with `since` |
| `requests/<uid>/<from>` | incoming friend requests |
| `outgoing/<uid>/<to>` | requests this player sent |
| `blocked/<uid>/<other>` | blocked players |
| `history/<uid>/<key>` | one finished match, written once; every number in the app is worked out from it |
| `historyCodes/<uid>/<key>` | the room code behind that row, readable only by its owner |
| `summary/<uid>` | the four numbers other players may see, written by that player |

## What the rules enforce (and what they cannot)

The rules in `firebase-rules.json` are the only server-side authority this project has, since
there is no paid backend. What they refuse, today:

- **Reading a room you are not in.** A room is readable by its own players. A stranger can read
  it only while it is still joinable (the room is not in play and has fewer than four players),
  which is what the join screen needs and nothing more.
- **Taking a seat.** A seat is claimed through a transaction on `rooms/<code>/seats/<n>`: the
  write succeeds only when the seat is free or already yours, so two players joining in the same
  moment cannot both land in it. The player node's `seat` must then match that claim, and a seat
  can never be changed once written.
- **Editing or deleting a move log.** `players/<uid>/ludo` and `players/<uid>/basra` only ever
  grow: the new value must begin with the old one. They can be cleared only when the room is
  back in the lobby, which is when a rematch clears them.
- **Writing another player's node.** `players/<uid>` is writable only by `auth.uid == uid`.
- **Writing your own XP or wins.** There is nothing to write: the profile refuses `xp`, `wins`,
  `matches`, `points` and `perGame` outright, and every number the app shows is computed from
  `history` by the same function on every phone. A history row must look like a real match
  (`game`, `points`, `place` 1..4, `at`), and a second write to the same match is refused.
- **Reading someone else's history.** A history node is readable by its owner and by the people on
  that user's friend list, and by nobody else. The row carries no room code: the code is kept in
  `historyCodes/<uid>/<key>`, readable only by its owner, where the rules use it to check the room
  before accepting the row. The row's key is a SHA-256 of the uid and the code, so replaying the
  same finished room lands on the same path. That is deduplication, not secrecy: a four letter
  code is a small space and the hash could be brute-forced.
- **The public summary.** `summary/<uid>` holds xp, matches, wins and points, is readable by any
  signed-in player and written only by its owner, and the rules check its shape only. It is
  written by the player's own phone, so it can be inflated. Closing that needs a server.
- **Writing the room's meta.** Only the host, and only in two cases: creating it, where the
  writer names themselves the host, and every later write, where the stored host is the writer.
  Nobody else can write it, not even another player in the room. A room whose host left without
  leaving the room therefore stays frozen where it was: the others can still read it and leave
  it, but nobody can move its phase. Leaving hands the host to the lowest seated player still in
  the room in the same write, and that is the supported way out.
- **The die.** The roll lives in the room, at `rooms/<code>/die`, not in the rolling player's
  own node: `{v, seat, n}` where `n` is the move the roll belongs to. Only the player holding the
  seat the node names may write it, the face must be 1..6, and it can only be written while the
  room is in play.
  One die per move, and only forward: a write is accepted only when there is no die yet or the
  stored one is for the move before, so `n` must be exactly the previous `n` plus one. That is
  what stops a re-roll, which was the one part of the roll a client could steer: roll, read the
  face, throw the die away, roll again until it likes the number. A player cannot delete the die
  at all; only the host can, and that is the recovery for a roll that was written by someone who
  then left, plus the reset between matches. The app also refuses a write locally through a
  transaction, so a second tap cannot even try. The board reads the room's die and ignores it
  unless it names the seat to play and the move being played.
- **The face itself.** It is drawn on the phone that rolls, from a `SecureRandom` source
  (`Dice.kt`), flat over 1..6, with no weighting by seat, turn, score or match state. That keeps
  the app fair; it does not make the roll tamper-proof, because the phone that rolls still chooses
  the number and writes it. A modified client can send 6 every time, and no rule can tell.

What the rules cannot do, and this is stated rather than hidden: they cannot re-run the Ludo
rules, so they cannot prove a move was legal, that it was the right seat's turn, or that a die
roll is honest: the room can hold one roll per move and refuse everyone else's writes, but the
number itself is chosen by the phone that rolls, so a player who lies about the face cannot be
caught by the rules. What the rules do stop is a roll being rewritten after the fact, by another
player, or reused on a later turn. A player can write a well-formed but illegal entry into their own log. What the
app does about that is on the client: every phone replays the log through the same engine, which
drops any entry that is out of turn, a pass when a move exists, an illegal move, a roll outside
1..6, and anything after a win. The entry is still visible to everyone in the log, so cheating is
detectable, not impossible. Closing that gap needs a server, which needs a paid plan, which the
project does not take.
