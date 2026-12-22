**WORD HUNT**

**ENGLISH MASTER**

*Full Android Game Blueprint • UI Concept • Architecture • Content • Testing*


Version 1.0 \| 22 December 2026 \| Product & Engineering Specification

# Document purpose

This document defines the product, user experience, technical architecture, content model, implementation plan, monetization approach and release-quality requirements for Word Hunt – English Master. The core experience follows the supplied reference: a letter-search grid with colourful highlights drawn by dragging across hidden words. The learning layer turns every completed puzzle into a short vocabulary lesson.

# Executive product decisions

| **Decision**      | **Final specification**                                                                         |
|-------------------|-------------------------------------------------------------------------------------------------|
| Product           | Word Hunt – English Master                                                                      |
| Platform          | Android phones and tablets                                                                      |
| Core mechanic     | Word-search puzzle; drag across letters to select hidden words                                  |
| Content           | 400 main levels + 50 bonus levels                                                               |
| Worlds            | 8 themed worlds; 50 main levels per world                                                       |
| Grid sizes        | Adaptive 5×5 through 14×14; exact size selected per level                                       |
| Directions        | 8 directions: horizontal, vertical, diagonal; forward and reverse                               |
| Learning loop     | Complete puzzle → explain every target word → optional review → unlock next level               |
| Offline           | Core puzzles, learning content, progress and favourites work offline                            |
| Recommended stack | Kotlin, Jetpack Compose, custom Canvas/grid interaction, Room, JSON assets                      |
| Monetization      | Free core game, optional rewarded ads, carefully placed interstitials, optional ad-free premium |
| Release standard  | Automated validation of every level plus device-level end-to-end testing                        |

# Contents

- 1\. Product vision and learning outcomes

- 2\. Audience, experience principles and accessibility

- 3\. Game loop and detailed rules

- 4\. Level/world design and difficulty curve

- 5\. Screen-by-screen UI specification

- 6\. UI visual system and interaction states

- 7\. Word content and explanation model

- 8\. Puzzle generation and validation algorithms

- 9\. Android architecture and source structure

- 10\. Data model and local persistence

- 11\. Ads, premium and analytics

- 12\. Performance, accessibility and offline behaviour

- 13\. Development roadmap and GitHub workflow

- 14\. Testing strategy and release acceptance

- 15\. Risks, mitigations and definition of done

# 1. Product vision and learning outcomes

Word Hunt is a vocabulary-learning game presented as a classic word-search puzzle. Players scan a grid of letters, find listed words by dragging across the grid, and receive a short, friendly lesson for every word after the puzzle is complete.

## Core promise

Find words. Learn meanings. Remember them through examples and revision.

## Learning outcomes

- Recognise and spell English vocabulary.

- Understand a word through a plain-English definition.

- See the word used naturally in an example sentence.

- Hear a pronunciation where device speech support is available.

- Revisit difficult words through a personal vocabulary notebook and review sessions.

## Product principles

- The puzzle remains the primary activity; learning content appears after the puzzle, not in the way of selection.

- Every listed word must be discoverable in the grid and have complete learning content.

- Beginner levels are untimed by default. Difficulty comes from grid size, word length and direction before speed is introduced.

- Use clear feedback, generous touch targets and readable letterforms.

- Do not require an account or network connection to play the main game.

# 2. Audience, experience principles and accessibility

Primary audience: people learning or improving everyday English, including school-age learners and adult beginners. The initial release uses English definitions and example sentences. Additional interface languages can be added later without changing puzzle mechanics.

| **Area**      | **Requirement**                                                                                   |
|---------------|---------------------------------------------------------------------------------------------------|
| Typography    | High-legibility sans-serif; bold uppercase grid letters; scalable text                            |
| Touch targets | Aim for at least 48 dp for primary controls; grid cells adapt to available width                  |
| Colour        | Do not rely on colour alone; show a checkmark and found-word state                                |
| Motion        | Short selection and completion animations; respect Android reduced-motion settings where possible |
| Audio         | Independent controls for sound effects, music and spoken pronunciation                            |
| Contrast      | Maintain readable contrast for letters, word list, buttons and disabled states                    |
| Screen sizes  | Support compact phones, large phones, tablets and landscape only if layout testing passes         |

