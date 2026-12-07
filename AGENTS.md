# Vital — Build Spec for Coding Agents

Vital is a **personal, single-user Android app** for daily health, fitness and personality tracking.
It must reliably store **years** of daily data. Read this whole file before writing code, and follow
the milestones in order — each milestone must build and install on the phone before moving on.

---

## 1. Tech stack (fixed — do not substitute)

| Area | Choice |
|---|---|
| Language | Kotlin (latest stable) |
| UI | Jetpack Compose + Material 3, single-activity, Navigation Compose |
| Architecture | MVVM: `ui/` (screens + ViewModels) → `data/` (repositories) → Firebase / Android APIs. Manual DI via an `AppContainer` in the `Application` class (no Hilt). |
| Async | Kotlin Coroutines + Flow (`callbackFlow` around Firestore snapshot listeners) |
| Database | **Cloud Firestore** (offline persistence is on by default on Android — keep it on) |
| Auth | **Firebase Authentication — Google Sign-In** via Android Credential Manager (`androidx.credentials` + `googleid`). No anonymous auth. |
| Firebase deps | Firebase BoM; use the main modules (`firebase-auth`, `firebase-firestore`), **not** the old `-ktx` modules |
| Steps / sleep import | **Health Connect** (`androidx.health.connect:connect-client`) |
| Screen time | `UsageStatsManager` (Usage Access permission) |
| Charts | Vico (Compose charts library) |
| Reminders / background | WorkManager + notifications |
| Local prefs | DataStore (Preferences) |
| AI body analysis | **Claude API** via the official Anthropic Java SDK (`com.anthropic:anthropic-java`, latest version — Kotlin uses the Java SDK). Model **`claude-opus-5-5`**. See §5.6. |
| Secret storage | Android Keystore (AES-GCM key) + DataStore for the encrypted Claude API key |
| Build | Gradle Kotlin DSL + version catalog (`gradle/libs.versions.toml`), Gradle wrapper committed |

- `applicationId` / namespace: `com.mavik.vital`
- `minSdk = 28`, `targetSdk`/`compileSdk` = latest stable installed SDK (35 or newer)
- JDK 17 toolchain
- Units: weight **kg**, water **ml** (shown as litres), durations **minutes**, body measurements **cm** (one decimal).
- All dates use the **device's local time zone**. A "day key" is `yyyy-MM-dd` in local time.

### No Android Studio
The developer builds from the terminal only. Never rely on IDE-only steps. Everything must work with:
```bash
./gradlew assembleDebug
./gradlew installDebug
adb logcat -s Vital
```
Use `Log` tag `"Vital"` for app logging. The phone is connected through wired or wireless adb.

---

## 2. What the app tracks

### 2.1 Core (required)
| Metric | Details |
|---|---|
| **Weight** | Twice daily: **Morning** (after waking) and **Night** (before sleep). Each stores value + time recorded. Show the night−morning difference for the day. Trend charts use the **morning** weight. |
| **Blood pressure** | **Morning** and **Evening** sessions. Each session can hold 1–3 readings (systolic, diastolic, **pulse**), each auto-stamped with the time it was entered. Show the session average. Colour-code with the BP category table below. |
| **Steps** | Auto-read daily total from Health Connect; user can override manually. Store the source (`health_connect` / `manual`). |
| **Water** | Quick-add buttons (+250 ml, +500 ml, custom) and undo. Stored as total ml plus a log of additions with times. |
| **Sleep** | A **Sleep toggle**: ON when going to bed, OFF on waking. Stores start/end timestamps. Sleep counts toward the day you **wake up**. Must handle crossing midnight, naps (multiple sessions/day), and forgotten toggles (edit start/end manually afterwards). While sleeping, show an ongoing notification with a "I'm awake" action that ends the session. |
| **Screen time** | Auto-read daily phone screen time from `UsageStatsManager`; manual override allowed. Stored in minutes with source. |

### 2.2 Extras (also required)
| Metric | Details |
|---|---|
| **Workouts** | Multiple per day: type (Gym, Run, Walk, Cycling, Yoga, Sport, Other + custom), duration (min), effort 1–10, optional note. |
| **Mood / Energy / Stress** | Each 1–5, once per day (editable). |
| **Sleep quality** | 1–5, attached to the day's main sleep session. Asked when the sleep toggle is turned OFF. |
| **Habit checklist** | User-defined habits (e.g. meditation, reading, no sugar). Daily check-off. Streak per habit. Habits can be archived (never hard-deleted, so history stays valid). |
| **Journal** | One free-text note per day. |
| **Body measurements** | Tape-measure check-in every 15 or 30 days — see §2.4. |
| **Food** | Simple: "How clean did I eat" score 1–5 + optional protein grams. |
| **Medicines / supplements** | User-defined list; daily checkbox per item (same model as habits, separate list). |
| **Outdoor / sunlight time** | Minutes per day. |

