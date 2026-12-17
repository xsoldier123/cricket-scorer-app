# Cricket Scorer (Android — Kotlin & Jetpack Compose)

A native Android cricket scoring app built with Kotlin, Jetpack Compose, Material 3, DataStore, and Firebase (Authentication & Cloud Firestore with offline persistence).

## Features
- **Google Sign-In & Cloud Sync:** Credential Manager Google Sign-In with Firebase Authentication and Firestore real-time sync (`users/{uid}/matches`), plus offline disk persistence and live connectivity/sync status.
- **New Match Setup:** Configure batting/bowling teams, overs, and players per team using saved defaults.
- **Live Scoring:** Scoreboard banner, ball-by-ball current over indicators (including dashed wide/no-ball chips and wicket/boundary highlights), striker/non-striker/bowler tracking, extras & wickets toggles, 0–6 scoring pad with batter swap, undo last ball, share score, and full batting/bowling innings scorecards.
- **Match History:** Browse past and in-progress matches, reopen any match to continue scoring, or delete matches with confirmation.
- **Settings & Backups:** Configure default overs/players, Dark/Light theme, Standard/Custom scoring rules (penalty runs, button visibility, strike rotation rules), and JSON backup export/restore via Android Storage Access Framework.

## Build & Test
- Compile debug APK: `./gradlew :app:assembleDebug`
- Run Firestore security rules tests (with Firestore emulator on port `8085`):
  ```bash
  FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
  ```