# 3. Game loop and detailed rules

## 3.1 Standard level flow

1.  Load the level definition and verify its data version.

2.  Show the grid, target-word list, level number, progress and hint control.

3.  Player presses a starting cell and drags to an ending cell.

4.  Resolve the drag to one of the eight straight-line directions.

5.  Compare the selected letter sequence with remaining target words, including reverse order.

6.  On a correct match, mark the word found, draw a coloured highlight, update progress and play feedback.

7.  When all target words are found, stop the timer (if enabled) and calculate stars.

8.  Show the level-complete panel, then the word-learning cards for every target word.

9.  Allow optional review quiz and add-to-notebook actions.

10. Commit completion and unlock the next level.

## 3.2 Selection rules

- Only straight-line selections are valid; direction is determined by the start and end cells.

- Valid direction vectors are (-1,-1), (-1,0), (-1,1), (0,-1), (0,1), (1,-1), (1,0), (1,1).

- Selection length must be at least the configured minimum word length.

- Allow forward and backward reading in every supported direction.

- Dragging outside the grid cancels or clamps according to a consistent interaction rule; recommended default is cancel on release outside the grid.

- Already-found words cannot be counted again for extra score.

- Overlapping placements are permitted only when the generator and validator can still identify every intended word unambiguously.

## 3.3 Feedback states

| **State** | **Visual/audio feedback**                                                                        |
|-----------|--------------------------------------------------------------------------------------------------|
| Idle      | Neutral white or warm-white cells; dark letter glyphs                                            |
| Dragging  | Selected cells receive a translucent accent path and endpoint markers                            |
| Correct   | Distinct highlight colour, check icon in word list, short success sound and optional haptic      |
| Incorrect | Brief subtle shake or fade; no harsh error sound; selection clears                               |
| Hint      | One target letter or a subtle path clue is revealed; hint usage affects score only if configured |
| Completed | Celebration animation, score, stars, reward and clear next action                                |

# 4. Level/world design and difficulty curve

The main campaign contains eight worlds with 50 levels each. The 50 bonus levels are a separate replayable challenge track. Grid sizes and word counts rise gradually; the game should not increase every difficulty variable at once.

| **World** | **Levels** | **Theme / vocabulary**                                  | **Grid progression** | **Difficulty** |
|-----------|------------|---------------------------------------------------------|----------------------|----------------|
| 1         | 1–50       | Starter words: feelings, size, speed, common adjectives | 5×5–7×7              | Beginner       |
| 2         | 51–100     | Animals, nature, habitats and simple nouns              | 7×7–8×8              | Beginner       |
| 3         | 101–150    | Home, school, food, travel and daily actions            | 8×8–9×9              | Easy–medium    |
| 4         | 151–200    | Synonyms, antonyms and descriptive words                | 9×9–10×10            | Medium         |
| 5         | 201–250    | Verbs, expressions and practical phrases                | 10×10–11×11          | Medium–hard    |
| 6         | 251–300    | Work, study, science and broader vocabulary             | 10×10–12×12          | Hard           |
| 7         | 301–350    | Idioms, phrasal verbs and context vocabulary            | 11×11–13×13          | Expert         |
| 8         | 351–400    | Mixed advanced vocabulary and mastery rounds            | 12×12–14×14          | Expert+        |
| Bonus     | 401–450    | Daily, spelling, reverse-word and mixed challenges      | Variable             | Challenge      |

## 4.1 Difficulty controls

| **Variable**       | **Early campaign**                             | **Mid campaign**          | **Late campaign**                  |
|--------------------|------------------------------------------------|---------------------------|------------------------------------|
| Words per level    | 4–6                                            | 6–9                       | 8–12                               |
| Word length        | 3–6 letters                                    | 4–9 letters               | 5–12 letters                       |
| Directions         | Horizontal/vertical first; introduce diagonals | All 8 directions          | All 8 directions including reverse |
| Distractor density | Low                                            | Medium                    | High                               |
| Timer              | Off                                            | Optional challenge levels | Selected expert levels only        |
| Hints              | Generous                                       | Limited per level         | Limited; earnable rewards          |

## 4.2 Bonus levels