### 2.3 Blood-pressure categories (ACC/AHA)
| Category | Rule (use the higher category if sys/dia disagree) |
|---|---|
| Normal | sys < 120 **and** dia < 80 |
| Elevated | sys 120–129 **and** dia < 80 |
| Stage 1 | sys 130–139 **or** dia 80–89 |
| Stage 2 | sys ≥ 140 **or** dia ≥ 90 |
| Crisis | sys > 180 **or** dia > 120 — show a clear warning |

Display these as information only; the app must not give medical advice.

### 2.4 Body measurements (check-in)

A guided **body check-in** every **15 or 30 days** (setting `checkInIntervalDays`, default 15). All values in cm, one decimal.

| Key | Site | How to measure (shown in the app) |
|---|---|---|
| `chestUpper` | Upper chest | Under the armpits, above the nipples, arms relaxed down |
| `chest` | Chest (overall / middle) | Across the nipples, after a normal breath out. This is the "overall chest" and "middle chest" number — one site, not two. |
| `chestLower` | Lower chest | Just under the chest muscle, around the ribcage |
| `bicepL`, `bicepR` | Bicep, left / right | Widest part of the upper arm, arm **relaxed** by your side |
| `tummy` | Tummy | Around the belly button, relaxed, after a normal breath out |
| `tummyLower` | Lower tummy | About 3 fingers (≈5 cm) below the belly button |
| `upperThighL`, `upperThighR` | Upper thigh, left / right | Just below the buttock crease, standing, weight on both feet |
| `thighL`, `thighR` | Thigh, left / right | Halfway between the hip crease and the top of the kneecap |
| `calfL`, `calfR` | Leg (calf), left / right | Widest part of the calf |

**Protocol shown before every check-in:** morning, after the toilet, before eating or training; same tape;
tape snug but not pressing into the skin; never flexed.

**Check-in flow:** one site per step — a simple line-drawn body figure with the current site highlighted,
the instruction text, the previous value, and a number field. If a value differs from the previous check-in by
more than **2 cm**, ask "Double-check this one?" (allow keeping it). The morning weight for that day is
attached automatically. A notification reminds on the morning the check-in is due.

**Computed locally (pure Kotlin, unit-tested) — never by the AI:**
- change per site vs previous check-in, vs ~90 days ago, vs first check-in
- left/right difference per paired site
- total of all sites ("total inches"-style number, in cm)
- tummy-to-height ratio (`tummy / heightCm`)
- morning-weight 7-day average around each check-in date

### 2.5 AI body analysis

After a check-in is saved (and at least 2 check-ins exist), the Body screen shows an **"Analyse"** button.
It sends a compact summary to Claude and shows a short written analysis: where you are losing,
where you are gaining, what is stable, left/right balance, how it lines up with weight, steps, workouts,
sleep and food since the last check-in, and up to 3 things to focus on next. Runs only when tapped —
never in the background. Details in §5.6.

---

## 3. Firestore data model

All user data lives under `users/{uid}`. One document per day keeps writes cheap and makes range queries simple.

```
users/{uid}
  profile/main                 → goals + settings (see below)
  days/{yyyy-MM-dd}            → one doc per calendar day
  sleep/{autoId}               → one doc per sleep session
  workouts/{autoId}            → one doc per workout
  habits/{autoId}              → habit definitions
  medicines/{autoId}           → medicine/supplement definitions
  measurements/{yyyy-MM-dd}    → one doc per body check-in
  analyses/{yyyy-MM-dd}        → AI analysis for the check-in of that date
```

