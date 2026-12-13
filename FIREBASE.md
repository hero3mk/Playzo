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
Publish after any change. In short: anyone signed in can read a room, a player can write only
their own seat and their own answers, and only the host can move the room between phases or
write scores.
