package com.wordhunt.englishmaster.tools

import com.wordhunt.englishmaster.model.Level
import com.wordhunt.englishmaster.model.LevelPack
import com.wordhunt.englishmaster.model.Vocabulary
import com.wordhunt.englishmaster.model.Word
import com.wordhunt.englishmaster.progression.LevelCatalog
import com.wordhunt.englishmaster.puzzle.LevelValidator
import java.io.File
import kotlin.system.exitProcess
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val compact = Json { encodeDefaults = false }
private val pretty = Json { prettyPrint = true; encodeDefaults = true }

@Serializable
data class LevelReport(val levelId: String, val passed: Boolean, val failures: List<String>)

@Serializable
data class ValidationReport(
    val contentVersion: Int,
    val passed: Boolean,
    val levelsChecked: Int,
    val wordsChecked: Int,
    val campaignFailures: List<String>,
    val levels: List<LevelReport>,
)

fun main(args: Array<String>) {
    when (args.firstOrNull()) {
        "generate" -> generate(File(args[1]), File(args[2]))
        "validate" -> if (!validate(File(args[1]), File(args[2]), File(args[3]))) exitProcess(1)
        else -> {
            System.err.println("Usage: generate <content> <assets> | validate <content> <assets> <report>")
            exitProcess(2)
        }
    }
}

fun generate(contentDir: File, assets: File) {
    val content = ContentReader.read(contentDir)
    val levels = LevelBuilder(content).buildAll()
    File(assets, "words").mkdirs()
    File(assets, "levels").mkdirs()
    File(assets, "words/vocabulary.json").writeText(compact.encodeToString(content.vocabulary))
    levels.groupBy { it.worldId }.forEach { (world, pack) ->
        File(assets, "levels/$world.json").writeText(compact.encodeToString(LevelPack(CONTENT_VERSION, world, pack)))
    }
    println("Wrote ${levels.size} levels and ${content.vocabulary.words.size} words")
}

/** Validates the files the app will ship, not the generator's in-memory output. */
fun validate(contentDir: File, assets: File, report: File): Boolean {
    val source = ContentReader.read(contentDir)
    val vocabulary = compact.decodeFromString<Vocabulary>(File(assets, "words/vocabulary.json").readText())
    val levels: List<Level> = LevelCatalog.worlds.flatMap {
        compact.decodeFromString<LevelPack>(File(assets, "levels/${it.id}.json").readText()).levels
    }
    val validator = LevelValidator(vocabulary.words.associateBy(Word::id))
    val campaign = validator.validateCampaign(levels).toMutableList()
    if (source.vocabulary != vocabulary) campaign += "vocabulary.json is out of date; run :tools:generateLevels"
    val used = levels.flatMapTo(HashSet()) { level -> level.targets.map { it.wordId } }
    vocabulary.words.filter { it.id !in used }.forEach { campaign += "${it.id} is never used in a level" }
    val results = levels.map { level -> validator.validate(level).let { LevelReport(level.levelId, it.isEmpty(), it) } }
    val passed = campaign.isEmpty() && results.all { it.passed }
    report.parentFile.mkdirs()
    report.writeText(pretty.encodeToString(ValidationReport(vocabulary.contentVersion, passed, levels.size, vocabulary.words.size, campaign, results)))
    campaign.forEach { System.err.println("FAIL campaign: $it") }
    results.filterNot { it.passed }.forEach { System.err.println("FAIL ${it.levelId}: ${it.failures.joinToString("; ")}") }
    println("${results.count { it.passed }} of ${levels.size} levels passed. Report: $report")
    return passed
}