### `days/{yyyy-MM-dd}`
```json
{
  "date": "2026-12-07",
  "weight": {
    "morning": { "kg": 72.4, "at": "<Timestamp>" },
    "night":   { "kg": 73.1, "at": "<Timestamp>" }
  },
  "bp": {
    "morning": [ { "sys": 118, "dia": 76, "pulse": 64, "at": "<Timestamp>" } ],
    "evening": [ { "sys": 124, "dia": 79, "pulse": 70, "at": "<Timestamp>" } ]
  },
  "steps":       { "count": 9450, "source": "health_connect", "updatedAt": "<Timestamp>" },
  "water":       { "totalMl": 2750, "log": [ { "ml": 250, "at": "<Timestamp>" } ] },
  "screenTime":  { "minutes": 214, "source": "usage_stats", "updatedAt": "<Timestamp>" },
  "mood": 4, "energy": 3, "stress": 2,
  "food": { "cleanScore": 4, "proteinG": 110 },
  "outdoorMinutes": 45,
  "habits":    { "<habitId>": true },
  "medicines": { "<medicineId>": true },
  "journal": "Felt good after the run.",
  "updatedAt": "<Timestamp>"
}
```
Every field is optional — a day doc only contains what was logged. Use `SetOptions.merge()` / field-path updates; never overwrite a whole day doc.

### `sleep/{autoId}`
```json
{ "start": "<Timestamp>", "end": "<Timestamp|null>", "wakeDate": "2026-12-08",
  "quality": 4, "edited": false }
```
`end == null` means a session is in progress (only one may be open). `wakeDate` is set when the session ends.

### `workouts/{autoId}`
```json
{ "date": "2026-12-07", "type": "Run", "minutes": 35, "effort": 7, "note": "", "at": "<Timestamp>" }
```

### `habits/{autoId}` and `medicines/{autoId}`
```json
{ "name": "Meditation", "order": 0, "archived": false, "createdAt": "<Timestamp>" }
```

### `measurements/{yyyy-MM-dd}`
```json
{
  "date": "2026-12-07",
  "sites": { "chestUpper": 98.0, "chest": 101.5, "chestLower": 92.0,
             "bicepL": 33.0, "bicepR": 33.6, "tummy": 88.5, "tummyLower": 90.0,
             "upperThighL": 58.0, "upperThighR": 58.4, "thighL": 52.0, "thighR": 52.3,
             "calfL": 37.5, "calfR": 37.8 },
  "morningWeightKg": 72.4,
  "note": "",
  "at": "<Timestamp>"
}
```
Missing sites are allowed (skip a site in the flow).

### `analyses/{yyyy-MM-dd}`
```json
{
  "checkInDate": "2026-12-07", "comparedTo": "2026-11-22",
  "model": "claude-opus-5-5", "createdAt": "<Timestamp>",
  "result": { "headline": "...", "losing": [ { "site": "tummy", "changeCm": -1.5, "comment": "..." } ],
              "gaining": [], "stable": [], "balance": [], "weightContext": "...",
              "whatsWorking": [], "focusNext": [], "encouragement": "..." }
}
```

### `profile/main`
```json
{
  "heightCm": 175,
  "bodyGoal": "lose_fat",              // lose_fat | build_muscle | recomposition | maintain
  "checkInIntervalDays": 15,           // 15 or 30
  "goals": { "steps": 10000, "waterMl": 3000, "sleepMinutes": 450, "screenTimeMaxMinutes": 180,
             "targetWeightKg": 70.0 },
  "reminders": { "morningWeight": "07:00", "morningBp": "07:15", "eveningBp": "21:00",
                 "nightWeight": "22:30", "journal": "22:45", "enabled": true }
}
```

### Security rules (deploy exactly this)
```
rules_version = '2';
service cloud.firestore {
  match /databases/{db}/documents {
    match /users/{uid}/{document=**} {
      allow read, write: if request.auth != null && request.auth.uid == uid;
    }
  }
}
```

---

## 4. Screens

Bottom navigation: **Today · History · Insights · Settings**

1. **Sign-in** — single "Sign in with Google" button. Shown only when signed out.
2. **Today** (home) — scrollable cards, each tappable to log/edit:
   - Sleep toggle (large, top) + last night's duration and quality
   - Weight (Morning / Night), BP (Morning / Evening with category chip)
   - Steps, Water (with quick-add), Screen time — each with progress toward goal
   - Mood / Energy / Stress (three 1–5 selectors)
   - Habits & Medicines checklists
   - Workouts (list + add), Food, Outdoor, Journal
   - Body check-in card: "Next check-in in 6 days" / "Body check-in due today" → opens the check-in flow
   - A date switcher so past days can be filled in or corrected