| **Range** | **Mode**              | **Purpose**                                       |
|-----------|-----------------------|---------------------------------------------------|
| 401–410   | Daily Word Hunt       | Fresh daily seed and streak                       |
| 411–420   | Opposite Match Search | Find antonym pairs                                |
| 421–430   | Spelling Sprint       | Short timed spelling-focused grids                |
| 431–440   | Idiom Detective       | Search phrase components and learn idiom meanings |
| 441–450   | Ultimate Mix          | Mixed vocabulary and all directions               |

Content rule: bonus levels must also have stable IDs, validated placements, complete explanations and offline fallback content. A daily challenge may rotate from a bundled pool; no server is required for the first release.

# 5. Screen-by-screen UI specification

The attached concept board is a visual direction, not a pixel-perfect final design. The UI should preserve the reference screenshot's letter-grid and colourful selection lines while adding a coherent learning journey.


*Figure 1. Word Hunt visual concept board: screen flow, gameplay, learning, architecture and testing.*

## 5.1 Screen inventory

| **Screen**      | **Purpose**            | **Required elements / actions**                                       |
|-----------------|------------------------|-----------------------------------------------------------------------|
| Splash          | Brand introduction     | Logo, owl mascot, loading state, version-safe asset loading           |
| Home            | Main navigation        | Play/Continue, daily challenge, My Words, progress, settings, shop    |
| World selection | Campaign navigation    | 8 themed world cards, unlock status, stars, world progress            |
| Level map       | Choose a level         | Numbered nodes, completed stars, locked state, current-level focus    |
| Gameplay        | Main puzzle            | Grid, target list, level label, progress, hint, pause, optional timer |
| Pause           | Safe interruption      | Resume, restart, sound toggle, exit to map; preserve current state    |
| Level complete  | Celebrate result       | Stars, words found, score, time, hint count, Learn Words CTA          |
| Word learning   | Teach every found word | Word, definition, example, pronunciation, favourite, next/previous    |
| Revision quiz   | Reinforce memory       | Meaning-to-word or sentence completion; gentle corrective feedback    |
| My Words        | Personal vocabulary    | Search, filters, favourites, difficult words, review action           |
| Daily challenge | Return habit           | Daily puzzle, streak, reward, completion state                        |
| Achievements    | Long-term motivation   | Badges, milestones, progress bars                                     |
| Statistics      | Learning progress      | Levels completed, words learned, accuracy, streak, review performance |
| Settings        | Player controls        | Sound, haptics, speech rate, theme, language, privacy, reset progress |
| Shop / premium  | Optional purchase      | Ad-free option, themes, restore purchase, clear terms                 |

## 5.2 Gameplay screen layout

- Top bar: back/pause, world and level, optional timer and hint count.

- Progress area: found words / total words with a compact progress indicator.

- Puzzle grid: square cells, bold uppercase letters, equal cell sizing, rounded selection highlight.

- Word list: responsive chips or compact rows; found words show checkmark and strike-through.

- Bottom action: hint and optional shuffle only if shuffle preserves puzzle solvability.

- On smaller screens, make the word list scrollable while keeping the grid visible; avoid tiny grid cells.

## 5.3 Learning screen layout

- Header: 'You learned N words' and level completion progress.

- One word card at a time or a vertically scrollable list, with clear navigation.

- Each card includes word, part of speech (where curated), plain-English meaning, example sentence and speaker button.

- Favourite action saves the word to My Words.

- Finish action appears only after all words have been reviewed or explicitly skipped.

- Do not show an interstitial ad on this screen.

# 6. UI visual system and interaction states

| **Token**         | **Recommendation**                                                      |
|-------------------|-------------------------------------------------------------------------|
| Primary           | Deep blue / indigo for brand and navigation                             |
| Learning accent   | Teal / green for success and learning progress                          |
| Highlight palette | Distinct pink, yellow, cyan, violet, green and orange selection colours |
| Background        | Warm white or very light neutral; optional dark theme                   |
| Cards             | Rounded corners, subtle elevation, restrained gradients                 |
| Grid letters      | Near-black, bold, centered, consistent baseline                         |
| Grid cells        | Equal square cells with subtle separators; responsive sizing            |
| Mascot            | Original friendly owl guide; optional and never blocks gameplay         |
| Animation         | 120–220 ms selection feedback; 350–600 ms level celebration             |

