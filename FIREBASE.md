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
- History: write-once per match, so a match cannot be counted twice.

## What is stored where

| Path | What |
| --- | --- |
| `rooms/<code>` | live room: meta, players, answers, marks |
| `profiles/<uid>` | name, player id, avatar, level data, stats |
| `usernames/<lowercase name>` | uid that owns the name |
| `pids/<PZ-XXXX>` | uid that owns the player id |
| `presence/<uid>` | online flag, cleared on disconnect |
| `friends/<uid>/<other>` | friend edges, with `since` |
| `requests/<uid>/<from>` | incoming friend requests |
| `outgoing/<uid>/<to>` | requests this player sent |
| `blocked/<uid>/<other>` | blocked players |
| `history/<uid>/<room code>` | one finished match, written once |