3. **History** — calendar/month view; tap a day to open it in the same editor as Today.
4. **Insights** — charts with ranges **7D / 30D / 90D / 1Y / All**:
   morning weight (with 7-day moving average), BP (sys/dia lines + pulse), steps, water, sleep
   duration + quality, screen time, mood/energy/stress, workouts per week.
   Also: weekly & monthly averages, current/best streaks for habits and goals.
   **Body** section (opened from Insights): table of every site with latest value and change vs previous /
   ~90 days / first check-in, left and right side by side, a small trend line per site, then the latest
   **AI analysis** card with the "Analyse" button and past analyses by date.
5. **Settings** — goals, height, body goal, check-in interval (15 / 30 days), reminders, manage habits &
   medicines, Health Connect & Usage Access permission status with buttons to grant, **Claude API key**
   (add / test / remove), **Export** (JSON + CSV), sign out.

UI: follow **`DESIGN.md`** exactly (colours, fonts, components, charts). Material 3 with the Vital palette — **no dynamic colour**. Light and dark mode. Visual reference: `design/preview.html`.
Data entry must be fast — the core morning routine (weight + BP) should take under 30 seconds.

---

## 5. Platform integrations

### 5.1 Health Connect (steps)
- Permission: `android.permission.health.READ_STEPS`.
- Manifest must include the permissions-rationale activity / `activity-alias` that Health Connect
  requires (`androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE` and, for Android 14+,
  `android.intent.action.VIEW_PERMISSION_USAGE` with category `android.intent.category.HEALTH_PERMISSIONS`).
  A simple privacy-policy screen is fine.
- Read the daily total with `aggregate(...)` on `StepsRecord.COUNT_TOTAL` for the local day range
  (not by summing raw records — avoids double counting).
- Check `HealthConnectClient.getSdkStatus` and handle "not installed / needs update" gracefully.
- Refresh steps when Today opens and periodically via WorkManager. Never overwrite a `manual` value.

### 5.2 Screen time (UsageStatsManager)
- Manifest: `android.permission.PACKAGE_USAGE_STATS` with `tools:ignore="ProtectedPermissions"`.
- Check granted state via `AppOpsManager` (`OPSTR_GET_USAGE_STATS`); if not granted, send the user to
  `Settings.ACTION_USAGE_ACCESS_SETTINGS`.
- Compute daily screen time from `queryEvents` by summing foreground time per app
  (`ACTIVITY_RESUMED` → `ACTIVITY_PAUSED`/`STOPPED`), clipped to the local day. Exclude the system
  launcher. Do **not** rely on `queryUsageStats(INTERVAL_DAILY)` buckets — they don't align to local days.
- Small differences from Digital Wellbeing are expected; manual override is always available.

### 5.3 Sleep toggle
- ON: create `sleep` doc with `start = now`, `end = null`; post an ongoing notification with an
  "I'm awake" action (BroadcastReceiver → ends session). Store the open session id in DataStore too,
  so it survives app kill/reboot.
- OFF: set `end = now`, `wakeDate = today`, then prompt for sleep quality (1–5).
- Validate: end > start, duration ≤ 16 h (warn, allow override).
- Day total = sum of sessions whose `wakeDate` is that day.

### 5.4 Reminders
- WorkManager-scheduled notifications at the times in `profile/main.reminders`.
- Request `POST_NOTIFICATIONS` on Android 13+.
- Skip a reminder if that item is already logged for today.

### 5.5 Export / backup
- Settings → Export writes **JSON** (full dump of all collections) and **CSV** (one row per day,
  flattened columns) using `ActivityResultContracts.CreateDocument` (Storage Access Framework).
- This is the backup strategy (Firestore scheduled backups need a paid plan).

### 5.6 Claude API (AI body analysis)

**API key handling — the most important part**
- The developer creates a key in the Claude Console (platform.claude.com) and sets a **monthly spend limit** there.
- The key is entered in **Settings → Claude API key** (paste field). It is encrypted with an AES-GCM key held
  in the **Android Keystore** and the ciphertext is stored in DataStore.
- The key must **never** be: hard-coded, in `BuildConfig`, in `local.properties`/Gradle files, in git,
  in Firestore, in the export files, or written to logs. Show it masked (`sk-ant-…ab12`).
- "Test key" button: make a free Models API list call and show OK / error.
- If no key is set, the Analyse button explains how to add one instead of failing.

**Client**
- `com.anthropic:anthropic-java` (latest). Build the client with the stored key via
  `AnthropicOkHttpClient.builder().apiKey(key).build()`; create it once and reuse it. Call on `Dispatchers.IO`.
- If the SDK fails to build or run on Android, **stop and report the error** — do not swap in another
  HTTP client or library without the developer's OK.