## Interaction detail

Selection highlights must remain legible over every background. Use a capsule or rounded stroke behind the selected letter path, but keep the letter glyph on top. Assign highlight colours from a palette with adequate contrast. If colours repeat, use an additional outline or pattern cue. Support touch, stylus and accessibility focus where feasible.

# 7. Word content and explanation model

The game content is curated data, not generated at runtime. This ensures every word has a correct definition, example, pronunciation hint and difficulty label even when offline.

| **Field**         | **Type**       | **Example / rule**                                                 |
|-------------------|----------------|--------------------------------------------------------------------|
| id                | String         | stable unique ID such as w001_happy                                |
| word              | String         | HAPPY; store normalized uppercase search form separately if needed |
| displayWord       | String         | Happy                                                              |
| partOfSpeech      | String         | adjective                                                          |
| meaning           | String         | Feeling good or showing pleasure                                   |
| example           | String         | I feel happy today.                                                |
| pronunciationText | String         | Optional phonetic guide                                            |
| audioAsset        | String?        | Optional bundled audio path                                        |
| difficulty        | Int            | 1–8 mapped to world                                                |
| tags              | List\<String\> | emotion, beginner, adjective                                       |
| translation       | Map?           | Future localization only; not required for v1                      |
| reviewPriority    | Int            | Local learner state, not bundled master data                       |

## 7.1 Example level content

| **Word** | **Meaning**                                          | **Example**                       |
|----------|------------------------------------------------------|-----------------------------------|
| HAPPY    | Feeling good or showing pleasure.                    | I feel happy today.               |
| BRAVE    | Ready to face danger or difficulty; not afraid.      | The brave girl helped her friend. |
| TINY     | Very small.                                          | A tiny bird sat on the branch.    |
| QUICK    | Moving or doing something fast.                      | He is a quick learner.            |
| CLEVER   | Good at learning, understanding or solving problems. | That was a clever idea.           |

## 7.2 Learning quality rules

- Definitions must use simpler language than the target word wherever possible.

- Examples must be grammatical, natural, age-appropriate and demonstrate the intended meaning.

- Avoid ambiguous target words in beginner levels unless the meaning is clearly disambiguated.

- Do not use the target word itself as the only explanation.

- Pronunciation should use Android TextToSpeech as an offline/online device-dependent fallback; do not promise offline voice availability on every Android device.

- Review questions should use spaced intervals and learner performance rather than repeatedly showing the same easy words.

# 8. Puzzle generation and validation algorithms

## 8.1 Build-time generation preferred

For the first release, generate and validate all 450 puzzle grids during development, then bundle the resulting static JSON. This reduces runtime bugs, guarantees stable layouts and makes QA reproducible. A seeded generator may be retained for future daily challenges.

## 8.2 Generation algorithm

11. Load a level's target word list and configured grid dimensions.

12. Sort words longest-first to place the most constrained words first.

13. Choose candidate start cells and one of the allowed direction vectors.

14. Check that every occupied cell is in bounds and does not conflict with an unrelated letter.

15. Place the word; allow matching-letter intersections only when configured.

16. Retry candidate positions with a deterministic seed and bounded attempt count.

17. If placement fails, enlarge the grid or reduce constraints; never silently drop a word.

18. Fill remaining cells with a weighted distribution of letters appropriate to the level.

19. Run the independent validator against the final grid.

20. Export the grid, word coordinates, directions, content references and generator metadata.

## 8.3 Independent validator

- Verify grid dimensions and that every row contains exactly the configured number of letters.

- Verify every target word appears along a straight permitted direction.

- Verify the stored start/end coordinates reproduce the exact target word or its reverse.

- Search the grid independently for every target word; flag accidental duplicate occurrences if the design requires uniqueness.

- Verify every target word has a valid learning-content record.

- Verify no target words are duplicated within a level unless explicitly intended.

- Verify all 450 level IDs are unique and unlock dependencies are valid.

- Run the validator in CI and fail the build if any level is invalid.

## 8.4 Runtime selection resolution

