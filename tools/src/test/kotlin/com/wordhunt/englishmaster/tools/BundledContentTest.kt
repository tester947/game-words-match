package com.wordhunt.englishmaster.tools

import com.wordhunt.englishmaster.puzzle.DailyPuzzle
import com.wordhunt.englishmaster.puzzle.LevelValidator
import com.wordhunt.englishmaster.review.QuizBuilder
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BundledContentTest {
    @get:Rule val temp = TemporaryFolder()
    private val root = File("..")
    private val contentDir = File(root, "content")
    private val assets = File(root, "app/src/main/assets")

    @Test fun `all 450 bundled levels pass`() {
        val report = File(temp.root, "report.json")
        assertTrue(validate(contentDir, assets, report))
        assertEquals(450, Regex("\"levelId\"").findAll(report.readText()).count())
    }

    @Test fun `a damaged level fails validation and is named in the report`() {
        val copy = temp.newFolder("assets").also { assets.copyRecursively(it, overwrite = true) }
        val file = File(copy, "levels/world3.json")
        // Overwrite every letter of the first level.
        file.writeText(
            file.readText().replaceFirst(Regex("\"letters\":\\[.*?]"), "\"letters\":[" + List(8) { "\"QQQQQQQQ\"" }.joinToString(",") + "]"),
        )
        val report = File(temp.root, "bad.json")
        assertTrue(!validate(contentDir, copy, report))
        assertTrue(Regex("world3_level101\",\\s+\"passed\": false").containsMatchIn(report.readText()))
    }

    @Test fun `regenerating gives exactly the bundled files`() {
        val out = temp.newFolder("generated")
        generate(contentDir, out)
        for (file in out.walk().filter { it.isFile }) {
            val name = file.relativeTo(out).path
            assertEquals("$name is out of date; run :tools:generateLevels", File(assets, name).readText(), file.readText())
        }
    }

    @Test fun `daily puzzles are valid and different for two years`() {
        val words = ContentReader.read(contentDir).vocabulary.words
        val validator = LevelValidator(words.associateBy { it.id })
        val grids = (20_800L until 20_800L + 730).map { day ->
            val level = DailyPuzzle.create("day$day", day, words)
            assertNotNull("day $day", level)
            assertEquals(emptyList<String>(), validator.validate(level!!))
            level.letters
        }
        assertEquals(730, grids.toSet().size)
    }

    @Test fun `every word can be used in a sentence question`() {
        for (word in ContentReader.read(contentDir).vocabulary.words) assertNotNull(word.id, QuizBuilder.blankOut(word))
    }
}
