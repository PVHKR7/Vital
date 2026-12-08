# Vital — Design System

Warm, calm, paper-like. Vital should feel like a well-kept notebook, not a sci-fi dashboard.
This file is the source of truth for every colour, font, size and component. If code and this file
disagree, this file wins.

---

## 1. What we learned from other apps

| App | What it does well | What we take | What we avoid |
|---|---|---|---|
| **Gentler Streak** (Apple Design Award) | Calm tone, recovery-first, simple summary first and detail one tap deeper | Progressive disclosure: Today shows one number per metric; tap for detail | Mascot / illustrations — too playful for a personal log |
| **Apple Health** | Every category has its own colour, used everywhere for that metric | One fixed colour per metric across cards, charts and icons | Bright saturated system colours |
| **Oura** | Big confident numbers, lots of space, almost no chrome | Large tabular numbers, quiet labels | Dark-only, moody look |
| **Bevel** | Everything in one place | Single Today screen with all inputs | Maximalist dashboards, scores on scores |
| **Daylio / Bearable** | Very fast mood and habit logging | 1-tap scales, checklists | Emoji faces |
| **Whoop** | Clear red/amber/green status | Status colours for blood pressure only | Black + neon look, gamified pressure |

**Principles for Vital**

1. **Logging is the product.** The morning routine (weight + BP) must take under 30 seconds. Big tap targets, numeric keypad, sensible defaults.
2. **One glance, one number.** Each card shows one main value, its unit and progress. Detail lives one tap deeper.
3. **Colour means something.** Neutral cream UI; colour only appears to identify a metric or show status.
4. **Calm, never nagging.** No red badges for missed days, no guilt copy. Missed goals are shown neutrally.
5. **Honest data.** Show exact numbers and times. No made-up "scores".