Map the drag start and end cells to a normalized direction. Reject non-straight paths. Build the selected string by stepping one cell at a time. Compare it and its reverse with the remaining target words. Use canonical word IDs to prevent duplicate scoring. Store found word IDs and selection coordinates for restore and replay.

# 9. Android architecture and source structure

Recommended implementation: Kotlin + Jetpack Compose. Use a custom Canvas or a measured Compose grid for the letter board. Keep puzzle rules independent of UI so they can be unit-tested.

| **Layer**    | **Responsibility**                                                          |
|--------------|-----------------------------------------------------------------------------|
| Presentation | Compose screens, navigation, state holders, accessibility semantics         |
| Domain       | Puzzle selection, scoring, level progression, hint rules, review scheduling |
| Data         | Room repositories, JSON level loader, word-content repository, preferences  |
| Platform     | TextToSpeech, audio, vibration, billing, AdMob, lifecycle                   |
| Quality      | Unit tests, instrumented tests, content validation, screenshot tests        |

## 9.1 Suggested source tree

WordHunt/  
app/  
src/main/  
java/com/example/wordhunt/  
core/  
model/  
navigation/  
design/  
util/  
data/  
local/ \# Room database, DAOs  
json/ \# Bundled level and vocabulary loader  
repository/  
domain/  
puzzle/  
progression/  
scoring/  
learning/  
review/  
feature/  
splash/  
home/  
worlds/  
levelmap/  
gameplay/  
completion/  
wordlearning/  
revision/  
mywords/  
daily/  
achievements/  
statistics/  
settings/  
premium/  
platform/  
speech/  
audio/  
ads/  
billing/  
assets/  
levels/  
words/  
audio/  
illustrations/  
src/test/ \# JVM unit tests  
src/androidTest/ \# Device/UI tests  
tools/  
level_generator/  
level_validator/  
content_lint/  
.github/workflows/  
android-ci.yml  
validate-levels.yml  
docs/  
product-blueprint.md  
content-schema.md

# 10. Data model and local persistence

| **Entity**      | **Important fields**                                            | **Purpose**                                   |
|-----------------|-----------------------------------------------------------------|-----------------------------------------------|
| LevelProgress   | levelId, status, stars, score, bestTime, hintsUsed, completedAt | Campaign progress                             |
| FoundWord       | levelId, wordId, startCell, endCell, foundAt                    | Restore current puzzle and record discoveries |
| VocabularyWord  | wordId, isFavourite, isDifficult, lastReviewedAt, reviewStage   | Personal learning state                       |
| DailyChallenge  | challengeDate, levelSeed, completed, rewardClaimed              | Daily challenge state                         |
| Achievement     | achievementId, progress, unlockedAt                             | Badge progression                             |
| PlayerSettings  | sound, music, haptics, theme, speechRate                        | User preferences                              |
| CurrencyBalance | softCurrency, updatedAt                                         | Optional reward economy                       |

## 10.1 Persistence rules

- Save progress immediately after a correct word and after level completion.

- Use database transactions when marking a level complete and unlocking the next level.

- Do not lose progress when the app is backgrounded, process-killed or device-restarted.

- Version bundled JSON content and provide a migration strategy if level data changes.

- Provide an explicit reset-progress flow with confirmation.

# 11. Ads, premium and analytics

## 11.1 Ad placement

| **Placement** | **Policy**                                                                                              |
|---------------|---------------------------------------------------------------------------------------------------------|
| Rewarded hint | User chooses to watch; reward only after ad completion callback                                         |
| Interstitial  | Only between levels or after leaving a result screen; frequency-capped                                  |
| Banner        | Avoid on the puzzle grid and word explanation screen; optional on home/map only if layout remains clean |
| Premium       | Ad-free option, themes and optional learning statistics; core campaign remains fair                     |

Use Google test ad unit IDs during development. Production ad unit IDs belong in release configuration and must not be committed as secrets if avoidable. AdMob application ID is typically a manifest configuration value, while private service credentials must never be embedded in the app. Follow current Google Play and AdMob policies, consent requirements and age-appropriate advertising rules.

## 11.2 Analytics events

- level_started

- word_found

- level_completed

- hint_used

- learning_card_viewed

- word_favourited

- revision_completed

- daily_challenge_completed

- ad_reward_granted

- purchase_completed