- Model: **`claude-opus-5-5`**. Do not set `thinking` (it is always on for this model). Set effort explicitly
  to `HIGH` via `OutputConfig`. `max_tokens` 16000, non-streaming.
- Return format: use **structured outputs** (`output_config.format` with a JSON schema matching
  `analyses.result` in §3) so the response parses reliably. Check the SDK's README/examples for the exact builders.
- Refusals: always check `stop_reason` before reading content. Enable the server-side `fallbacks: "default"`
  option (beta header `server-side-fallback-2026-07-01`) — find the exact Java builder in the SDK's examples.
- Errors: catch the SDK's typed exceptions most-specific-first (authentication → "Key invalid",
  rate limit → "Try again in a minute", connection → "You're offline"). Never crash.

**What is sent (privacy)**
- No name, email, uid or exact dates of birth. Send only: `bodyGoal`, `heightCm`, the last 6 check-ins + the
  first one (dates and site values), the locally computed changes/ratios from §2.4, morning-weight averages,
  and averages **between the last two check-ins** of: steps, workouts (count + minutes), sleep hours,
  food clean-score, protein, water.
- Tell the developer on first use that this data goes to Anthropic's API.

**Prompt rules (system prompt)**
- Calm, encouraging coach tone; plain English; short.
- Use only the numbers provided; never invent data. Treat changes under **0.5 cm** as stable
  (tape measurement noise).
- Judge good/bad direction using `bodyGoal` (e.g. tummy down is good for `lose_fat`; bicep up is good for
  `build_muscle`).
- No medical advice, no diagnoses, no calorie prescriptions. Max 3 `focusNext` items.

**Storage & cost**
- Save each result to `analyses/{checkInDate}`; show saved results instead of re-calling the API.
  "Re-analyse" is allowed but asks for confirmation.
- Expected cost is a few US cents per analysis (2 per month).

---

## 6. Firebase setup (done by the developer, documented in README)

1. Create a Firebase project → add Android app with package `com.mavik.vital`.
2. Add the debug keystore **SHA-1**:
   `keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android`
3. Download `google-services.json` → `app/google-services.json`.
4. Enable **Authentication → Google** and create **Firestore** (production mode), then paste the rules above.
5. Stay on the free **Spark** plan — expected usage is far below its limits.

`app/google-services.json` must be in `.gitignore`.

---

## 7. Milestones (build + install on phone after each)

| # | Goal | Done when |
|---|---|---|
| M0 | Project skeleton: Gradle wrapper, version catalog, Compose "Hello Vital", `.gitignore`, README with build steps | `./gradlew installDebug` runs the app on the phone |
| M1 | Firebase + Google Sign-In + `AppContainer` + repositories | Sign in works; a test day doc appears in Firestore |
| M2 | Today screen: weight, BP (with categories), water, steps & screen time (manual entry first), date switcher | All core metrics save, reload, and work offline |
| M3 | Sleep toggle with notification, quality prompt, manual edit | Overnight session across midnight is attributed correctly |
| M4 | Health Connect steps + Usage Access screen time (auto) | Today shows real numbers from the phone |
| M5 | Extras: workouts, mood/energy/stress, habits, medicines, food, outdoor, journal | All save and show on Today |
| M6 | History calendar + Insights charts, averages, streaks | Charts render for 7D–All ranges |
| M7 | Settings: goals, reminders, habit/medicine management, export JSON/CSV, sign out | Export file opens correctly; reminders fire |
| M8 | Body check-in flow (§2.4), Body screen with change table + trends, check-in reminder | Two test check-ins show correct changes and L/R differences |
| M9 | Claude API key in Settings (Keystore-encrypted), AI analysis (§5.6), saved analyses | Analyse returns and saves a result; no key appears in logs, git or exports |

---

## 8. Rules for the agent

- Keep the build green. Run `./gradlew assembleDebug` after every meaningful change.
- Write unit tests for pure logic: BP categorisation, sleep day-attribution across midnight,
  screen-time event summing, streak calculation, CSV flattening, body-measurement changes and
  left/right differences (`./gradlew testDebugUnitTest`).
- No hard deletes of user history. Destructive actions need a confirmation dialog.
- Never commit secrets or `google-services.json`. Never log, export or sync the Claude API key.
- Don't add libraries beyond the stack above without a clear reason noted in the commit message.
- Keep files small and focused; one screen per file under `ui/<feature>/`.
