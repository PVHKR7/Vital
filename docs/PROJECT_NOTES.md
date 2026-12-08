# Vital — project notes (handoff record)

Last updated: 8 Dec 2026. Read this first when coming back to update the project.
Source of truth for the build spec is `AGENTS.md`; for visuals it is `DESIGN.md`.

## 1. What Vital is
A personal Android app (Kotlin, Jetpack Compose, Firebase) for daily health, fitness and habit tracking:
weight (morning/night), blood pressure (morning/evening), steps, water, sleep toggle, screen time, workouts,
mood/energy/stress, habits, medicines, food, outdoor time, journal, and a body-measurement check-in every
15 or 30 days with an optional AI analysis (any OpenAI- or Anthropic-compatible model, bring your own key).
Package: `com.mavik.vital`. Data: Cloud Firestore under `users/{uid}`, Google sign-in.

## 2. Where everything lives
| Thing | Location |
|---|---|
| Code, spec, design | `/Volumes/Hari's SSD/Personal/Code/Mavik/Vital` and https://github.com/PVHKR7/Vital |
| Website (source) | `website/` — live at https://pvhkr7.github.io/Vital/ (includes `privacy.html`, `terms.html`) |
| Website deploy | run `./deploy-website.sh` (pushes `website/` to the `gh-pages` branch) |
| APK download | GitHub release "Vital" — `releases/latest/download/Vital.apk` (replace with `gh release upload Vital Vital.apk --clobber`) |
| Firebase config | `app/google-services.json` — git-ignored, never commit it |
| Delete account code | `data/account/AccountDeleter.kt`, `AuthRepository.deleteAccount()`, `ui/settings/DeleteAccountDialog.kt` |
| AI key | entered inside the app only; encrypted with Android Keystore; never in git/logs/exports |

## 3. Status
Milestones M0–M10 are done (skeleton, sign-in, Today metrics, sleep, steps/screen time, extras, history +
insights, settings + export, body check-ins, AI analysis, smoothness + motion). After that:
- Logo: "Sprout" (two leaves forming a V) as the adaptive icon.
- Steps: now read from the phone's step sensor (live while Today is open, 15-min background refresh), with
  Health Connect as fallback; the higher number wins and a day's auto count never goes down.
- Website, Privacy Policy and Terms are published; the app links to them (sign-in line + Settings → Legal).
- Delete account and data is built (re-authenticates with Google, deletes all `users/{uid}` Firestore
  collections, local photos/settings, then the Firebase user). Not yet exercised on a real account.
- Release APK is signed with the **debug keystore** so Google sign-in keeps working (same SHA-1).

## 4. Problems we hit and how they were fixed
- **Screens blank / app "stuck" on Today.** Root cause: Today, Insights, History and Settings all called
  `viewModel(key = uid)`. Compose keeps one ViewModel per key, so opening Insights cleared TodayViewModel and
  cancelled its loading. Fix: unique keys (`"today-$uid"`, `"insights-$uid"`, …). Rule: every `viewModel()`
  call gets its own key.
- **Jank / slow start.** Screen time (`queryEvents`) ran on the main thread. Fix: reads moved to IO, release
  build with R8, motion tokens. Release cold start ≈ 0.6 s (debug was 2.3–3.4 s). Use the release build daily.
- **Steps showed 0 or lagged.** Health Connect has no data on Realme/Oppo unless a health app writes to it,
  and a one-shot sensor read was stale. Fix: step-counter sensor with a live listener; manual 0 no longer
  blocks auto steps. Limits: counts only while the phone moves with you; steps before the first reading of
  the day are unknown; closed-app updates are ~15 min (Android limit).
- **Cursor listed as co-author on GitHub.** It adds `Co-authored-by` lines to commits. We rewrote history to
  remove them and force-pushed. Turn off commit attribution in Cursor, and check `git log` before pushing.
- **Building on the external drive fails.** macOS writes hidden `._*` files into Gradle's build folders and
  Gradle chokes on them. Workaround: build from a temp copy on the Mac (rsync without `.git`/`build`, run
  `./gradlew assembleRelease`, copy the APK back). `._*` is now git-ignored.
- **Phone installer asks for a tap** on every `adb install` (Oppo security check). Tap Install on the phone.
- **GitHub Pages workflow rejected** (login lacks `workflow` scope), so Pages is served from the `gh-pages`
  branch instead. To use Actions later: `gh auth refresh -s workflow`.
- **Hosted/other users:** others installing the APK use *your* Firebase project (data separated per account).
  If Google sign-in is in "Testing" mode, only listed test users can sign in. Anyone building from source
  needs their own Firebase project and `google-services.json` (their debug SHA-1 differs).

- **Delete account needs a recent login.** Firebase refuses `user.delete()` unless the sign-in is fresh, so the
  app re-authenticates with Google first (Credential Manager). Order matters: re-auth, then Firestore, then
  local data, then the Firebase user last. Firestore collections are deleted client-side in batches of 400
  (`Source.SERVER`, 120 s timeout) because the client has no recursive delete. If it fails midway the user can
  just run it again. Everything cloud-side is removed; Firebase Auth is the last thing to go.

## 5. What to do next (rough priority)
1. Test on the phone: **Delete account and data** (Settings → Account; use a throwaway Google account, it wipes
   Firestore + local data + the Firebase user), new legal links, live step counting while walking, sign-in text.
2. Check the sleep card ("4 sessions, 1 m") and the cut-off date header ("Monday, 7 …") — small known glitches.
3. **iOS app** — announced on the website as the next update. Same Firebase project and data model.
4. Optional: custom domain (add in repo Settings → Pages; old github.io links keep redirecting), Play Store
   release (one-time $25 developer fee, own release signing key, health-apps declaration, closed test).
5. Decide whether the AI key/provider setup should be simplified for other users.

## 6. Handy commands
```bash
# build + install the fast release build (on a local disk copy; see the external-drive note above)
./gradlew assembleRelease && adb install -r app/build/outputs/apk/release/app-release.apk
./gradlew testDebugUnitTest                 # unit tests
adb logcat -s Vital                         # app logs
./deploy-website.sh                         # publish website/
gh release upload Vital Vital.apk --clobber # replace the downloadable APK
```
Java 17 is needed: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home`.