Collect only the minimum product analytics needed. Avoid collecting sensitive personal data. Provide privacy disclosures and consent flows as required by the target audience, regions and applicable policies.

# 12. Performance, accessibility and offline behaviour

| **Concern**    | **Acceptance target**                                                                                        |
|----------------|--------------------------------------------------------------------------------------------------------------|
| Launch         | No avoidable network wait before home screen                                                                 |
| Grid rendering | Smooth drag feedback on supported entry-level Android devices                                                |
| Memory         | No full-screen bitmap backgrounds or excessive animation allocations                                         |
| Offline        | Campaign, word explanations, local speech fallback where installed, favourites and progress function offline |
| Persistence    | No lost completed levels after force-stop/relaunch                                                           |
| Accessibility  | TalkBack labels for controls; clear state descriptions; scalable text                                        |
| Battery        | No continuous animation or timer work when the screen is inactive                                            |
| Crash handling | No crash across full campaign traversal and app lifecycle tests                                              |

# 13. Development roadmap and GitHub workflow

| **Phase**            | **Work**                                                            | **Exit criteria**                                       |
|----------------------|---------------------------------------------------------------------|---------------------------------------------------------|
| 1\. Foundation       | Create Android project, theme, navigation, CI build                 | App builds and launches on emulator/device              |
| 2\. Puzzle engine    | Grid model, drag selection, direction resolution, match rules       | Unit tests cover all 8 directions and reverse selection |
| 3\. Content pipeline | Create 450 level definitions, word library, generator and validator | All content passes validation                           |
| 4\. Core UI          | Home, worlds, map, gameplay, pause and completion                   | Screen navigation and game loop work                    |
| 5\. Learning         | Word explanation, TTS, favourites, revision                         | Every target word has complete lesson data              |
| 6\. Progression      | Room persistence, stars, unlocks, achievements, daily challenge     | Progress survives app restarts                          |
| 7\. Monetization     | AdMob test integration, premium and consent handling                | Test ads work; production IDs isolated                  |
| 8\. QA and release   | Device matrix, performance, accessibility, store assets             | All release gates pass                                  |

## 13.1 GitHub repository and branch strategy

- main: stable, release-ready code.

- develop: integration branch for completed features.

- feature/\*: isolated implementation branches.

- release/\*: release hardening and store preparation.

- Pull requests require CI build, unit tests, lint and level validation.

- Protect main; require review and passing checks before merge.

## 13.2 GitHub Actions secrets and variables

| **Name**                  | **GitHub storage**           | **Notes**                                                          |
|---------------------------|------------------------------|--------------------------------------------------------------------|
| ADMOB_APP_ID              | Variable                     | Android manifest app ID; not a private credential                  |
| ADMOB_BANNER_ID           | Variable                     | Use test ID in debug; production ID in release                     |
| ADMOB_INTERSTITIAL_ID     | Variable                     | Use test ID in debug; production ID in release                     |
| ADMOB_REWARDED_ID         | Variable                     | Use test ID in debug; production ID in release                     |
| ANDROID_KEYSTORE_BASE64   | Secret                       | Release signing keystore encoded for CI                            |
| KEYSTORE_PASSWORD         | Secret                       | Never commit                                                       |
| KEY_ALIAS                 | Secret or protected variable | Signing alias                                                      |
| KEY_PASSWORD              | Secret                       | Never commit                                                       |
| PLAY_SERVICE_ACCOUNT_JSON | Secret                       | Only if automated Play publishing is enabled; restrict permissions |

Do not put private API keys, signing passwords, service-account JSON or purchase secrets in source code, assets, APK resources or ordinary GitHub variables. The first version should not need a private AI API key because vocabulary explanations are bundled and curated.

# 14. Testing strategy and release acceptance

## 14.1 Automated tests

- Puzzle engine unit tests: all eight directions, reverse words, edge cells, single-letter rejection, invalid diagonal slopes and duplicate matches.

- Generator tests: deterministic seeds, bounded retries, overlap policy and no out-of-bounds placements.

- Content tests: every level references existing words; every word has meaning and example; IDs are unique.

- Progression tests: level 1 unlocked, later levels locked until prerequisites complete, world transitions correct.

- Persistence tests: save, process restart, restore active puzzle, completion transaction and reset.

