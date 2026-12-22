# Content

Words are written by hand in `content/`. The levels are generated from them and committed, so what ships is exactly what was tested.

## Word lists

`content/vocabulary/world1.txt` to `world8.txt` hold one entry per line:

```
Word|part of speech|meaning|example sentence
Break the *ice*|idiom|To make people feel relaxed when they first meet.|He told a joke to break the ice.
```

- The example must contain the word exactly as written, because quizzes blank it out.
- The meaning must not contain the word.
- In idioms, `*stars*` mark the word that Idiom Detective levels hide.
- `content/opposites.txt` lists the pairs for Opposite Match levels. Both words must be in a word list.

After any change, run `./gradlew :tools:generateLevels :tools:validateLevels` and commit the result. If a version with the old levels is already published, raise `CONTENT_VERSION` in `tools/.../Content.kt` first. Half-played puzzles from the old version then start again instead of being restored onto a different grid. Finished levels are kept.

## Generated files

`app/src/main/assets/words/vocabulary.json` holds every word. `app/src/main/assets/levels/<world>.json` holds that world's levels:

| Field | Meaning |
| --- | --- |
| `levelId`, `levelNumber`, `worldId` | Stable identity, such as `world1_level001` |
| `gridSize`, `letters` | Grid width and one string per row |
| `targets` | `wordId`, hidden `text`, `start` and `end` cells, and an optional `clue` |
| `directions` | Directions this level may use |
| `hintsAllowed` | Free hints |
| `timerMode`, `timeLimitSeconds` | `NONE`, `BONUS` (extra points for speed) or `COUNTDOWN` (running out costs a star) |
| `unlockAfter` | Level that must be finished first |

Fields at their default value are left out.

## What validation checks

Every level: grid shape, each word at its stored cells, exactly one occurrence found by an independent search, permitted directions, complete learning content, no word hidden inside another, and a simulated play-through. The campaign: unique IDs, numbers 1 to 450, unlock links with nothing unreachable, and every word used at least once. The report is `build/reports/levels/validation-report.json`.