### Anti-slop rules (never do these)
- No gradients, glassmorphism, glow, neon or purple-to-blue anything.
- No emoji in the UI. No sparkle ✨ icons. No "AI insights" banners.
- No heavy drop shadows. Cards are separated by a hairline border and colour, not shadow.
- No Material "dynamic colour" (wallpaper colours) — Vital always uses its own palette.
- No pure white (#FFFFFF) or pure black (#000000) anywhere.
- No activity rings (that's Apple's look). Use thin straight progress bars.
- No centred walls of text, no all-caps paragraphs, no more than two font families.

---

## 2. Colour

### 2.1 Base (neutrals)

| Token | Light | Dark | Use |
|---|---|---|---|
| `bg` | `#F6F1E7` warm cream | `#1A1815` warm charcoal | App background |
| `surface` | `#FFFCF5` warm white | `#24211D` | Cards, sheets |
| `surfaceSunken` | `#EEE7DA` | `#14120F` | Input fields, segmented controls, chart track |
| `hairline` | `#E3DACA` | `#36322C` | 1 dp borders and dividers |
| `ink` | `#2A251F` | `#EEE7DA` | Primary text, numbers |
| `ink2` | `#6A6155` | `#B3A999` | Labels, secondary text |
| `ink3` | `#7F7566` | `#8C8273` | Hints, units, timestamps |

### 2.2 Brand

| Token | Light | Dark | Use |
|---|---|---|---|
| `primary` | `#2F5D45` forest green | `#8DBF9C` sage | Main buttons, selected tab, sleep toggle ON, habit ticks |
| `onPrimary` | `#FFFCF5` | `#1A1815` | Text/icons on `primary` |
| `primaryTint` | `#E1EADB` | `#23332A` | Selected chips, light highlights |

### 2.3 Metric colours (one per metric, used for its icon, progress bar, chart line)

| Metric | Name | Light | Light tint | Dark | Dark tint |
|---|---|---|---|---|---|
| Weight / body measurements | Clay | `#9C5233` | `#F3E2D6` | `#E0A080` | `#3A2A21` |
| Blood pressure / pulse | Brick rose | `#A23E4C` | `#F4DEDF` | `#E38C97` | `#3A2427` |
| Steps | Leaf | `#457040` | `#E2EBD9` | `#9CC58F` | `#263322` |
| Water | Lake | `#2F6F82` | `#DCEAEC` | `#86C0CF` | `#1F3237` |
| Sleep | Dusk | `#53568A` | `#E3E3F0` | `#A9ACDD` | `#2A2A3D` |
| Screen time | Ochre | `#87631A` | `#F2E7CC` | `#DDB869` | `#3A311C` |
| Mood / energy / stress | Plum | `#83507A` | `#EFE0EA` | `#D29CC6` | `#352533` |
| Workouts / outdoor | Moss | `#5E6E2E` | `#E8EBD3` | `#B9C77F` | `#2E3220` |
| Habits / medicines / journal | Forest (= `primary`) | `#2F5D45` | `#E1EADB` | `#8DBF9C` | `#23332A` |

All light metric colours have **≥ 4.5 : 1** contrast on both `bg` and `surface`, so they are safe for text.
All dark metric colours have **≥ 6 : 1** on dark surfaces.

### 2.4 Blood-pressure status

| Category | Colour (light / dark) | Style |
|---|---|---|
| Normal | Leaf `#457040` / `#9CC58F` | Tint chip, coloured text |
| Elevated | Ochre `#87631A` / `#DDB869` | Tint chip, coloured text |
| Stage 1 | Clay `#9C5233` / `#E0A080` | Tint chip, coloured text |
| Stage 2 | Brick rose `#A23E4C` / `#E38C97` | Tint chip, coloured text |
| Crisis | `#8C2A2A` fill, `#FFFCF5` text (both modes) | **Solid** chip + one-line warning |

Always show the category **word** next to the colour — never colour alone.

---

## 3. Typography

Two families, both free on Google Fonts (OFL). Bundle them in `res/font/` (no downloadable fonts).

| Family | Role |
|---|---|
| **Manrope** (400, 500, 600, 700) | All UI text and **all numbers**. Always enable tabular figures: `fontFeatureSettings = "tnum"`, so numbers don't jump when they change. |
| **Newsreader** (400, 500, italic 400) | Only screen titles, the date header, and the journal text. Gives the warm "notebook" feel. Never for buttons or numbers. |

| Style | Font | Size / line height | Weight | Use |
|---|---|---|---|---|
| `display` | Newsreader | 32 / 38 sp | 500 | Date header on Today ("Monday, 7 December") |
| `title` | Newsreader | 24 / 30 sp | 500 | Screen titles, sheet titles |
| `numberXL` | Manrope tnum | 40 / 44 sp | 600 | Main value in detail screens |
| `numberL` | Manrope tnum | 28 / 32 sp | 600 | Main value on Today cards |
| `numberS` | Manrope tnum | 16 / 20 sp | 600 | Secondary values (pulse, averages) |
| `heading` | Manrope | 16 / 22 sp | 600 | Card titles inside sheets, section headers |
| `body` | Manrope | 15 / 22 sp | 400 | General text |
| `label` | Manrope | 13 / 18 sp | 500 | Card labels ("Morning weight"), chip text |
| `caption` | Manrope | 12 / 16 sp | 500 | Units, timestamps, axis labels |
| `journal` | Newsreader | 17 / 26 sp | 400 | Journal entry text |

Units are always smaller and in `ink3`, sitting on the number's baseline: **72.4** kg.
Sentence case everywhere. No ALL CAPS except 2–3 letter units if needed.

---

## 4. Space, shape, depth

- **Grid:** 4 dp. Use only 4, 8, 12, 16, 20, 24, 32, 40 dp.
- **Screen padding:** 20 dp sides. **Gap between cards:** 12 dp. **Card padding:** 16 dp.
- **Corner radius:** cards 20 dp · sheets 28 dp (top only) · inputs & buttons 14 dp · chips fully round.
- **Depth:** no shadows. Cards = `surface` + 1 dp `hairline` border on `bg`. Bottom sheets may use a very soft shadow (elevation 1) only.
- **Touch targets:** minimum 48 × 48 dp; primary actions 56 dp tall.

---

## 5. Icons

- **Material Symbols Rounded**, outline style, weight 400, 24 dp (20 dp inside cards).
- One fixed icon per metric: weight `monitor_weight`, BP `favorite`, steps `footprint`, water `water_drop`,
  sleep `bedtime`, screen time `smartphone`, mood `sentiment_calm`, workout `fitness_center`, habits `check_circle`,
  medicines `pill`, food `restaurant`, outdoor `wb_sunny`, body check-in `straighten`, AI analysis `insights`, journal `edit_note`.
- In cards, the icon sits in a 32 dp rounded square filled with the metric **tint**, icon in the metric colour.

---

## 6. Components

### Metric card (Today)
```
┌─────────────────────────────┐
│ [icon]  Steps          ›    │  ← label (ink2) + chevron
│                             │
│ 8,432  / 10,000             │  ← numberL (ink) + caption goal (ink3)
│ ▓▓▓▓▓▓▓▓▓▓▓▓▓░░░░░          │  ← 4 dp bar, metric colour on surfaceSunken
│ Synced 9:41 from Health     │  ← caption, ink3
└─────────────────────────────┘
```
- Half-width cards (2 per row) for single-number metrics: steps, water, screen time, outdoor.
- Full-width cards for: sleep, weight (morning + night side by side), blood pressure (morning + evening), mood trio, habits.
- **Empty state:** value shows "—" in `ink3` and a small "Add" text button in the metric colour. No nagging copy.
- Goal reached: bar fills fully; a small ✓ check icon in the metric colour. No confetti.

### Sleep toggle (top of Today)
- Full-width card, 72 dp tall.
- **Awake (OFF):** `surface` card, dusk icon, text "Going to sleep?" and a switch on the right.
- **Sleeping (ON):** card fills with `sleep` colour `#53568A` (light) / `#3D3F66` (dark), cream text, live elapsed time in `numberL` ("6 h 12 m"), switch on.
- Turning OFF opens the sleep-quality sheet (1–5).

### Quick add (water)
- Row of pill buttons in water tint: **+250 ml**, **+500 ml**, **Custom**. Tapping shows a 4-second "Added 250 ml · Undo" snackbar.

### 1–5 scale (mood, energy, stress, sleep quality, food)
- Five equal rounded segments (not faces, not stars). Selected segments filled with the metric colour, others `surfaceSunken`.
- Word label under it updates: Mood *Low · Meh · Okay · Good · Great*; Energy *Drained · Low · Okay · Good · Full*; Stress *Calm · Mild · Some · High · Very high*.

### Inputs
- Number fields: `surfaceSunken` fill, no underline, 14 dp radius, numeric keypad, unit as a suffix in `ink3`.
- Prefill weight with the last value so usually only the decimal changes.
- BP entry: two big fields side by side (SYS / DIA), pulse below, "Save reading" primary button. Time is auto-stamped and shown, tap to change.

### Checklist (habits, medicines)
- Rows 52 dp tall, circular 24 dp checkbox on the left. Checked = filled forest circle with cream tick; text stays `ink` (no strike-through).
- Streak shown on the right in `caption`: "12 days".

### Body check-in (guided flow)
- Full-screen steps, one site per step, progress "4 of 13" in `caption` at the top.
- A simple **line-drawn body figure** (front view, 1.5 dp `ink3` strokes, no shading or skin tones), with the
  current site drawn as a 2 dp clay line across the body and the rest faint.
- Below: site name in `heading`, the how-to text in `body` / `ink2`, "Last time: 88.5 cm" in `caption`,
  then one large number field (`numberXL`) with "cm" suffix. Primary button "Next"; text button "Skip".
- Paired sites (left/right) appear as two fields side by side on one step.

### Body table (Insights → Body)
- One row per site: name · latest value · change vs previous · change vs first. Left and right share a row
  ("Bicep  33.0 | 33.6").
- Changes are written with a sign and an arrow icon: "↓ 1.5 cm", "↑ 0.4 cm", "– 0.2 cm" (under 0.5 cm = "–").
  Use `ink` text — **no red/green judgement colours**, because "good" depends on the site and the goal.
  The AI analysis gives the meaning.
- Tap a row → chart of that site over time (clay line, as in Charts).

### AI analysis card
- Plain `surface` card like every other card. Icon `insights` in a forest tint square, title "Analysis",
  caption "<model name> · 7 Dec, compared with 22 Nov" (add " · with photos" when photos were sent).
- Content order: headline (`heading`), then short sections "Losing", "Gaining", "Steady", "Left vs right",
  "Photos" (only if photos were sent), "What's working", "Focus next" — each a small label + 1–3 short lines in `body`.
- No sparkle icons, no gradient borders, no "AI magic" wording, no typing animation. It should read like a
  coach's note, not a feature banner.
- Above the Analyse button: an "Include progress photos" switch (default off), disabled with the caption
  "This model can't read images" when the configured model failed the image test.
- Progress photos in the check-in flow and "Compare photos": photos in 20 dp-radius frames on `surfaceSunken`,
  pose label (Front / Side / Back) in `ink2` caption above each; side-by-side compare with dates under each photo.
  No filters, no overlays, no before/after banners.
- Loading: a thin indeterminate progress bar in the card + "Analysing your check-in…". Errors as one plain line
  with a "Try again" text button.

### Buttons
- **Primary:** forest fill, cream text, 56 dp, 14 dp radius. One per screen at most.
- **Secondary:** `surface` with 1 dp hairline border, ink text.
- **Text button:** metric or primary colour text, no fill.

### Bottom navigation
- `surface` bar with top hairline, 4 items: Today · History · Insights · Settings.
- Selected: forest icon + label, with a `primaryTint` pill behind the icon. Unselected: `ink3`.

### Charts (Vico)
- Line 2 dp in the metric colour, rounded joins. Area fill under the line: metric tint at 60 %.
- Moving average (weight): dashed `ink2` line 1.5 dp.
- Goal: dashed 1 dp line in `ink3` with a caption label at the right end.
- Axis labels `caption` in `ink3`. Only horizontal guide lines, `hairline` colour. No vertical grid, no chart border.
- Bars (steps, water, workouts): 60 % width, 6 dp top radius, metric colour; days below goal use the tint colour.
- Selected point: 8 dp dot with 2 dp `surface` ring + a small tooltip card with exact value and time.
- Range switcher above chart: segmented control 7D · 30D · 90D · 1Y · All.

---

## 7. Motion

Motion is **small, quick and calm** — it explains what changed, it never performs. If you notice the
animation itself, it is too much.

**Tokens** (put them in `ui/theme/Motion.kt`, use nothing else)
| Token | Value | Use |
|---|---|---|
| `fast` | 150 ms | colour/opacity changes, checkbox, number crossfade |
| `standard` | 220 ms | most things: content size, scale selector, tab crossfade |
| `emphasized` | 320 ms | screen push/pop, date switch, sheets |
| Easing | `FastOutSlowInEasing` (standard); `LinearOutSlowInEasing` for things entering; `FastOutLinearInEasing` for leaving |
| Springs | press feedback only: `spring(dampingRatio = 1f, stiffness = StiffnessMediumLow)` — critically damped, **no bounce** |

**Where motion goes**
| Place | Motion |
|---|---|
| Bottom-tab switch | Crossfade `standard`. No sliding between tabs. |
| Pushed screens (Body, Check-in, History day, Settings sub-pages) | Enter: fade in + slide up 24 dp, `emphasized`. Exit/back: fade out + slide down 24 dp. |
| Today date switch (arrows or date picker) | Day content slides ⅛ of the width + fades, `emphasized`; going back in time slides in from the left, forward from the right. The date header text crossfades. |
| First load | Cards show static `surfaceSunken` placeholder blocks the same size as the real content, then crossfade (`standard`) to the content. Nothing jumps or reflows. **No shimmer.** |
| Card values | When a value changes, the number crossfades (`fast`). Numbers never count up. Card height changes use `animateContentSize(standard)`. |
| Progress bars | Width animates `emphasized` (also on first appearance, from 0). |
| Water quick-add | Button presses down to 0.96 scale with the no-bounce spring; bar grows; light haptic tick. |
| Sleep toggle | Card background colour animates surface ↔ dusk over 400 ms; moon/sun icon crossfades; light haptic. |
| 1–5 scale | The selected pill **slides** to the new segment (`standard`); text colour fades. Haptic tick. |
| Checklists | Check fills with `fast`; the label fades to `ink2`. Haptic tick. Adding/archiving a row: `Modifier.animateItem()`. |
| Workouts list | `animateItem()` for add/remove/reorder. |
| Body check-in steps | Next/previous site: content slides horizontally (`emphasized`); the highlighted site on the body figure fades between sites. |
| Charts | Range switch (7D/30D/…): Vico's own model-change animation, max `emphasized`; no draw-on line animations. |
| Bottom sheets / dialogs | Material 3 defaults. |
| AI analysis | Thin indeterminate bar while loading; result crossfades in. No typing effect. |

**Never:** bounce/overshoot, parallax, looping or idle animations, confetti, counting numbers, animations longer than
400 ms, or any animation that blocks input. If the user has turned animations off
(`Settings.Global.ANIMATOR_DURATION_SCALE == 0`), every transition snaps instantly.
Haptics use `HapticFeedbackType` (light ticks only, never on scroll).

---

## 8. Writing style

- Short, plain, kind. "Morning weight", not "Log your AM body mass".
- Times in the phone's 12/24 h setting. Dates like "Mon, 7 Dec". Numbers with grouping: 8,432.
- Missed things are neutral: "No reading yet" — never "You forgot!".
- Units: kg, ml / L (show L when ≥ 1,000 ml: "2.75 L"), h m for durations ("7 h 20 m"), mmHg, bpm, cm.

---

## 9. Compose implementation notes

- `ui/theme/Color.kt` — every token above as a `Color` constant, grouped into `VitalLightColors` / `VitalDarkColors`.
- `ui/theme/MetricColors.kt` — `enum class Metric { WEIGHT, BP, STEPS, WATER, SLEEP, SCREEN, MOOD, WORKOUT, HABIT }` with `color` and `tint` for light and dark, provided via a `CompositionLocal`.
- `ui/theme/Type.kt` — the type scale above; a `NumberStyle` helper that always sets `fontFeatureSettings = "tnum"`.
- `ui/theme/Theme.kt` — `VitalTheme(darkTheme = isSystemInDarkTheme())` mapping tokens onto a Material 3 `ColorScheme`
  (`background = bg`, `surface = surface`, `surfaceVariant = surfaceSunken`, `outlineVariant = hairline`,
  `onSurface = ink`, `onSurfaceVariant = ink2`, `primary`, `onPrimary`, `primaryContainer = primaryTint`).
  **Do not** use `dynamicLightColorScheme` / `dynamicDarkColorScheme`.
- Set status bar and navigation bar to `bg` with dark icons in light mode (edge-to-edge).
- Shapes: `RoundedCornerShape(20.dp)` cards, `14.dp` inputs/buttons, `28.dp` sheet tops.
- A visual reference of the Today screen is in `design/preview.html` — open it in a browser.