- Ad tests: test IDs used in debug; callbacks grant rewards once; no reward on dismissal or failure.

- UI tests: home → world → level → gameplay → completion → learning → next level.

- Accessibility tests: TalkBack descriptions, font scaling, contrast and touch target checks.

## 14.2 Full campaign validation

A release task must iterate over every level from 1 through 450 and verify: load success, grid dimensions, every word placement, independent word search, explanation record, progression link and completion simulation. Produce a machine-readable validation report with level ID, pass/fail and failure reason. A release build is blocked if any required level fails.

## 14.3 Manual device matrix

| **Device class**                 | **Checks**                                                      |
|----------------------------------|-----------------------------------------------------------------|
| Small Android phone              | Grid cell size, word list scrolling, drag accuracy, system bars |
| Typical 6 GB RAM phone           | Performance, memory, audio, app background/restore              |
| Large phone                      | Layout scaling, no wasted space, accessibility                  |
| Tablet                           | Responsive grid and two-pane layout if implemented              |
| Low connectivity / airplane mode | All core content and saved progress available                   |
| Different Android versions       | Gesture handling, TTS availability, billing/ads compatibility   |

## 14.4 Release acceptance checklist

- All 450 levels load and are solvable.

- Every target word appears at its defined coordinates and is independently searchable.

- All eight directions and reverse selections work.

- No false-positive word matches or double rewards.

- Every found word has a complete explanation and example.

- Learning screen is reachable after every completed level.

- Next-level unlocks and world transitions are correct.

- Progress and favourites persist after app restart.

- Offline campaign works without login.

- AdMob test ads work in debug and production IDs are used only in release.

- Consent, privacy policy and store disclosures are complete.

- No critical crashes, ANRs, broken navigation or blocking UI defects.

- Signed release artifact is reproducible from the protected release workflow.

# 15. Risks, mitigations and definition of done

| **Risk**                         | **Mitigation**                                                                             |
|----------------------------------|--------------------------------------------------------------------------------------------|
| Invalid generated grid           | Independent validator; static bundled levels; CI gate                                      |
| Touch selection feels inaccurate | Cell geometry tests, drag interpolation and device testing                                 |
| Vocabulary quality inconsistent  | Curated content review and automated completeness checks                                   |
| Grid too dense on small phones   | Adaptive grid sizing, word-list layout changes, minimum cell size                          |
| TTS unavailable offline          | Graceful fallback text; bundle selected audio for critical beginner words if budget allows |
| Ads harm learning flow           | No ads during puzzle or word explanations; frequency caps                                  |
| Scope grows too large            | Ship core puzzle, learning, progress and 400-level campaign before optional extras         |

## Definition of done

The product is ready for release when the complete 450-level content set passes automated validation; all required screens are implemented; the core learning loop works offline; progress is persistent; ads and purchases comply with platform policies; accessibility and device testing pass; and the signed release build can be recreated from GitHub Actions.

# Appendix A – Suggested sample JSON shape

{  
"levelId": "world1_level001",  
"worldId": "world1",  
"levelNumber": 1,  
"gridSize": 7,  
"difficulty": 1,  
"letters": \[  
\["H","A","P","P","Y","Q","R"\],  
\["B","R","A","V","E","S","T"\],  
\["T","I","N","Y","C","D","E"\],  
\["Q","U","I","C","K","L","M"\],  
\["C","L","E","V","E","R","A"\],  
\["S","M","A","R","T","B","C"\],  
\["D","A","R","K","F","G","H"\]  
\],  
"targets": \[  
{"wordId":"happy","start":\[0,0\],"end":\[0,4\]},  
{"wordId":"brave","start":\[1,0\],"end":\[1,4\]}  
\],  
"hintsAllowed": 3,  
"timerMode": "none"  
}

This is an illustrative schema example only. Production levels must be generated and validated; the example grid is not a substitute for the 450-level content pack.

# Appendix B – Recommended initial delivery scope

Milestone 1 should deliver a polished vertical slice: home screen, one world, five fully validated levels, drag-to-select gameplay, completion screen, word explanation, local persistence and automated tests. Once the vertical slice is stable, populate and validate the remaining campaign content through the same pipeline.
