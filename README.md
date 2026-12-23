# Word Hunt: English Master

An Android word-search game that teaches English vocabulary. Find the hidden words, then learn what each one means, with an example sentence and spoken pronunciation. Everything except ads and purchases works offline.

- 400 campaign levels in 8 worlds, plus 50 bonus levels and a new daily puzzle every day
- 953 words, phrases and idioms, each with a meaning and an example
- Quizzes with spaced repetition, favourites, badges, streaks and statistics
- AdMob ads (rewarded, capped interstitials, banners outside the puzzle) and a one-time ad-free purchase

## Build and test

You need JDK 21 and the Android SDK (platform 36).

| Task | Command |
| --- | --- |
| Install on a connected phone | `./gradlew :app:installDebug` |
| Unit tests, including all 450 levels played through the game screen | `./gradlew :engine:test :tools:test :app:testDebugUnitTest` |
| The same screen tests on a phone or emulator | `./gradlew :app:connectedDebugAndroidTest` |
| Check the bundled levels and write a report | `./gradlew :tools:validateLevels` |
| Rebuild the levels after editing `content/` | `./gradlew :tools:generateLevels` |

Debug builds always show Google's test ads. To publish, follow [docs/release-setup.md](docs/release-setup.md).

## Where things are

| Path | What it holds |
| --- | --- |
| `engine/` | Game rules with no Android code: grid, selection, generator, validator, scoring, unlocking, reviews |
| `tools/` | Command-line tools that build and validate the levels |
| `content/` | The word lists, written by hand. See [docs/content-schema.md](docs/content-schema.md) |
| `app/` | The Android app: Jetpack Compose screens, Room database, ads, billing, speech and sound |
| `app/src/sharedTest/` | End-to-end tests that run both on the JVM and on an emulator |
| `.github/workflows/` | CI, level validation and the signed release |

Fonts are Nunito and Fredoka, under the SIL Open Font License (`app/src/main/assets/licenses`). The sounds and the owl are original.
