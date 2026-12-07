# Vital

A personal, single-user Android app for daily health, fitness and personality tracking.
Warm, calm, paper-like — a well-kept notebook, not a sci-fi dashboard.

- **Stack:** Kotlin, Jetpack Compose + Material 3, MVVM, Cloud Firestore, Firebase Auth (Google Sign-In), Health Connect, Claude API for body analysis.
- **Package:** `com.mavik.vital`
- **Build spec:** see `AGENTS.md`
- **Design system:** see `DESIGN.md` (source of truth for colour, type, components) and `design/preview.html` (visual reference).

## Prerequisites

- **JDK 17**
- **Android SDK** (platforms `android-35`/`android-36`, build-tools)
- A phone/emulator with USB debugging, or an emulator

The Gradle wrapper is committed, so Gradle itself is bootstrapped automatically.

## Build

```bash
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Install on a connected phone

```bash
./gradlew installDebug
# or, equivalently:
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Test

```bash
./gradlew testDebugUnitTest
```

## Logs

```bash
adb logcat -s Vital
```

## Notes

- `app/google-services.json` and `local.properties` are git-ignored (never committed).
- Fonts (Manrope, Newsreader) are bundled in `app/src/main/res/font/` under the SIL Open Font License.
