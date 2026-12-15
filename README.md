# Playzo

An Android party-games app for playing with friends: pass a four-letter room code around, or
play the same game alone against the phone. Arabic and English.

## Games

One game is visible in the app today: **Ludo**. Sixteen games are built and kept in the repo but
listed in `GameRegistry.hidden`, and each comes back as it is rebuilt to the same standard. The
full list, and how to bring one back, is in [GAMES.md](GAMES.md).

## What a user can do

- Sign in with Google, or play anonymously. A profile carries a name, a player ID, an avatar and
  an optional photo; the numbers (matches, wins, points) are derived from matches, never typed.
- Add friends by name or player ID, accept or refuse requests, and block someone.
- Create a room with a four-letter code, optionally locked with a password, and pick a game.
  Seats are claimed one at a time, and the host starts the match and moves the room between
  phases. Players who leave hand the host on to the next seated player.
- See a leaderboard built from matches that were actually finished, filtered by game.
- Play a game solo against the phone, with the same rules as the room version.

## Stack

- Kotlin, Jetpack Compose (Material 3), single-activity app.
- Firebase Realtime Database for everything shared, Firebase Auth for accounts.
- Firebase Spark plan: no billing account, no server of our own, no file storage and no Cloud
  Functions. The app cannot produce a bill.

## Build and run

Requirements: JDK 17 and the Android SDK. The Gradle wrapper is not committed; use a local
Gradle 8.x with the Android Gradle Plugin version in `build.gradle.kts`.

```
gradle assembleDebug        # debug APK
gradle testDebugUnitTest    # the unit tests, which include the database-rules tests
gradle assembleRelease      # unsigned release build
```

The Firebase configuration is read from `firebase.properties` at the repo root (four values:
API key, app ID, project ID, database URL). They are not secrets: they ship inside every APK,
and the safety comes from the database rules. CI can override them with repository variables or
secrets of the same names.

Every push to `main` runs the tests and builds a signed APK in GitHub Actions; the build number
lives in `version.properties` and the APK is published on the
[Releases](https://github.com/hero3mk/Playzo/releases) page.

## Firebase rules

`firebase-rules.json` is the source of truth. There is no server, so the rules are the only
authority the app has. They are **pasted into the Firebase console by hand** (Realtime Database
→ Rules → Publish) after any change; nothing deploys them automatically. `FIREBASE.md` explains
the data layout and what each rule is for, and `app/src/test/.../RulesFileTest.kt` pins the
guarantees the app depends on, so a rule that is widened by accident fails the test suite.

## Project layout

```
app/src/main/java/com/hero3mk/playzo/
  MainActivity.kt        entry point
  AppViewModel.kt        screen state, room state, name, language
  Models.kt              Room / Player
  RoomStore.kt           every write to the database, plus diagnostics
  AccountStore.kt        profiles, player IDs, friends, requests
  Stats.kt               matches, wins, points, leaderboard rows
  Txt.kt                 every string in the app, Arabic and English
  games/
    GameSpec.kt          GameInfo / PlayzoGame / GameRegistry
    ludo/                Ludo: logic, art, chrome
    stop/ …              the other games, hidden for now
  ui/                    screens, theme, shared chrome
app/src/test/            unit tests, including the rules tests and the screenshot renders
docs/                    design handoff documents
firebase-rules.json      the database rules
firebase.properties      the Firebase client configuration
```

Adding a game is one directory plus one line in `GameRegistry`; the library reads from the
registry, so a registered game appears on its own.

## Known limits

- **No server.** Everything a client can write is checked by rules, not by trusted code. The
  rules pin the shape and the ownership of a write; they cannot make a client honest about a
  number it is allowed to compute. Two places remain weaker than the rest, and both are
  documented in `FIREBASE.md`: the public profile summary (xp, matches, wins, points) is written
  by the player's own phone, so it can be inflated, and closing that needs a backend.
- **The die.** The roll lives in the room, not in the rolling player's node, and the rules allow
  exactly one die per move, only forward. That stops a re-roll. It does not stop a modified
  client from reporting a face it did not get, which a server would be needed to prove.
- **Room passwords** are checked by the client against a value in the room, so a password keeps
  a friend out of a room; it is not a security boundary against a modified client.
- **Photos** are stored as strings inside the database, compressed by the app, because the Spark
  plan has no file storage. They are small and they count against the room's data size.
