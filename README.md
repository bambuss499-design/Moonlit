# Moonlit Dreams

**Direct download:** [moonlit-dreams-universal-release.apk](https://github.com/bambuss499-design/Moonlit/releases/latest/download/moonlit-dreams-universal-release.apk) — the newest successful CI build, no GitHub login needed.


A complete, offline-first Android dream journal with an optional AI companion.
Midnight palette, crescent-moon mark, restrained type, and a deliberately quiet
feel — no ads, no accounts, no trackers, no mandatory cloud.

```
Night sky  #090B12   ·   Surface  #111522   ·   Moonlight  #EEF3FF   ·   Pale cyan  #8FD8E8
```

---

## 1. Downloading the APK

**Direct link (no sign-in):**
<https://github.com/bambuss499-design/Moonlit/releases/latest/download/moonlit-dreams-universal-release.apk>

Every push to `main` (or any `arena/**` branch) and every manual run builds a
**single universal, signed release APK** on GitHub Actions — no split APKs, no
bundles, no paid services — then publishes it to a GitHub Release named after the
commit (`apk-<sha>`), so `releases/latest/download/…` always points at the newest
successful build. The raw build artifact `moonlit-dreams-release-apk` (about
16 MB) stays available under **Actions → Android Build → newest green run** if
you prefer it.

Install on any device running Android 8.0 (API 26) or newer. The APK is signed,
so it installs without “untrusted source” blocks once you allow installs from
your browser or file manager.

### Why does a new build sometimes ask to *replace* the app?

CI signs with a throwaway key unless you give it a permanent one. With a fresh key
each build, Android treats the new APK as a different signer: uninstall the old
copy first (export your journal from **Settings → Export journal** before doing
that). To keep update-in-place forever, add these repository secrets once:

| Secret | What it holds |
| --- | --- |
| `MOONLIT_KEYSTORE_B64` | your release `.jks`, `base64 -w0 release.jks` |
| `MOONLIT_KEYSTORE_PASSWORD` | store password |
| `MOONLIT_KEY_ALIAS` | key alias (defaults to `moonlit`) |
| `MOONLIT_KEY_PASSWORD` | key password |

The workflow then reuses that keystore and every future release installs over the
previous one.

---

## 2. What is implemented

### Design system
One palette, one type scale (serif display + neutral body), one radius set, used
on every screen: `ui/theme/Theme.kt`. The background on every screen is a slowly
breathing star field with an off-centre pale-cyan glow
(`ui/components/MoonlitCanvas.kt`), plus a drawn crescent mark that stays crisp at
any size. No glassmorphism, no neon, no clutter.

### Home
Time-sensitive greeting, large crescent moon, recall statistics (total, lucid,
streak), a seven-night activity bar row, the most recent dream, a one-tap record
button, reminder status for the morning check-in / alarm / bedtime, and a direct
route into MoonlitAI.

### Morning dream check-in
Default **07:20**, configurable time, days of the week, and an optional separate
school-day schedule. The notification reads *“Good morning. Did you have a
dream?”* with **YES** (opens the recorder directly) and **NO** (dismisses, writes
nothing). Recording is fast: big text area, dictation button, optional title,
optional tags, lucid toggle, mood.

### Peaceful alarm
Five **original** sounds synthesised from scratch in `tools/generate_audio.py`
(additive bell partials, filtered-noise swells, drones) — never a platform alarm
tone:

| id | name | character |
| --- | --- | --- |
| `gentle_bells` | Gentle Bells | nine soft bells falling over a low drone |
| `midnight_chimes` | Midnight Chimes | three rising chimes, airy |
| `still_water` | Still Water | breathing swell + distant singing bowl |
| `lunar_dawn` | Lunar Dawn | slow major-seventh arpeggio |
| `night_rain` | Night Rain | spectral rain, occasional low bells |

Real Android scheduling: `AlarmManager.setExactAndAllowWhileIdle` when exact-alarm
access is granted, `setAndAllowWhileIdle` otherwise (the UI says so), foreground
`MediaPlayer` playback service, gradual volume over ~90 s, adjustable volume,
optional slow vibration, in-app previews, snooze, re-armed after boot / update /
timezone change, and a calm full-screen ring activity.

### Dream journal
Room database, chronological list, search across title/body/tags, filters (lucid,
last night, this week, this month, with voice), month filter, tag filter, edit,
delete, lucid markers, mood, voice notes stored privately, JSON export and import
through the system file picker. Works entirely offline.

### Nightly dream recall
At a configurable bedtime a **silent, normal-priority** notification surfaces a
random older dream with recall prompts. The in-app page shows the dream, questions
to re-enter it, an optional MILD exercise, and lets you set an intention for the
night. Nothing wakes you.

### MoonlitAI
Calm, curious, patient, slightly dreamy; moon imagery used sparingly.

* Multiple provider API keys, tested per provider, removable, never logged.
* **Live model discovery** from each provider's own catalogue endpoint — no
  hardcoded model list anywhere.
* Model selector inside the composer (`[provider ▾] [model ▾] [send]`), the
  selection is remembered per conversation.
* Multiple conversations: create, rename, delete, continue, streaming replies,
  stop generation (partial text is preserved), retry on failure, copy responses.
* All conversations stored locally in Room.

### Dream-journal retrieval inside chat
The key feature. Ask *“I saw a dream with a fox running… can you find it?”* and:

1. `ai/DreamRetriever.kt` searches the local Room database (title, body, tags,
   stem-tolerant matching, stop-word filtering) — entirely on the device.
2. Only the handful of matching entries are added to the prompt, and only if you
   enabled **Share dreams** (off by default).
3. The model answers in MoonlitAI's voice and marks its best match with
   `[[dream:ID]]`.
4. The app turns that marker into a **“View dream →”** button that opens the exact
   journal entry. Alternatives are shown when several dreams match.
5. The system prompt forbids inventing dreams and requires saying so when nothing
   matches.

### Lucid training
MILD, SSILD, reality testing, dream recall and a gentle wake-back-to-bed, each
with an honest note on the evidence, plus session logging and intentions. No
guarantees, no sleep-deprivation advice.

### Statistics
Totals, lucid count and ratio, recall frequency, seven- and thirty-night activity,
streaks (current and longest), recurring user-tagged themes, lucid dream list, and
journal span.

### Terms and privacy
Mandatory first-run Terms + Privacy Notice (12 sections, version number,
acceptance timestamp), disabled continue button until accepted, re-acceptance when
the version is bumped, plus a full Privacy Notice page and About screen with a
**configurable** contact address (no invented email).

### Data control
Offline-first, local Room database, Keystore-encrypted API keys, no account, no
ads, no analytics, no mandatory cloud sync, export/import, delete entries, delete
everything, clear all keys. Android cloud backup is disabled for the app.

---

## 3. Verified AI provider integrations

All four providers speak the OpenAI-compatible Chat Completions shape, so one
client (`ai/AiClient.kt`) with per-provider base URL, auth style and catalogue path
covers all of them. **Model IDs are never hardcoded** — they are read from the
provider's own catalogue endpoint at runtime, parsed, cached briefly, and shown
with their real IDs and display names.

| Provider | Base URL | Catalogue (live) | Chat | Auth | Verified from |
| --- | --- | --- | --- | --- | --- |
| **xKiro** | `https://api.xkiro.com/v1` | `GET /v1/models?modality=chat` (public, returns `data[].id`, `display_name`, `context_length`, `modality`) | `POST /v1/chat/completions` (SSE) | `Authorization: Bearer` or `x-api-key` | docs.xkiro.com API overview + List models |
| **OpenRouter** | `https://openrouter.ai/api/v1` | `GET /api/v1/models` (public, `data[].id`, `name`) | `POST /api/v1/chat/completions` (SSE) | `Authorization: Bearer` + `HTTP-Referer`/`X-Title` attribution | openrouter.ai/docs API reference (Models API) |
| **Arena.ai** | `https://api.arena.ai/v1` | `GET /v1/models` (key-scoped) | `POST /v1/chat/completions` | `Authorization: Bearer` | platform.arena.ai/docs/api |
| **CraxGPT** | `https://gpt.crax.lol/v1` | `GET /v1/models` | `POST /v1/chat/completions` | `Authorization: Bearer` (`crk_live_…` keys) | crax-gpt's own published terms/API description; independently corroborated by a public third-party integration (`gpt.crax.lol/v1`, OpenAI-compatible, `GET /models`) |

**Testing:** the app has a **Test** button in *Settings → MoonlitAI* that loads the
provider's catalogue and then sends one short chat completion with the selected
model, reporting the real result (`Connected · N models · replied using <id>` or
the provider's actual error message). Provider failures are surfaced verbatim and
mapped to human explanations (401/402/403/404/429/5xx), with retry support.

**What could not be tested from this build environment:** the sandbox used to
write this code has network access only to GitHub/PyPI, so no live provider call
could be executed here. Every URL, path, header and response shape above comes
from the provider's documentation (or, for CraxGPT, its published API description
plus a live third-party integration), and the runtime “Test” button is the
endorsed way to verify a key against the real service.

### Verified provider limitations

* **CraxGPT** — a small free third-party proxy. It publishes no stable developer
  documentation page (its API description lives in its terms/FAQ), its model
  lineup changes without notice, it can be unavailable, and it offers **no uptime
  guarantee**. The app therefore reads models live, shows the provider's real
  errors, and states this on the About screen instead of pretending otherwise. Its
  terms also state that browser calls are origin-restricted; native app traffic is
  not a browser origin.
* **Arena.ai** — `GET /v1/models` is key-scoped, so the catalogue is empty until a
  valid key is stored; the provider picks a model per request when using
  `coding-router-preview`.
* **OpenRouter** — the public catalogue lists every model; a model may still be
  unavailable for your account/credit, in which case the provider's error is shown.
* **xKiro** — some models require a `paid`/`premium` access tier; the catalogue is
  public but a request can still return 403 for your account.

No API keys are hardcoded, committed, logged, or sent anywhere except the provider
they belong to. Keys are encrypted with AES-GCM using a key generated inside the
**Android Keystore** (`ai/ApiKeyVault.kt`); the app never prints them and never
puts them in crash reports.

---

## 4. Build instructions

### On GitHub Actions (no local toolchain needed)
Push to `main` or an `arena/**` branch, or run **Actions → Android Build → Run
workflow**. The workflow:

1. sets up JDK 17 and Gradle (with caching),
2. probes and installs an available Android platform (36 → 35 → 34 → 33) and passes
   it to Gradle, so a fresh checkout never depends on a guessed `compileSdk`,
3. generates a throwaway release keystore,
4. runs unit tests and builds the release APK,
5. verifies the APK is signed and contains `classes.dex`, uploading
   `moonlit-dreams-release-apk`.

### Locally
```bash
# Requirements: JDK 17, Android SDK (platform 34–36, build-tools 34+)
export ANDROID_HOME=/path/to/android-sdk

./gradlew :app:testReleaseUnitTest        # unit tests
./gradlew :app:assembleRelease            # universal release APK
./gradlew :app:assembleDebug              # debug build

# output: app/build/outputs/apk/release/app-release.apk
```
Optional signing (used automatically when present):
```bash
export MOONLIT_KEYSTORE_PATH=/path/to/moonlit.jks
export MOONLIT_KEYSTORE_PASSWORD=…
export MOONLIT_KEY_ALIAS=moonlit
export MOONLIT_KEY_PASSWORD=…
./gradlew :app:assembleRelease
```
Override the compile SDK if your machine has a different platform installed:
```bash
./gradlew :app:assembleRelease -Pmoonlit.compileSdk=35 -Pmoonlit.targetSdk=35
```

### Regenerating the alarm audio
```bash
python3 tools/generate_audio.py   # writes app/src/main/res/raw/alarm_*.wav
```
The WAVs are committed so a fresh checkout builds without Python.

---

## 5. Architecture

```
app/src/main/java/com/moonlit/dreams/
├── MoonlitApp.kt / AppContainer.kt     # application + hand-rolled service locator
├── MainActivity.kt
├── ai/
│   ├── AiProvider.kt                   # the four providers, documented endpoints
│   ├── AiClient.kt                     # OpenAI-compatible client, SSE streaming
│   ├── modeljson.kt                    # tolerant catalogue parsing (no invented models)
│   ├── ApiKeyVault.kt                  # Android Keystore AES-GCM key storage
│   ├── ChatRepository.kt               # conversations & messages on device
│   ├── DreamRetriever.kt               # local journal retrieval for chat
│   └── MoonlitPersona.kt               # voice, system prompt, [[dream:ID]] links
├── alarm/                              # scheduler, receivers, FGS playback, ring UI
├── notifications/                      # morning check-in, nightly reminder, channels
├── data/
│   ├── db/                             # Room database, DAOs
│   ├── model/Entities.kt               # dreams, conversations, messages, training
│   ├── prefs/SettingsStore.kt          # DataStore + typed MoonlitSettings snapshot
│   ├── repo/DreamRepository.kt         # journal, search, stats, export/import
│   └── voice/                          # MediaRecorder voice notes
└── ui/
    ├── MoonlitApp.kt                   # navigation shell + bottom bar
    ├── Dictation.kt                    # platform SpeechRecognizer wrapper
    ├── Permissions.kt
    ├── components/                     # night sky, crescent, cards, fields, dialogs
    ├── screens/                        # every feature screen
    └── theme/Theme.kt                  # the design system
```

Preferences are one immutable `MoonlitSettings` snapshot streamed from DataStore;
secrets live only in the Keystore vault. Nothing in `ai/` or `data/` requires a
network except the explicit provider calls.

---

## 6. Known limitations (stated honestly)

* **Speech-to-text** uses Android's platform `SpeechRecognizer` with
  `EXTRA_PREFER_OFFLINE` on Android 13+. On devices without an on-device speech
  model, the OS may use the configured speech provider; the app itself never
  uploads audio. If no recogniser is installed, the button reports that and typing
  still works.
* **Alarm precision** depends on the system. Without exact-alarm access Android may
  defer the alarm; the app detects this, offers a shortcut to grant it, and says so
  in the settings screen. Aggressive OEM battery managers can still delay background
  work — excluding the app from battery optimisation fixes that on those devices.
* **No live provider call was executed in the environment where this code was
  written** (network restricted to GitHub/PyPI). The in-app **Test** button is the
  verification path; see section 3 for what was verified against documentation.
* **Legal text** describes the app's actual behaviour but is not legal advice, and
  the app does not claim compliance with any specific jurisdiction.
* **No cloud sync and no account** by design; use export/import to move a journal.

---

## 7. Privacy summary

| Data | Where it lives | Leaves the device? |
| --- | --- | --- |
| Dream entries, tags, mood, lucid flags | Room DB, app sandbox | Only matching excerpts, only if *Share dreams* is on, only inside a chat request |
| Voice notes | app-private `files/voice_notes` | No |
| Conversations | Room DB | No (messages you send go to your provider as chat content) |
| API keys | Keystore-encrypted SharedPreferences | Only as the auth header to that key's provider |
| Analytics / ads / identifiers | none | — |

---

## 8. License

Application source in this repository is provided as-is for the project owner.
The alarm sounds are original syntheses generated by `tools/generate_audio.py`;
no third-party audio samples are included.
